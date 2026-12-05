import { DatabaseSync } from 'node:sqlite';
import { existsSync } from 'node:fs';
import { resolve, dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { openSqlServer } from './store.mjs';

const backend=resolve(dirname(fileURLToPath(import.meta.url)),'..');
const path=process.env.SQLITE_MIGRATION_SOURCE||join(backend,'data','costudy.sqlite');
if(!existsSync(path)){console.error('Không thấy CSDL SQLite nguồn. Đặt SQLITE_MIGRATION_SOURCE trong .env nếu file nằm ở nơi khác.');process.exitCode=1;}
else {
  const source=new DatabaseSync(path,{readOnly:true});let target;
  const tables=['accounts','profiles','skills','uploads','invitations','connections','messages','sessions','session_events','attendance','reviews','badges','evidence','reports','report_events','notifications','calls','signals','config'];
  const identity=new Set(['messages','session_events','report_events','notifications','signals']);
  try {
    target=await openSqlServer();
    if((await target.one('SELECT COUNT(*) AS n FROM dbo.accounts')).n!==0)throw new Error('CoStudy đã có tài khoản. Công cụ chỉ nhập vào CSDL đích mới để tránh trộn/ghi đè dữ liệu.');
    const counts={};
    await target.transaction(async()=>{
      for(const table of tables){
        if(!source.prepare("SELECT name FROM sqlite_master WHERE type='table' AND name=?").get(table))continue;
        const rows=source.prepare(`SELECT * FROM "${table}"`).all();counts[table]=rows.length;
        if(!rows.length)continue;
        const names=source.prepare(`PRAGMA table_info("${table}")`).all().map(c=>c.name);
        if(names.some(name=>!/^[a-z_]+$/.test(name)))throw new Error('Tên cột nguồn không hợp lệ.');
        if(identity.has(table))await target.execute(`SET IDENTITY_INSERT dbo.[${table}] ON`);
        try {
          for(const row of rows){
            if(table==='config'){
              await target.run('MERGE dbo.config WITH (HOLDLOCK) AS t USING (VALUES (?,?)) AS s([key],value) ON t.[key]=s.[key] WHEN MATCHED THEN UPDATE SET value=s.value WHEN NOT MATCHED THEN INSERT([key],value) VALUES(s.[key],s.value);',row.key,row.value);
            }else{
              await target.run(`INSERT INTO dbo.[${table}](${names.map(n=>`[${n}]`).join(',')}) VALUES(${names.map(()=>'?').join(',')})`,...names.map(n=>row[n]));
            }
          }
        } finally {if(identity.has(table))await target.execute(`SET IDENTITY_INSERT dbo.[${table}] OFF`);}
      }
    });
    console.log('Đã nhập dữ liệu sang SQL Server:',counts);
    console.log('Giữ nguyên file SQLite nguồn và thư mục uploads. Phiên đăng nhập/mã khôi phục cũ không được chuyển; hãy đăng nhập lại.');
  }catch(error){console.error('Chưa chuyển được dữ liệu:',error.message);process.exitCode=1;}
  finally{source.close();if(target)await target.close();}
}
