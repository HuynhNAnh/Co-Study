import { test } from 'node:test';
import assert from 'node:assert/strict';
import { mkdtempSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { Readable } from 'node:stream';
import { createService } from '../server-sqlite.mjs';

test('Vietnam day boundaries, old policy, badges, confirmation expiry, conflicts and daily quota',async()=>{
  const dir=mkdtempSync(join(tmpdir(),'costudy-rules-'));let time=Date.UTC(2026,11,1,15,30);
  const service=createService({dbPath:':memory:',uploadDir:dir,clock:()=>time});service.seed();
  async function api(method,url,body,token='',expected=200){
    const req=Readable.from([Buffer.from(body?JSON.stringify(body):'')]);Object.assign(req,{method,url,headers:{authorization:'Bearer '+token},socket:{remoteAddress:'rules'}});
    let status,result;const res={headersSent:false,writeHead(s){status=s;this.headersSent=true},end(value){result=JSON.parse(value)}};await service.handler(req,res);assert.equal(status,expected,JSON.stringify(result));return result;
  }
  try {
    const a=await api('POST','/api/auth/login',{email:'anh@costudy.example',password:'StudyDemo!2026'});
    const b=await api('POST','/api/auth/login',{email:'minhanh@costudy.example',password:'StudyDemo!2026'});
    const invite=await api('POST','/api/invitations',{recipient:b.user.id},a.token,201);await api('POST',`/api/invitations/${invite.id}/accept`,{},b.token);
    let final;
    for(let day=0;day<5;day++) {
      time=Date.UTC(2026,11,1+day,15,30);
      let s=await api('POST','/api/sessions',{partner:b.user.id,subject:'Buổi học '+day,startAt:time+60000,minutes:60,mode:'Online'},a.token,201);
      s=await api('POST',`/api/sessions/${s.id}/accept`,{version:s.version},b.token);
      await api('POST','/api/sessions',{partner:b.user.id,subject:'Trùng lịch',startAt:time+120000,minutes:60,mode:'Online'},a.token,409);
      time+=60000;s=await api('POST',`/api/sessions/${s.id}/start`,{version:s.version},a.token);
      time+=25*60000;s=await api('POST',`/api/sessions/${s.id}/complete`,{version:s.version},a.token);
      // Policy changes after completion must not invalidate the first participant's snapshot.
      if(day===0){const rules=JSON.parse(service.db.prepare('SELECT value FROM config WHERE key=?').get('rules').value);service.db.prepare('UPDATE config SET value=? WHERE key=?').run(JSON.stringify({...rules,minimumMinutes:90}),'rules');}
      s=await api('POST',`/api/sessions/${s.id}/attendance`,{version:s.version},b.token);
      if(day===0){assert.equal(s.policy.minimumMinutes,25);const rules=JSON.parse(service.db.prepare('SELECT value FROM config WHERE key=?').get('rules').value);service.db.prepare('UPDATE config SET value=? WHERE key=?').run(JSON.stringify({...rules,minimumMinutes:25}),'rules');}
      final=s;
    }
    let p=await api('GET','/api/progress',undefined,a.token);assert.equal(p.current,5);assert.equal(p.longest,5);assert.ok(p.badges.some(b=>b.key==='streak:3'));assert.ok(p.badges.some(b=>b.key==='partner:5'));
    time=Date.UTC(2026,11,5,17,1);p=await api('GET','/api/progress',undefined,a.token);assert.equal(p.current,5,'Yesterday retains streak after Vietnam midnight');
    time=Date.UTC(2026,11,7,17,1);p=await api('GET','/api/progress',undefined,a.token);assert.equal(p.current,0);assert.equal(p.badges.length,2,'Earned badges survive a broken streak');
    let late=await api('POST','/api/sessions',{partner:b.user.id,subject:'Quá hạn',startAt:time+60000,minutes:60,mode:'Online'},a.token,201);
    late=await api('POST',`/api/sessions/${late.id}/accept`,{version:late.version},b.token);time+=60000;late=await api('POST',`/api/sessions/${late.id}/start`,{version:late.version},a.token);time+=25*60000;late=await api('POST',`/api/sessions/${late.id}/complete`,{version:late.version},a.token);time+=49*3600000;
    await api('POST',`/api/sessions/${late.id}/attendance`,{version:late.version},b.token,409);
    assert.equal((await api('GET','/api/progress',undefined,a.token)).sessions,5);
    service.db.prepare('UPDATE accounts SET locked=1 WHERE id=?').run(b.user.id);await api('GET','/api/me',undefined,b.token,403);
    const targets=service.db.prepare("SELECT id FROM accounts WHERE role='learner' AND id NOT IN (?,?) LIMIT 11").all(a.user.id,b.user.id);
    for(let i=0;i<10;i++)await api('POST','/api/invitations',{recipient:targets[i].id},a.token,201);
    await api('POST','/api/invitations',{recipient:targets[10].id},a.token,429);
    await api('POST',`/api/sessions/${final.id}/review`,{version:final.version,stars:5},a.token,404);
  } finally {service.db.close();rmSync(dir,{recursive:true,force:true});}
});
