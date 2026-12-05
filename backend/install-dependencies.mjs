import { existsSync } from 'node:fs';
import { dirname, resolve, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { spawnSync } from 'node:child_process';

const backend=dirname(fileURLToPath(import.meta.url));
const nodeFolder=dirname(process.execPath);
const managers=[
  {path:join(nodeFolder,'node_modules','npm','bin','npm-cli.js'),type:'npm'},
  {path:resolve(nodeFolder,'..','node_modules','npm','bin','npm-cli.js'),type:'npm'},
  {path:join(nodeFolder,'node_modules','pnpm','bin','pnpm.cjs'),type:'pnpm'},
  {path:resolve(nodeFolder,'..','node_modules','pnpm','bin','pnpm.cjs'),type:'pnpm'}
];
const manager=managers.find(x=>existsSync(x.path));
if(!manager){
  console.error('Chưa tìm thấy npm/pnpm. Cài Node.js 24+ bản đầy đủ từ https://nodejs.org/ rồi chạy lại.');
  process.exitCode=1;
}else{
  const args=[manager.path,'install','--ignore-scripts'];
  if(manager.type==='pnpm')args.push('--store-dir',join(backend,'.pnpm-store'));
  const child=spawnSync(process.execPath,args,{cwd:backend,stdio:'inherit',env:process.env});
  if(child.error){console.error('Không mở được trình cài package:',child.error.message);process.exitCode=1;}
  else if(child.status!==0){console.error('Chưa cài xong driver. Kiểm tra kết nối registry.npmjs.org rồi thử lại.');process.exitCode=child.status||1;}
  else console.log('Đã cài driver SQL Server. Chạy backend/start-backend.cmd để mở API.');
}
