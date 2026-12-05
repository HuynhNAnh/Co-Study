import { test } from 'node:test';
import assert from 'node:assert/strict';
import { mkdtempSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { Readable } from 'node:stream';
import { createService } from '../server-sqlite.mjs';

// Exercise the actual HTTP handler with request/response streams: no socket mock of the business logic.
function client(service) {
  return async (method,path,body,token='',expected=200,headers={}) => {
    const bytes=Buffer.isBuffer(body)?body:Buffer.from(body===undefined?'':JSON.stringify(body));
    const req=Readable.from([bytes]);Object.assign(req,{method,url:path,headers:{authorization:token?'Bearer '+token:'',...headers},socket:{remoteAddress:'test'}});
    let status,text='',resultHeaders={};
    const res={headersSent:false,writeHead(s,h){status=s;resultHeaders=h;this.headersSent=true;},end(chunk){if(chunk)text+=chunk.toString();}};
    await service.handler(req,res);
    const value=resultHeaders['Content-Type']?.startsWith('application/json')?JSON.parse(text):text;
    assert.equal(status,expected,`${method} ${path}: ${JSON.stringify(value)}`);
    return value;
  };
}
test('two-account User flow, authorization, persistence and integration contracts',async()=>{
  const dir=mkdtempSync(join(tmpdir(),'costudy-flow-'));let current=Date.UTC(2026,11,4,9);const delivered=[];
  const options={dbPath:join(dir,'test.sqlite'),uploadDir:join(dir,'uploads'),clock:()=>current,mail:async(email,url)=>delivered.push({email,url})};
  const service=createService(options);const api=client(service);
  try {
    const seeded=service.seed();assert.equal(service.seed().accounts,seeded.accounts);
    await api('GET','/api/me',undefined,'',401);
    await api('POST','/api/auth/login',{email:'anh@costudy.example',password:'Wrongpass!'},'',401);
    const a=await api('POST','/api/auth/login',{email:'anh@costudy.example',password:'StudyDemo!2026'});
    const b=await api('POST','/api/auth/login',{email:'minhanh@costudy.example',password:'StudyDemo!2026'});
    const c=await api('POST','/api/auth/register',{email:'new@costudy.example',name:'Bạn mới',password:'NewPassword!1',role:'admin'},'',201);
    assert.equal(c.user.role,'learner');
    const mod=await api('POST','/api/auth/login',{email:'moderator@costudy.example',password:'StudyDemo!2026'});
    const admin=await api('POST','/api/auth/login',{email:'admin@costudy.example',password:'StudyDemo!2026'});
    await api('PUT','/api/me',{name:'Ngọc Anh',share:['skill-1'],learn:['skill-3'],bio:'Học Android',availability:'Tối'},a.token);
    await api('PUT','/api/me',{name:'Minh Anh',share:['skill-3'],learn:['skill-1']},b.token);
    const matches=await api('GET','/api/partners?skill=skill-3&q=Minh',undefined,a.token);assert.equal(matches.items[0].score,100);
    const invitation=await api('POST','/api/invitations',{recipient:b.user.id,note:'Cùng học nhé'},a.token,201);
    await api('POST','/api/invitations',{recipient:b.user.id},a.token,409);
    await api('POST',`/api/invitations/${invitation.id}/accept`,{},a.token,404);
    const {thread}=await api('POST',`/api/invitations/${invitation.id}/accept`,{},b.token);
    await api('POST',`/api/invitations/${invitation.id}/accept`,{},b.token,409);
    const file=await api('POST','/api/uploads?name=hello.txt',Buffer.from('hello'),a.token,201,{'content-type':'text/plain'});
    const m=await api('POST',`/api/threads/${thread}/messages`,{text:'Xin chào',clientId:'message-1',attachment:file.id},a.token,201);
    const duplicate=await api('POST',`/api/threads/${thread}/messages`,{text:'Xin chào',clientId:'message-1',attachment:file.id},a.token,201);assert.equal(m.id,duplicate.id);
    const history=await api('GET',`/api/threads/${thread}/messages`,undefined,b.token);assert.equal(history.items[0].attachmentName,'hello.txt');
    assert.equal(await api('GET',`/api/uploads/${file.id}`,undefined,b.token),'hello');
    await api('GET',`/api/uploads/${file.id}`,undefined,c.token,404);
    await api('GET',`/api/threads/${thread}/messages`,undefined,c.token,404);
    const start=current+3600000;
    let session=await api('POST','/api/sessions',{partner:b.user.id,subject:'Figma và Kotlin',startAt:start,minutes:60,mode:'Online'},a.token,201);
    await api('POST',`/api/sessions/${session.id}/accept`,{version:1},a.token,409);
    session=await api('POST',`/api/sessions/${session.id}/accept`,{version:1},b.token);
    await api('POST',`/api/sessions/${session.id}/cancel`,{version:1,reason:'stale'},a.token,409);
    session=await api('POST',`/api/sessions/${session.id}/reschedule`,{version:session.version,startAt:start+3600000,minutes:60,reason:'Đổi giờ'},a.token);
    session=await api('POST',`/api/sessions/${session.id}/accept`,{version:session.version},b.token);
    current=session.start_at;
    session=await api('POST',`/api/sessions/${session.id}/start`,{version:session.version},a.token);
    await api('POST',`/api/sessions/${session.id}/complete`,{version:session.version},a.token,409);
    current+=25*60000;
    session=await api('POST',`/api/sessions/${session.id}/complete`,{version:session.version},a.token);
    await api('POST',`/api/sessions/${session.id}/attendance`,{version:session.version},a.token,409);
    session=await api('POST',`/api/sessions/${session.id}/attendance`,{version:session.version},b.token);assert.equal(session.status,'completed');
    session=await api('POST',`/api/sessions/${session.id}/review`,{version:session.version,stars:5,text:'Học hiệu quả'},a.token);
    await api('POST',`/api/sessions/${session.id}/review`,{version:session.version,stars:4},a.token,409);
    assert.equal((await api('GET',`/api/partners/${b.user.id}`,undefined,a.token)).user.rating,5);
    assert.equal((await api('GET','/api/progress',undefined,a.token)).current,1);
    const proof=await api('POST','/api/evidence',{skills:['skill-1'],detail:'Bài tập Android',attachment:file.id},a.token,201);
    await api('POST',`/api/staff/evidence/${proof.id}`,{status:'approved',note:'Đủ điều kiện'},a.token,403);
    await api('POST',`/api/staff/evidence/${proof.id}`,{status:'approved',note:'Đủ điều kiện'},mod.token);
    assert.deepEqual((await api('GET','/api/me',undefined,a.token)).user.verifiedSkills,['skill-1']);
    const report=await api('POST','/api/reports',{subject:b.user.id,detail:'Nội dung cần xem xét',attachment:file.id},a.token,201);
    await api('POST',`/api/staff/reports/${report.id}`,{expectedStatus:'NEW',status:'IN_REVIEW',detail:'Tiếp nhận'},mod.token);
    await api('POST',`/api/staff/reports/${report.id}`,{expectedStatus:'IN_REVIEW',status:'NEEDS_INFO',detail:'Bổ sung ảnh'},mod.token);
    await api('POST',`/api/reports/${report.id}/supplement`,{detail:'Đã bổ sung'},a.token);
    await api('POST',`/api/staff/reports/${report.id}`,{expectedStatus:'IN_REVIEW',status:'ESCALATED',detail:'Chuyển Admin'},mod.token);
    await api('POST',`/api/staff/reports/${report.id}`,{expectedStatus:'ESCALATED',status:'RESOLVED',detail:'Đã giải quyết'},mod.token,403);
    await api('POST',`/api/staff/reports/${report.id}`,{expectedStatus:'ESCALATED',status:'RESOLVED',detail:'Đã giải quyết'},admin.token);
    assert.equal((await api('GET','/api/reports',undefined,a.token)).items[0].status,'RESOLVED');
    const call=await api('POST','/api/calls',{thread,video:true},a.token,201);
    await api('POST',`/api/calls/${call.id}/accept`,{},a.token,403);
    await api('POST',`/api/calls/${call.id}/accept`,{},b.token);
    await api('POST',`/api/calls/${call.id}/signals`,{payload:{type:'offer',sdp:'test'}},a.token);
    await api('GET',`/api/calls/${call.id}/signals`,undefined,c.token,404);
    assert.equal((await api('GET',`/api/calls/${call.id}/signals`,undefined,b.token)).items.length,1);
    await api('POST',`/api/calls/${call.id}/end`,{},b.token);
    const notifications=await api('GET','/api/notifications',undefined,b.token);assert.ok(notifications.items.length>0);
    await api('POST',`/api/notifications/${notifications.items[0].id}/read`,{},b.token);
    await api('POST','/api/auth/forgot',{email:c.user.email});assert.equal(delivered.length,1);
    const token=delivered[0].url.split('#')[1];await api('POST','/api/auth/reset',{token,password:'ChangedPass!2026'});
    await api('GET','/api/me',undefined,c.token,401);
    await api('POST','/api/auth/reset',{token,password:'AnotherPass!2026'},'',400);
    await api('POST','/api/auth/login',{email:c.user.email,password:'ChangedPass!2026'});
    service.db.close();
    const reopened=createService(options);const again=client(reopened);
    try {assert.equal((await again('GET',`/api/threads/${thread}/messages`,undefined,b.token)).items.length,2);}finally{reopened.db.close();}
  } finally {try{service.db.close();}catch{}rmSync(dir,{recursive:true,force:true});}
});

test('reset reports missing SMTP, malformed slots and invalid credentials',async()=>{
  const dir=mkdtempSync(join(tmpdir(),'costudy-validation-'));const service=createService({dbPath:':memory:',uploadDir:dir,mail:null});const api=client(service);
  try {
    await api('POST','/api/auth/forgot',{email:'user@example.com'},'',503);
    await api('POST','/api/auth/register',{name:'A',email:'bad',password:'123'},'',400);
    const {token}=await api('POST','/api/auth/register',{name:'A',email:'a@example.com',password:'Password!1'},'',201);
    await api('PUT','/api/me',{name:'A',share:['unknown'],learn:[]},token,400);
    await api('POST','/api/uploads?name=bad.exe',Buffer.from('x'),token,415,{'content-type':'application/x-msdownload'});
    await api('POST','/api/logout',{},token);await api('GET','/api/me',undefined,token,401);
  }finally{service.db.close();rmSync(dir,{recursive:true,force:true});}
});
