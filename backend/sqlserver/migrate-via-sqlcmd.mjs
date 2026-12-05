// One-time local migration using the SQLCMD already installed with SQL Server.
// No npm driver required for this import; the Node API still needs `mssql`.
import { DatabaseSync } from 'node:sqlite';
import { existsSync, mkdirSync, writeFileSync, unlinkSync } from 'node:fs';
import { dirname, resolve, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { spawnSync } from 'node:child_process';
const backend=resolve(dirname(fileURLToPath(import.meta.url)),'..');
const database=process.env.MSSQL_DATABASE||'CoStudy';
const sourcePath=process.env.SQLITE_MIGRATION_SOURCE||join(backend,'data','costudy.sqlite');
const tables=['accounts','profiles','skills','uploads','invitations','connections','messages','sessions','session_events','attendance','reviews','badges','evidence','reports','report_events','notifications','calls','signals','config'];
const identity=new Set(['messages','session_events','report_events','notifications','signals']);
function literal(value){
  if(value===null)return 'NULL';
  if(typeof value==='number'){if(!Number.isFinite(value))throw new Error('Số nguồn không hợp lệ.');return String(value);}
  if(typeof value==='bigint')return String(value);
  if(typeof value==='string')return "N'"+value.replace(/'/g,"''")+"'";
  throw new Error('Kiểu dữ liệu nguồn không hỗ trợ.');
}
function command(extra){
  const server=process.env.MSSQL_SERVER||'localhost';
  const name=process.env.MSSQL_INSTANCE&&!server.includes('\\')?server+'\\'+process.env.MSSQL_INSTANCE:server;
  const args=['-S',name,'-U',process.env.MSSQL_USER||'sa','-l','10','-b','-f','65001'];
  if(process.env.MSSQL_ENCRYPT!=='false')args.push('-N');
  if(process.env.MSSQL_TRUST_SERVER_CERTIFICATE==='true')args.push('-C');
  const result=spawnSync('sqlcmd',[...args,...extra],{env:{...process.env,SQLCMDPASSWORD:process.env.MSSQL_PASSWORD},encoding:'utf8',timeout:60000});
  if(result.stdout)process.stdout.write(result.stdout);if(result.stderr)process.stderr.write(result.stderr);
  if(result.error||result.status!==0)throw new Error(result.error?.code||'SQLCMD không hoàn tất. Giữ nguyên dữ liệu nguồn và xem lỗi phía trên.');
}
let source,temporary;
try {
  if(!process.env.MSSQL_PASSWORD)throw new Error('Điền MSSQL_PASSWORD trong backend/.env.');
  if(!/^[A-Za-z][A-Za-z0-9_]{0,63}$/.test(database))throw new Error('Tên CSDL không hợp lệ.');
  if(!existsSync(sourcePath))throw new Error('Không tìm thấy CSDL SQLite nguồn.');
  command(['-d','master','-Q',`IF DB_ID(N'${database}') IS NULL EXEC(N'CREATE DATABASE [${database}] COLLATE Latin1_General_100_CI_AS_SC');`]);
  command(['-d',database,'-i',join(backend,'sqlserver','schema.sql')]);
  source=new DatabaseSync(sourcePath,{readOnly:true});source.exec('BEGIN');
  const lines=['SET NOCOUNT ON; SET XACT_ABORT ON; SET ANSI_NULLS ON; SET ANSI_PADDING ON; SET ANSI_WARNINGS ON; SET ARITHABORT ON; SET CONCAT_NULL_YIELDS_NULL ON; SET NUMERIC_ROUNDABORT OFF; SET QUOTED_IDENTIFIER ON;',
    'BEGIN TRY','SET TRANSACTION ISOLATION LEVEL SERIALIZABLE; BEGIN TRANSACTION;',
    "IF EXISTS(SELECT 1 FROM dbo.accounts WITH(UPDLOCK,HOLDLOCK)) THROW 50001,N'CoStudy đã có tài khoản. Không tự trộn hoặc ghi đè dữ liệu.',1;"];
  const counts={};
  for(const table of tables){
    if(!source.prepare("SELECT name FROM sqlite_master WHERE type='table' AND name=?").get(table))continue;
    const rows=source.prepare(`SELECT * FROM "${table}"`).all();counts[table]=rows.length;if(!rows.length)continue;
    const names=source.prepare(`PRAGMA table_info("${table}")`).all().map(c=>c.name);
    if(names.some(n=>!/^[a-z_]+$/.test(n)))throw new Error('Tên cột nguồn không hợp lệ.');
    if(table==='config')lines.push('DELETE FROM dbo.config;');
    if(identity.has(table))lines.push(`SET IDENTITY_INSERT dbo.[${table}] ON;`);
    for(const row of rows)lines.push(`INSERT INTO dbo.[${table}](${names.map(n=>`[${n}]`).join(',')}) VALUES(${names.map(n=>literal(row[n])).join(',')});`);
    if(identity.has(table))lines.push(`SET IDENTITY_INSERT dbo.[${table}] OFF;`);
  }
  lines.push("COMMIT; SELECT COUNT(*) AS migrated_accounts FROM dbo.accounts; END TRY BEGIN CATCH IF @@TRANCOUNT>0 ROLLBACK; THROW; END CATCH;");
  source.close();source=null;
  const folder=join(backend,'data');mkdirSync(folder,{recursive:true});temporary=join(folder,'sqlserver-import.private.sql');
  writeFileSync(temporary,lines.join('\n'),'utf8');
  command(['-d',database,'-i',temporary]);
  command(['-d',database,'-i',join(backend,'sqlserver','management.sql')]);
  console.log('Đã chuyển sang SQL Server; số bản ghi theo bảng:',counts);
  console.log('File SQLite gốc và uploads được giữ nguyên. Backend Node tiếp tục dùng driver mssql.');
}catch(error){console.error('Chưa hoàn tất chuyển CSDL:',error.message);process.exitCode=1;}
finally{if(source)source.close();if(temporary&&existsSync(temporary))unlinkSync(temporary);}
