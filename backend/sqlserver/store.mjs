import { AsyncLocalStorage } from 'node:async_hooks';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

// These are schema metadata, not input from an HTTP request.
const columns={
 accounts:['id','email','name','password','role','locked','created_at'],
 profiles:['user_id','data'],skills:['id','name','active'],
 invitations:['id','sender','recipient','note','status','created_at'],
 connections:['id','a','b','created_at'],uploads:['id','owner','name','mime','size'],
 attendance:['session_id','user_id','at'],reviews:['session_id','author','recipient','stars','text','created_at'],
 badges:['user_id','key','title','earned_at'],reports:['id','owner','subject','detail','attachment','status','created_at'],
 config:['key','value']
};
const uniqueKeys={accounts:[['id'],['email']],profiles:[['user_id']],skills:[['id'],['name']],
 invitations:[['id']],connections:[['id'],['a','b']],messages:[['sender','client_id']],
 sessions:[['id']],attendance:[['session_id','user_id']],reviews:[['session_id','author']],
 badges:[['user_id','key']],evidence:[['id']],reports:[['id']],config:[['key']]};
const identityTables=new Set(['messages','session_events','report_events','notifications','signals']);

// Replace positional markers only outside SQL literals and quoted identifiers.
function bindMarkers(text) {
  let result='',quoted=false,bracket=false,index=0;
  for(let i=0;i<text.length;i++){
    const ch=text[i];
    if(ch==="'"&&!bracket){result+=ch;if(quoted&&text[i+1]==="'"){result+=text[++i];continue;}quoted=!quoted;continue;}
    if(!quoted&&ch==='[')bracket=true;
    if(!quoted&&ch===']')bracket=false;
    result+=ch==='?'&&!quoted&&!bracket?`@p${index++}`:ch;
  }
  return {text:result,count:index};
}
function withIdentity(text){
  const match=text.match(/^\s*INSERT\s+INTO\s+(?:dbo\.)?\[?([a-z_]+)\]?\s*(?:\([^)]*\))?\s*(VALUES)/i);
  if(!match||!identityTables.has(match[1]))return text;
  const pos=match[0].lastIndexOf(match[2]);
  return text.slice(0,pos)+'OUTPUT INSERTED.id AS insertedId '+text.slice(pos);
}
function withColumns(text){
  return text.replace(/^(\s*INSERT\s+INTO\s+)(?:dbo\.)?\[?([a-z_]+)\]?(\s+VALUES\b)/i,(full,prefix,table,suffix)=>columns[table]?`${prefix}dbo.[${table}](${columns[table].map(name=>`[${name}]`).join(',')})${suffix}`:full);
}

export async function openSqlServer(options={}) {
  const env=options.env||process.env;
  const server=options.server||env.MSSQL_SERVER||'localhost';
  const database=options.database||env.MSSQL_DATABASE||'CoStudy';
  const user=options.user||env.MSSQL_USER||'sa';
  const password=options.password??env.MSSQL_PASSWORD;
  if(!password)throw new Error('Chưa có MSSQL_PASSWORD. Điền mật khẩu SQL Server trong backend/.env trên máy, không gửi vào chat.');
  if(!/^[A-Za-z][A-Za-z0-9_]{0,63}$/.test(database))throw new Error('Tên CSDL chỉ dùng chữ, số và dấu gạch dưới; bắt đầu bằng chữ.');
  let sql;
  try{sql=(await import('mssql')).default;}catch{throw new Error('Chưa cài thư viện SQL Server. Mở backend/ và chạy npm install trước.');}
  const config={server,database,user,password,
    connectionTimeout:10000,requestTimeout:30000,
    pool:{min:0,max:10,idleTimeoutMillis:30000},
    options:{encrypt:env.MSSQL_ENCRYPT!=='false',trustServerCertificate:env.MSSQL_TRUST_SERVER_CERTIFICATE==='true',appName:'Co-Study',abortTransactionOnError:true,enableArithAbort:true}}
  if(env.MSSQL_INSTANCE)config.options.instanceName=env.MSSQL_INSTANCE;
  else config.port=Number(env.MSSQL_PORT||1433);
  let lastPoolError=null;
  function newPool(configuration){const p=new sql.ConnectionPool(configuration);p.on('error',e=>{lastPoolError=e.code||'connection_error';});return p;}
  if(env.MSSQL_AUTO_CREATE_DATABASE==='true'){
    const admin=newPool({...config,database:'master'});
    try{await admin.connect();await admin.request().input('databaseName',sql.NVarChar(128),database).query(`IF DB_ID(@databaseName) IS NULL EXEC(N'CREATE DATABASE [${database}] COLLATE Latin1_General_100_CI_AS_SC');`);}finally{await admin.close();}
  }
  const pool=newPool(config);
  await pool.connect();
  const context=new AsyncLocalStorage();
  function request(){return new sql.Request(context.getStore()?.transaction||pool);}
  function normalize(recordset){
    if(!recordset)return [];
    const bigint=Object.entries(recordset.columns||{}).filter(([,c])=>c.type===sql.BigInt||c.type?.declaration==='bigint').map(([key])=>key);
    return recordset.map(row=>{for(const key of bigint)if(row[key]!==null&&Number.isSafeInteger(Number(row[key])))row[key]=Number(row[key]);return row;});
  }
  async function execute(text,params=[]){
    const bound=bindMarkers(text);
    if(bound.count!==params.length)throw new Error('Số tham số SQL không khớp.');
    const req=request();
    params.forEach((value,i)=>{
      if(value===undefined||value===null)req.input(`p${i}`,sql.NVarChar(sql.MAX),null);
      else if(typeof value==='string')req.input(`p${i}`,sql.NVarChar(value.length>4000?sql.MAX:Math.max(1,value.length)),value);
      else if(typeof value==='boolean')req.input(`p${i}`,sql.Int,value?1:0);
      else if(typeof value==='number'&&Number.isSafeInteger(value))req.input(`p${i}`,sql.BigInt,value);
      else if(typeof value==='number'&&Number.isFinite(value))req.input(`p${i}`,sql.Float,value);
      else throw new Error('Kiểu tham số SQL không hợp lệ.');
    });
    const result=await req.query(bound.text);
    return {rows:normalize(result.recordset),changes:(result.rowsAffected||[]).reduce((n,x)=>n+x,0),lastInsertRowid:Number(result.recordset?.[0]?.insertedId||0)};
  }
  async function transaction(operation){
    if(context.getStore())return operation();
    const tx=new sql.Transaction(pool);let rolledBack=false;
    tx.on('rollback',()=>{rolledBack=true;});
    await tx.begin(sql.ISOLATION_LEVEL.SERIALIZABLE);
    try {const result=await context.run({transaction:tx},operation);await tx.commit();return result;}
    catch(error){if(!rolledBack)await tx.rollback().catch(()=>{});throw error;}
  }
  const query=async(text,...params)=>(await execute(text,params)).rows;
  const one=async(text,...params)=>(await query(text,...params))[0];
  const run=async(text,...params)=>execute(withIdentity(withColumns(text)),params);
  async function insertIgnore(text,...params){
    // Ignore an existing logical row without generating a constraint exception that aborts a transaction.
    const match=text.match(/^\s*INSERT\s+INTO\s+(?:dbo\.)?\[?([a-z_]+)\]?\s*(?:\(([^)]*)\))?\s+VALUES\s*\(([\s\S]*)\)\s*;?$/i);
    if(!match)throw new Error('Lệnh insert-if-absent không hợp lệ.');
    const table=match[1],names=match[2]?match[2].split(',').map(n=>n.replace(/[\[\]\s]/g,'')):columns[table];
    const bound=bindMarkers(match[3]);
    if(bound.count!==params.length)throw new Error('Tham số insert-if-absent không khớp.');
    const values=bound.text.split(',').map(x=>x.trim());
    if(!names||names.length!==values.length)throw new Error('Cột insert-if-absent không khớp.');
    const byName=Object.fromEntries(names.map((name,i)=>[name,values[i]]));
    const conditions=(uniqueKeys[table]||[]).filter(key=>key.every(name=>byName[name])).map(key=>'('+key.map(name=>`[${name}]=${byName[name]}`).join(' AND ')+')');
    if(table==='invitations'&&byName.sender&&byName.recipient&&byName.status)conditions.push(`(${byName.status}=N'pending' AND [status]=N'pending' AND ((sender=${byName.sender} AND recipient=${byName.recipient}) OR (sender=${byName.recipient} AND recipient=${byName.sender})))`);
    if(!conditions.length)throw new Error('Thiếu khóa nhận diện insert-if-absent.');
    const statement=withIdentity(withColumns(text));
    const wrapped=`IF NOT EXISTS (SELECT 1 FROM dbo.[${table}] WITH (UPDLOCK,HOLDLOCK) WHERE ${conditions.join(' OR ')}) BEGIN ${statement}; END`;
    // Existing @pN references in the guard reuse the positional parameters of the INSERT.
    return context.getStore()?execute(wrapped,params):transaction(()=>execute(wrapped,params));
  }
  async function initialize(){
    const schema=readFileSync(fileURLToPath(new URL('./schema.sql',import.meta.url)),'utf8');
    try{for(const batch of schema.split(/^\s*GO\s*$/im).filter(x=>x.trim()))await pool.request().batch(batch);}
    catch(error){await pool.close();throw error;}
  }
  if(options.initialize!==false)await initialize();
  return {query,one,run,insertIgnore,transaction,execute,initialize,database,server,lastError:()=>lastPoolError,close:()=>pool.close(),pool,sql};
}
