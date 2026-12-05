import http from 'node:http';
import { openSqlServer } from './sqlserver/store.mjs';
import { randomBytes, randomUUID, scryptSync, timingSafeEqual, createHash } from 'node:crypto';
import { mkdirSync, readFileSync, writeFileSync, existsSync, unlinkSync } from 'node:fs';
import { dirname, resolve, join } from 'node:path';
import { fileURLToPath } from 'node:url';
import { configuredMailer } from './mail.mjs';

const here = dirname(fileURLToPath(import.meta.url));
const hash = value => createHash('sha256').update(value).digest('hex');
const passwordHash = value => { const salt = randomBytes(16).toString('hex'); return salt + ':' + scryptSync(value, salt, 64).toString('hex'); };
const passwordMatches = (value, saved) => { const [salt, key] = saved.split(':'); return timingSafeEqual(scryptSync(value, salt, 64), Buffer.from(key, 'hex')); };
const fail = (status, message, code = 'invalid_request') => { throw Object.assign(new Error(message), { status, code }); };
const required = (v, name, max = 2000) => { if (typeof v !== 'string' || !v.trim() || v.trim().length > max) fail(400, `${name}: cần nhập từ 1 đến ${max} ký tự.`); return v.trim(); };
const emailValue = v => { const value = required(v, 'Email', 254).toLowerCase(); if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value)) fail(400, 'Email không hợp lệ.'); return value; };
const passValue = v => { if (typeof v !== 'string' || v.length < 8 || v.length > 128) fail(400, 'Mật khẩu cần 8–128 ký tự.'); return v; };
const toDay = time => Math.floor((time + 7 * 3600000) / 86400000);
function streaks(days, now) {
  const sorted = [...new Set(days)].sort((a,b) => a-b); let longest=0, run=0, last=-1;
  for (const d of sorted) { run = d===last+1 ? run+1 : 1; longest=Math.max(longest,run); last=d; }
  const set=new Set(sorted); let end=set.has(toDay(now))?toDay(now):toDay(now)-1, current=0;
  while(set.has(end--)) current++;
  return {current,longest,days:sorted};
}

async function mapAsync(items,operation){const result=[];for(let i=0;i<items.length;i++)result.push(await operation(items[i],i));return result;}
async function someAsync(items,operation){for(let i=0;i<items.length;i++)if(await operation(items[i],i))return true;return false;}

export async function createService(options = {}) {
  const uploadDir = options.uploadDir || process.env.UPLOAD_DIR || join(here,'data','uploads');
  mkdirSync(uploadDir,{recursive:true});
  const db = await openSqlServer(options.sqlServer || {});
  const now = options.clock || Date.now;
  const mail = options.mail === undefined ? configuredMailer() : options.mail;
  const publicUrl = (options.publicUrl || process.env.PUBLIC_URL || 'http://localhost:8080').replace(/\/$/,'');
  const q=(sql,...params)=>db.query(sql,...params);
  const one=(sql,...params)=>db.one(sql,...params);
  const run=(sql,...params)=>db.run(sql,...params);
  const insertIgnore=(sql,...params)=>db.insertIgnore(sql,...params);
  const transaction=fn=>db.transaction(fn);
  (await insertIgnore("INSERT INTO config VALUES (?,?)",'rules',JSON.stringify({dailyInvites:10,minimumMinutes:25,confirmationHours:48,streakThresholds:[3,7,30],partnerThreshold:5})));
  const rules=async ()=>JSON.parse((await one("SELECT value FROM config WHERE [key]=?",'rules')).value);
  const account=async id=>(await one("SELECT id,email,name,role,locked FROM accounts WHERE id=?",id));
  const notify=async (user,title,kind,target)=>(await run("INSERT INTO notifications(user_id,title,kind,target,created_at) VALUES(?,?,?,?,?)",user,title,kind,target,now()));
  const getProfile=async id=>JSON.parse((await one("SELECT data FROM profiles WHERE user_id=?",id))?.data || '{}');
  const profile=async id=>{
    const user=(await account(id)); if(!user)fail(404,'Không tìm thấy tài khoản.');
    const rating=(await one("SELECT COUNT(*) AS count,AVG(CAST(stars AS float)) AS rating FROM reviews WHERE recipient=?",id));
    const verified=(await q("SELECT skills FROM evidence WHERE owner=? AND status='approved'",id)).flatMap(x=>JSON.parse(x.skills));
    return {...user,...(await getProfile(id)),verifiedSkills:[...new Set(verified)],rating:rating.rating||0,reviewCount:rating.count};
  };
  const mustAccount=async id=>{const a=(await account(id));if(!a||a.locked||a.role!=='learner')fail(404,'Bạn học hiện không khả dụng.');return a;};
  const connection=async (user,id)=>{ const c=(await one("SELECT * FROM connections WHERE id=? AND (a=? OR b=?)",id,user.id,user.id));if(!c)fail(404,'Không tìm thấy hội thoại.'); const peer=(await account(c.a===user.id?c.b:c.a));if(peer.locked)fail(403,'Tài khoản liên quan đã bị khóa.');return c; };
  const connected=async (a,b)=>{const [x,y]=[a,b].sort();return (await one("SELECT * FROM connections WHERE a=? AND b=?",x,y));};
  const participant=async (user,id)=>{const s=(await one("SELECT * FROM sessions WHERE id=? AND (proposer=? OR partner=?)",id,user.id,user.id));if(!s)fail(404,'Không tìm thấy buổi học.');return s;};
  const other=(s,id)=>s.proposer===id?s.partner:s.proposer;
  const sessionView=async s=>({...s,proposerName:(await account(s.proposer)).name,partnerName:(await account(s.partner)).name,proposal:s.proposal?JSON.parse(s.proposal):null,policy:s.policy?JSON.parse(s.policy):null,attendance:(await q("SELECT user_id,at FROM attendance WHERE session_id=?",s.id)),reviews:(await q("SELECT * FROM reviews WHERE session_id=?",s.id)),events:(await q("SELECT * FROM session_events WHERE session_id=? ORDER BY id",s.id))});
  const ownedUpload=async (user,id)=>{if(id&&!(await one("SELECT id FROM uploads WHERE id=? AND owner=?",id,user.id)))fail(403,'Tệp không thuộc tài khoản này.');return id||null;};
  async function progress(userId) {
    const completed=(await q("SELECT * FROM sessions WHERE status='completed' AND (proposer=? OR partner=?) ORDER BY completed_at",userId,userId));
    return {...streaks(completed.map(s=>toDay(s.completed_at)),now()),sessions:completed.length,badges:(await q("SELECT * FROM badges WHERE user_id=? ORDER BY earned_at",userId))};
  }
  async function award(s) {
    const policy=JSON.parse(s.policy);
    for(const uid of [s.proposer,s.partner]) {
      const p=(await progress(uid));
      const partnerCount=(await one("SELECT COUNT(*) AS n FROM sessions WHERE status='completed' AND ((proposer=? AND partner=?) OR (proposer=? AND partner=?))",s.proposer,s.partner,s.partner,s.proposer)).n;
      const awards=policy.streakThresholds.filter(n=>p.longest>=n).map(n=>[`streak:${n}`,`Chuỗi ${n} ngày`]);
      if(partnerCount>=policy.partnerThreshold)awards.push([`partner:${policy.partnerThreshold}`,`Học cùng bạn · ${policy.partnerThreshold} buổi`]);
      for(const [key,title] of awards)if((await insertIgnore("INSERT INTO badges VALUES(?,?,?,?)",uid,key,title,now())).changes)(await notify(uid,`Bạn nhận huy hiệu ${title}`,'progress',key));
    }
  }
  async function validSlot(userId,peer,start,minutes,except='') {
    if(!Number.isSafeInteger(start)||start<=now()||!Number.isInteger(minutes)||minutes<1||minutes>480)fail(400,'Thời gian học phải ở tương lai, thời lượng 1–480 phút.');
    const clash=(await one("SELECT id FROM sessions WHERE id<>? AND status IN ('confirmed','in_progress','rescheduling') AND (proposer IN (?,?) OR partner IN (?,?)) AND start_at<? AND start_at+minutes*60000>?",except,userId,peer,userId,peer,start+minutes*60000,start));
    if(clash)fail(409,'Một trong hai bạn đã có lịch trùng giờ.','schedule_conflict');
  }
  const limits=new Map();
  function limit(ip,key,max) {const k=ip+key,time=now();let x=limits.get(k);if(!x||x.until<time)x={n:0,until:time+60000};if(++x.n>max)fail(429,'Thao tác quá nhanh, hãy thử lại sau một phút.');limits.set(k,x);if(limits.size>20000)for(const[k,v]of limits)if(v.until<time)limits.delete(k);}
  const makeToken=async user=>{const token=randomBytes(32).toString('base64url');(await run("INSERT INTO tokens VALUES(?,?,?)",hash(token),user.id,now()+30*86400000));return {token,user:(await profile(user.id))};};
  const readBody=async(req,max=1024*1024)=>{let bytes=0;const chunks=[];for await(const chunk of req){bytes+=chunk.length;if(bytes>max)fail(413,'Dữ liệu quá lớn.');chunks.push(chunk);}return Buffer.concat(chunks);};
  const jsonBody=async req=>{
    try{
      const body=JSON.parse((await readBody(req)).toString()||'{}');
      if(body===null||typeof body!=='object'||Array.isArray(body))fail(400,'JSON cần là một đối tượng.');
      return body;
    }catch(e){if(e.status)throw e;fail(400,'JSON không hợp lệ.');}
  };
  const send=(res,value,status=200)=>{res.writeHead(status,{'Content-Type':'application/json; charset=utf-8','Cache-Control':'no-store','X-Content-Type-Options':'nosniff'});res.end(JSON.stringify(value));};
  async function handler(req,res) {
    try {
      const url=new URL(req.url,'http://localhost'),path=url.pathname, method=req.method;
      if(method==='GET'&&path==='/health')return send(res,{ok:true,service:'Co-Study',schema:1,databaseEngine:'sqlserver'});
      if(method==='GET'&&(path==='/'||path==='/reset')) {res.writeHead(200,{'Content-Type':'text/html; charset=utf-8','Cache-Control':'no-store','Referrer-Policy':'no-referrer','Content-Security-Policy':"default-src 'self'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; frame-ancestors 'none'"});return res.end(readFileSync(join(here,'public',path==='/reset'?'reset.html':'index.html')));}
      if(path.startsWith('/api/auth/')) {
        limit(req.socket.remoteAddress,path,20);
        const body=await jsonBody(req);
        if(method==='POST'&&path==='/api/auth/register') {
          const email=emailValue(body.email),name=required(body.name,'Họ tên',100),password=passwordHash(passValue(body.password));
          if((await one("SELECT id FROM accounts WHERE email=?",email)))fail(409,'Email đã được đăng ký.');
          return send(res,(await transaction(async ()=>{const id=randomUUID();(await run("INSERT INTO accounts(id,email,name,password,created_at) VALUES(?,?,?,?,?)",id,email,name,password,now()));(await run("INSERT INTO profiles VALUES(?,?)",id,'{}'));return (await makeToken((await account(id))));})),201);
        }
        if(method==='POST'&&path==='/api/auth/login') {
          const user=(await one("SELECT * FROM accounts WHERE email=?",emailValue(body.email)));
          const password=passValue(body.password);
          // Always perform the password KDF, including for an unknown account.
          const valid=passwordMatches(password,user?.password||('0'.repeat(32)+':'+ '0'.repeat(128)));
          if(!user||!valid)fail(401,'Email hoặc mật khẩu không đúng.');if(user.locked)fail(403,'Tài khoản đã bị khóa.');return send(res,(await makeToken(user)));
        }
        if(method==='POST'&&path==='/api/auth/forgot') {
          const email=emailValue(body.email);if(!mail)fail(503,'Máy chủ chưa cấu hình SMTP. Liên hệ người vận hành để bật email khôi phục.','smtp_not_configured');
          const user=(await one("SELECT * FROM accounts WHERE email=?",email));
          if(user){const code=randomBytes(32).toString('base64url');(await run("INSERT INTO resets VALUES(?,?,?)",hash(code),user.id,now()+1800000));try{await mail(email,`${publicUrl}/reset#${code}`);}catch{(await run("DELETE FROM resets WHERE hash=?",hash(code)));fail(502,'Không gửi được email. Hãy thử lại sau.');}}
          return send(res,{message:'Nếu email tồn tại, liên kết khôi phục đã được gửi. Liên kết có hiệu lực 30 phút.'});
        }
        if(method==='POST'&&path==='/api/auth/reset') {
          const code=required(body.token,'Mã khôi phục',200),password=passwordHash(passValue(body.password));
          return send(res,(await transaction(async ()=>{const reset=(await one("SELECT * FROM resets WHERE hash=? AND expires>?",hash(code),now()));if(!reset)fail(400,'Liên kết không hợp lệ hoặc đã hết hạn.');(await run("UPDATE accounts SET password=? WHERE id=?",password,reset.user_id));(await run("DELETE FROM resets WHERE user_id=?",reset.user_id));(await run("DELETE FROM tokens WHERE user_id=?",reset.user_id));return {message:'Đã đổi mật khẩu. Vui lòng đăng nhập lại.'};})));
        }
        fail(404,'API không tồn tại.');
      }
      const token=(req.headers.authorization||'').replace(/^Bearer /,'');
      const t=(await one("SELECT * FROM tokens WHERE hash=? AND expires>?",hash(token),now()));
      const user=t&&(await account(t.user_id));if(!user)fail(401,'Phiên hết hạn. Vui lòng đăng nhập lại.','unauthorized');if(user.locked)fail(403,'Tài khoản đã bị khóa.');
      limit(user.id,'api',300);
      if(path.startsWith('/api/calls')){
        (await run("UPDATE calls SET status='missed',ended_at=? WHERE status='ringing' AND created_at<?",now(),now()-60000));
        (await run("UPDATE calls SET status='ended',ended_at=? WHERE status='active' AND (CASE WHEN caller_seen<recipient_seen THEN caller_seen ELSE recipient_seen END)<?",now(),now()-90000));
      }
      const body=['POST','PUT','PATCH'].includes(method)&&!path.startsWith('/api/uploads')?await jsonBody(req):{};
      if(method==='POST'&&path==='/api/logout'){(await run("DELETE FROM tokens WHERE hash=?",hash(token)));return send(res,{ok:true});}
      if(method==='GET'&&path==='/api/me')return send(res,{user:(await profile(user.id)),rules:(await rules()),progress:(await progress(user.id))});
      if(method==='PUT'&&path==='/api/me') {
        const name=required(body.name,'Họ tên',100), old=(await getProfile(user.id));
        const skills=async (key)=>{const values=body[key]||[];if(!Array.isArray(values)||values.length>20||(await someAsync(values,async id=>typeof id!=='string'||!(await one("SELECT id FROM skills WHERE id=? AND active=1",id)))))fail(400,'Kỹ năng không hợp lệ.');return [...new Set(values)];};
        const data={bio:String(body.bio||'').slice(0,1000),goal:String(body.goal||'').slice(0,500),availability:String(body.availability||'').slice(0,500),share:(await skills('share')),learn:(await skills('learn')),avatar:body.avatar===undefined?old.avatar:(await ownedUpload(user,body.avatar)),featuredBadge:body.featuredBadge||null};
        if(data.featuredBadge&&!(await one("SELECT [key] FROM badges WHERE user_id=? AND [key]=?",user.id,data.featuredBadge)))fail(400,'Huy hiệu chưa được mở khóa.');
        (await transaction(async ()=>{(await run("UPDATE accounts SET name=? WHERE id=?",name,user.id));(await run("MERGE dbo.profiles WITH (HOLDLOCK) AS target USING (VALUES (?,?)) AS source(user_id,data) ON target.user_id=source.user_id WHEN MATCHED THEN UPDATE SET data=source.data WHEN NOT MATCHED THEN INSERT(user_id,data) VALUES(source.user_id,source.data);",user.id,JSON.stringify(data)));}));return send(res,(await profile(user.id)));
      }
      if(method==='GET'&&path==='/api/skills')return send(res,{items:(await q("SELECT * FROM skills WHERE active=1 ORDER BY name"))});
      if(method==='GET'&&path==='/api/partners') {
        const mine=(await getProfile(user.id)),term=(url.searchParams.get('q')||'').toLocaleLowerCase(),skill=url.searchParams.get('skill');
        const page=Math.max(1,Math.min(10000,Number(url.searchParams.get('page'))||1)),size=Math.max(1,Math.min(30,Number(url.searchParams.get('size'))||15));
        const names=new Map((await q("SELECT * FROM skills")).map(s=>[s.id,s.name]));
        const items=(await mapAsync((await q("SELECT id FROM accounts WHERE id<>? AND role='learner' AND locked=0",user.id)),async ({id})=>{
          const p=(await profile(id));const learn=mine.learn||[],share=mine.share||[];
          const forward=learn.length?learn.filter(s=>(p.share||[]).includes(s)).length/learn.length:0;
          const reverse=share.length?share.filter(s=>(p.learn||[]).includes(s)).length/share.length:0;
          const score=Math.round((forward*.65+reverse*.35)*100);
          return {...p,score,connection:(await connected(user.id,id))?.id||null};
        })).filter(p=>(!term||[p.name,p.bio,...(p.share||[]).map(s=>names.get(s)),...(p.learn||[]).map(s=>names.get(s))].join(' ').toLocaleLowerCase().includes(term))&&(!skill||(p.share||[]).includes(skill))).sort((a,b)=>b.score-a.score||a.name.localeCompare(b.name));
        return send(res,{items:items.slice((page-1)*size,page*size),total:items.length,page,size});
      }
      let match;
      if(method==='GET'&&(match=path.match(/^\/api\/partners\/([^/]+)$/))){(await mustAccount(match[1]));return send(res,{user:(await profile(match[1])),reviews:(await q("SELECT TOP (50) r.*,a.name AS authorName FROM reviews r JOIN accounts a ON r.author=a.id WHERE recipient=? ORDER BY created_at DESC",match[1]))});}
      if(method==='GET'&&path==='/api/invitations')return send(res,{items:(await q("SELECT i.*,s.name AS senderName,r.name AS recipientName FROM invitations i JOIN accounts s ON i.sender=s.id JOIN accounts r ON i.recipient=r.id WHERE sender=? OR recipient=? ORDER BY created_at DESC",user.id,user.id))});
      if(method==='POST'&&path==='/api/invitations') {
        const peer=(await mustAccount(required(body.recipient,'Bạn học',100)));if(peer.id===user.id)fail(400,'Không thể mời chính mình.');
        return send(res,(await transaction(async ()=>{
          if((await connected(user.id,peer.id)))fail(409,'Hai bạn đã kết nối.');
          if((await one("SELECT id FROM invitations WHERE status='pending' AND ((sender=? AND recipient=?) OR (sender=? AND recipient=?))",user.id,peer.id,peer.id,user.id)))fail(409,'Đã có lời mời đang chờ.');
          const count=(await one("SELECT COUNT(*) AS n FROM invitations WHERE sender=? AND created_at>=?",user.id,toDay(now())*86400000-7*3600000)).n;
          if(count>=(await rules()).dailyInvites)fail(429,'Bạn đã hết lượt mời hôm nay.');
          const id=randomUUID();(await run("INSERT INTO invitations VALUES(?,?,?,?,?,?)",id,user.id,peer.id,String(body.note||'').slice(0,1000),'pending',now()));(await notify(peer.id,`${user.name} muốn học cùng bạn`,'invitation',id));return {id};
        })),201);
      }
      if(method==='POST'&&(match=path.match(/^\/api\/invitations\/([^/]+)\/(accept|decline)$/)))return send(res,(await transaction(async ()=>{
        const i=(await one("SELECT * FROM invitations WHERE id=? AND recipient=?",match[1],user.id));if(!i)fail(404,'Không tìm thấy lời mời.');if(i.status!=='pending')fail(409,'Lời mời đã được xử lý.');(await mustAccount(i.sender));
        const accepted=match[2]==='accept';(await run("UPDATE invitations SET status=? WHERE id=?",accepted?'accepted':'declined',i.id));
        let thread=null;if(accepted){const [a,b]=[i.sender,user.id].sort();thread=randomUUID();(await insertIgnore("INSERT INTO connections VALUES(?,?,?,?)",thread,a,b,now()));thread=(await connected(a,b)).id;}
        (await notify(i.sender,`${user.name} ${accepted?'đã chấp nhận':'đã từ chối'} lời mời`,'invitation',i.id));return {thread};
      })));
      if(method==='GET'&&path==='/api/threads')return send(res,{items:(await mapAsync((await q("SELECT * FROM connections WHERE a=? OR b=? ORDER BY created_at DESC",user.id,user.id)),async c=>({...c,peer:(await profile(c.a===user.id?c.b:c.a)),last:(await one("SELECT TOP (1) * FROM messages WHERE thread=? ORDER BY id DESC",c.id))||null})))});
      if((match=path.match(/^\/api\/threads\/([^/]+)\/messages$/))) {
        const c=(await connection(user,match[1]));
        if(method==='GET'){const before=Number(url.searchParams.get('before'))||Number.MAX_SAFE_INTEGER,after=Number(url.searchParams.get('after'))||0;const items=(await q("SELECT TOP (50) m.*,u.name AS attachmentName FROM messages m LEFT JOIN uploads u ON u.id=m.attachment WHERE thread=? AND m.id<? AND m.id>? ORDER BY m.id DESC",c.id,before,after)).reverse();return send(res,{items,peer:(await profile(c.a===user.id?c.b:c.a)),nextBefore:items[0]?.id||null});}
        if(method==='POST')return send(res,(await transaction(async ()=>{
          const text=String(body.text||'').trim();if(text.length>5000||(!text&&!body.attachment))fail(400,'Tin nhắn rỗng hoặc quá 5000 ký tự.');
          const clientId=required(body.clientId,'Mã tin nhắn',100),attachment=(await ownedUpload(user,body.attachment));
          const old=(await one("SELECT * FROM messages WHERE sender=? AND client_id=?",user.id,clientId));if(old){if(old.thread!==c.id)fail(409,'Mã tin nhắn đã được dùng.');return old;}
          const result=(await run("INSERT INTO messages(thread,sender,[text],attachment,client_id,created_at) VALUES(?,?,?,?,?,?)",c.id,user.id,text,attachment,clientId,now()));(await notify(c.a===user.id?c.b:c.a,`${user.name}: ${text.slice(0,100)||'Đã gửi tệp'}`,'message',c.id));return (await one("SELECT * FROM messages WHERE id=?",Number(result.lastInsertRowid)));
        })),201);
      }
      if(method==='POST'&&path==='/api/uploads') {
        const name=required(url.searchParams.get('name'),'Tên tệp',200).replace(/[\\/\r\n]/g,'_'),mime=String(req.headers['content-type']||'application/octet-stream').split(';')[0];
        if(!['image/jpeg','image/png','image/webp','application/pdf','text/plain','application/zip','application/octet-stream','application/vnd.openxmlformats-officedocument.wordprocessingml.document'].includes(mime))fail(415,'Chỉ hỗ trợ ảnh JPG/PNG/WebP, PDF, TXT, ZIP và DOCX.');
        const bytes=await readBody(req,8*1024*1024);if(!bytes.length)fail(400,'Tệp rỗng.');const id=randomUUID(),file=join(uploadDir,id);writeFileSync(file,bytes,{flag:'wx'});
        try{(await run("INSERT INTO uploads VALUES(?,?,?,?,?)",id,user.id,name,mime,bytes.length));}catch(e){unlinkSync(file);throw e;}return send(res,{id,name,mime,size:bytes.length},201);
      }
      if(method==='GET'&&(match=path.match(/^\/api\/uploads\/([^/]+)$/))) {
        const f=(await one("SELECT * FROM uploads WHERE id=?",match[1]));if(!f)fail(404,'Không tìm thấy tệp.');
        const message=(await one("SELECT m.id FROM messages m JOIN connections c ON c.id=m.thread WHERE attachment=? AND (c.a=? OR c.b=?)",f.id,user.id,user.id));
        const avatar=(await one("SELECT user_id FROM profiles WHERE JSON_VALUE(data,'$.avatar')=?",f.id));
        const report=(await one("SELECT id FROM reports WHERE attachment=? AND owner=?",f.id,user.id))||(await one("SELECT e.id FROM report_events e JOIN reports r ON r.id=e.report_id WHERE e.attachment=? AND r.owner=?",f.id,user.id));
        const staff=['moderator','admin'].includes(user.role)&&((await one("SELECT id FROM reports WHERE attachment=?",f.id))||(await one("SELECT id FROM evidence WHERE attachment=?",f.id))||(await one("SELECT id FROM report_events WHERE attachment=?",f.id)));
        if(f.owner!==user.id&&!message&&!avatar&&!report&&!staff)fail(404,'Không tìm thấy tệp.');
        res.writeHead(200,{'Content-Type':f.mime,'Content-Disposition':`attachment; filename*=UTF-8''${encodeURIComponent(f.name)}`,'X-Content-Type-Options':'nosniff','Cache-Control':'private, no-store'});return res.end(readFileSync(join(uploadDir,f.id)));
      }
      if(method==='GET'&&path==='/api/sessions')return send(res,{items:(await mapAsync((await q("SELECT * FROM sessions WHERE proposer=? OR partner=? ORDER BY start_at DESC",user.id,user.id)),sessionView))});
      if(method==='POST'&&path==='/api/sessions')return send(res,(await transaction(async ()=>{
        const peer=(await mustAccount(required(body.partner,'Bạn học',100)));if(!(await connected(user.id,peer.id)))fail(403,'Cần kết nối trước khi đề xuất lịch học.');(await validSlot(user.id,peer.id,body.startAt,body.minutes));
        const id=randomUUID();(await run("INSERT INTO sessions(id,proposer,partner,subject,start_at,minutes,mode,created_at) VALUES(?,?,?,?,?,?,?,?)",id,user.id,peer.id,required(body.subject,'Chủ đề',200),body.startAt,body.minutes,required(body.mode,'Địa điểm/hình thức',200),now()));(await run("INSERT INTO session_events(session_id,actor,action,at,detail) VALUES(?,?,?,?,?)",id,user.id,'propose',now(),''));(await notify(peer.id,`${user.name} đề xuất lịch học`,'session',id));return (await sessionView((await participant(user,id))));
      })),201);
      if(method==='POST'&&(match=path.match(/^\/api\/sessions\/([^/]+)\/(accept|decline|reschedule|cancel|start|complete|attendance|review)$/)))return send(res,(await transaction(async ()=>{
        const s=(await participant(user,match[1])),action=match[2];(await mustAccount(other(s,user.id)));
        if(body.version!==s.version)fail(409,'Lịch đã thay đổi. Hãy tải lại trước khi thao tác.','stale_version');
        let reason=String(body.reason||'').slice(0,1000);
        if(action==='accept'||action==='decline') {
          const proposer=s.status==='rescheduling'?s.change_by:s.proposer;
          if(!['pending','rescheduling'].includes(s.status)||proposer===user.id)fail(409,'Chỉ người nhận được phản hồi đề xuất đang chờ.');
          if(action==='accept'){const slot=s.proposal?JSON.parse(s.proposal):{startAt:s.start_at,minutes:s.minutes};(await validSlot(user.id,other(s,user.id),slot.startAt,slot.minutes,s.id));(await run("UPDATE sessions SET status='confirmed',start_at=?,minutes=?,proposal=NULL,change_by=NULL WHERE id=?",slot.startAt,slot.minutes,s.id));}
          else (await run("UPDATE sessions SET status=?,proposal=NULL,change_by=NULL WHERE id=?",s.status==='rescheduling'?'confirmed':'declined',s.id));
        } else if(action==='reschedule') {
          if(s.status!=='confirmed'||s.start_at<=now())fail(409,'Chỉ đổi lịch đã xác nhận và chưa bắt đầu.');reason=required(body.reason,'Lý do');(await validSlot(user.id,other(s,user.id),body.startAt,body.minutes,s.id));(await run("UPDATE sessions SET status='rescheduling',proposal=?,change_by=?,reason=? WHERE id=?",JSON.stringify({startAt:body.startAt,minutes:body.minutes}),user.id,reason,s.id));
        } else if(action==='cancel') {
          if(!['pending','confirmed','rescheduling'].includes(s.status))fail(409,'Không thể hủy lịch ở trạng thái này.');reason=required(body.reason,'Lý do');(await run("UPDATE sessions SET status='canceled',reason=?,proposal=NULL WHERE id=?",reason,s.id));
        } else if(action==='start') {
          if(s.status!=='confirmed'||now()<s.start_at||now()>s.start_at+s.minutes*60000)fail(409,'Chỉ bắt đầu trong khung giờ đã xác nhận.');(await run("UPDATE sessions SET status='in_progress',started_at=? WHERE id=?",now(),s.id));
        } else if(action==='complete') {
          const policy=(await rules());if(s.status!=='in_progress'||!s.started_at||now()-s.started_at<policy.minimumMinutes*60000||s.minutes<policy.minimumMinutes)fail(409,`Cần học ít nhất ${policy.minimumMinutes} phút kể từ khi bắt đầu.`);
          (await run("UPDATE sessions SET status='awaiting_attendance',completed_at=?,policy=? WHERE id=?",now(),JSON.stringify(policy),s.id));(await run("INSERT INTO attendance VALUES(?,?,?)",s.id,user.id,now()));
        } else if(action==='attendance') {
          if(s.status!=='awaiting_attendance'||now()-s.completed_at>JSON.parse(s.policy).confirmationHours*3600000)fail(409,'Chưa thể xác nhận hoặc đã quá hạn xác nhận.');
          if((await one("SELECT user_id FROM attendance WHERE session_id=? AND user_id=?",s.id,user.id)))fail(409,'Bạn đã xác nhận.');(await run("INSERT INTO attendance VALUES(?,?,?)",s.id,user.id,now()));
          if((await one("SELECT COUNT(*) AS n FROM attendance WHERE session_id=?",s.id)).n===2){(await run("UPDATE sessions SET status='completed' WHERE id=?",s.id));(await award({...s,status:'completed'}));}
        } else if(action==='review') {
          if(s.status!=='completed'||!Number.isInteger(body.stars)||body.stars<1||body.stars>5)fail(400,'Chỉ đánh giá 1–5 sao sau buổi học đã được hai bên xác nhận.');
          if((await one("SELECT author FROM reviews WHERE session_id=? AND author=?",s.id,user.id)))fail(409,'Bạn đã đánh giá buổi học này.');(await run("INSERT INTO reviews VALUES(?,?,?,?,?,?)",s.id,user.id,other(s,user.id),body.stars,String(body.text||'').slice(0,2000),now()));
        }
        (await run("UPDATE sessions SET version=version+1 WHERE id=?",s.id));(await run("INSERT INTO session_events(session_id,actor,action,at,detail) VALUES(?,?,?,?,?)",s.id,user.id,action,now(),reason));(await notify(other(s,user.id),`${user.name} cập nhật buổi học: ${s.subject}`,'session',s.id));return (await sessionView((await participant(user,s.id))));
      })));
      if(method==='GET'&&path==='/api/progress')return send(res,(await progress(user.id)));
      if(method==='GET'&&path==='/api/notifications')return send(res,{items:(await q("SELECT TOP (100) * FROM notifications WHERE user_id=? ORDER BY id DESC",user.id))});
      if(method==='POST'&&(match=path.match(/^\/api\/notifications\/(\d+)\/read$/))){const result=(await run("UPDATE notifications SET [read]=1 WHERE id=? AND user_id=?",Number(match[1]),user.id));if(!result.changes)fail(404,'Không tìm thấy thông báo.');return send(res,{ok:true});}
      if(method==='GET'&&path==='/api/evidence')return send(res,{items:(await q("SELECT * FROM evidence WHERE owner=? ORDER BY created_at DESC",user.id)).map(e=>({...e,skills:JSON.parse(e.skills)}))});
      if(method==='POST'&&path==='/api/evidence')return send(res,(await transaction(async ()=>{
        const skills=body.skills;if(!Array.isArray(skills)||!skills.length||skills.length>20||(await someAsync(skills,async id=>typeof id!=='string'||!(await one("SELECT id FROM skills WHERE id=? AND active=1",id)))))fail(400,'Chọn kỹ năng hợp lệ.');
        const id=randomUUID();(await run("INSERT INTO evidence(id,owner,skills,detail,attachment,created_at) VALUES(?,?,?,?,?,?)",id,user.id,JSON.stringify(skills),required(body.detail,'Mô tả'),(await ownedUpload(user,body.attachment)),now()));(await mapAsync((await q("SELECT id FROM accounts WHERE role IN ('moderator','admin') AND locked=0")),async a=>(await notify(a.id,`${user.name} gửi minh chứng kỹ năng`,'evidence',id))));return {id};
      })),201);
      if(method==='GET'&&path==='/api/reports')return send(res,{items:(await mapAsync((await q("SELECT * FROM reports WHERE owner=? ORDER BY created_at DESC",user.id)),async r=>({...r,subjectName:(await account(r.subject)).name,events:(await q("SELECT * FROM report_events WHERE report_id=? ORDER BY id",r.id))})))});
      if(method==='POST'&&path==='/api/reports')return send(res,(await transaction(async ()=>{
        const subject=(await mustAccount(required(body.subject,'Người bị báo cáo',100)));if(subject.id===user.id)fail(400,'Không thể báo cáo chính mình.');const id=randomUUID();(await run("INSERT INTO reports VALUES(?,?,?,?,?,?,?)",id,user.id,subject.id,required(body.detail,'Nội dung báo cáo'),(await ownedUpload(user,body.attachment)),'NEW',now()));(await mapAsync((await q("SELECT id FROM accounts WHERE role='moderator' AND locked=0")),async a=>(await notify(a.id,'Có báo cáo mới','report',id))));return {id};
      })),201);
      if(method==='POST'&&(match=path.match(/^\/api\/reports\/([^/]+)\/supplement$/)))return send(res,(await transaction(async ()=>{
        const r=(await one("SELECT * FROM reports WHERE id=? AND owner=?",match[1],user.id));if(!r)fail(404,'Không tìm thấy báo cáo.');if(r.status!=='NEEDS_INFO')fail(409,'Báo cáo chưa yêu cầu bổ sung.');(await run("INSERT INTO report_events(report_id,actor,action,detail,attachment,at) VALUES(?,?,?,?,?,?)",r.id,user.id,'SUPPLY_INFO',required(body.detail,'Nội dung bổ sung'),(await ownedUpload(user,body.attachment)),now()));(await run("UPDATE reports SET status='IN_REVIEW' WHERE id=?",r.id));(await mapAsync((await q("SELECT id FROM accounts WHERE role='moderator'")),async a=>(await notify(a.id,'Báo cáo đã được bổ sung','report',r.id))));return {ok:true};
      })));
      if(method==='GET'&&path==='/api/calls')return send(res,{items:(await mapAsync((await q("SELECT * FROM calls WHERE (caller=? OR recipient=?) AND status IN ('ringing','active') AND created_at>? ORDER BY created_at DESC",user.id,user.id,now()-7200000)),async c=>({...c,callerName:(await account(c.caller)).name,recipientName:(await account(c.recipient)).name})))});
      if(method==='POST'&&path==='/api/calls')return send(res,(await transaction(async ()=>{
        const c=(await connection(user,required(body.thread,'Hội thoại',100))),peer=c.a===user.id?c.b:c.a;
        (await run("UPDATE calls SET status='missed',ended_at=? WHERE status='ringing' AND created_at<?",now(),now()-60000));
        if((await one("SELECT id FROM calls WHERE status IN ('ringing','active') AND created_at>? AND (caller IN (?,?) OR recipient IN (?,?))",now()-7200000,user.id,peer,user.id,peer)))fail(409,'Một trong hai bạn đang trong cuộc gọi khác.');
        const id=randomUUID();(await run("INSERT INTO calls(id,thread,caller,recipient,video,created_at,caller_seen,recipient_seen) VALUES(?,?,?,?,?,?,?,?)",id,c.id,user.id,peer,body.video?1:0,now(),now(),now()));(await notify(peer,`${user.name} đang gọi ${body.video?'video':'thoại'}`,'call',id));return (await one("SELECT * FROM calls WHERE id=?",id));
      })),201);
      if((match=path.match(/^\/api\/calls\/([^/]+)(?:\/(accept|decline|end|signals))?$/))) {
        const call=(await one("SELECT * FROM calls WHERE id=? AND (caller=? OR recipient=?)",match[1],user.id,user.id));if(!call)fail(404,'Không tìm thấy cuộc gọi.');(await connection(user,call.thread));
        const action=match[2];
        if(method==='GET'&&!action)return send(res,{...call,iceServers:options.iceServers||JSON.parse(process.env.ICE_SERVERS||'[]')});
        if(method==='GET'&&action==='signals'){
          const field=user.id===call.caller?'caller_seen':'recipient_seen';
          (await run(`UPDATE calls SET ${field}=? WHERE id=?`,now(),call.id));
          return send(res,{items:(await q("SELECT TOP (100) * FROM signals WHERE call_id=? AND sender<>? AND id>? ORDER BY id",call.id,user.id,Number(url.searchParams.get('after'))||0)).map(s=>({...s,payload:JSON.parse(s.payload)})),status:call.status});
        }
        if(method==='POST'&&action==='signals'){
          if(!['ringing','active'].includes(call.status))fail(409,'Cuộc gọi đã kết thúc.');if(!body.payload||!['offer','answer','candidate'].includes(body.payload.type)||JSON.stringify(body.payload).length>64000)fail(400,'Tín hiệu không hợp lệ.');if(body.payload.type==='offer'&&user.id!==call.caller||body.payload.type==='answer'&&user.id!==call.recipient)fail(403,'Sai vai trò tín hiệu.');(await run("INSERT INTO signals(call_id,sender,payload,created_at) VALUES(?,?,?,?)",call.id,user.id,JSON.stringify(body.payload),now()));return send(res,{ok:true});
        }
        if(method==='POST'&&['accept','decline','end'].includes(action))return send(res,(await transaction(async ()=>{
          if(!['ringing','active'].includes(call.status))fail(409,'Cuộc gọi đã kết thúc.');
          if(action!=='end'&&(call.recipient!==user.id||call.status!=='ringing'))fail(403,'Chỉ người nhận được phản hồi lời gọi đang chờ.');
          const state=action==='accept'?'active':action==='decline'?'declined':'ended';(await run("UPDATE calls SET status=?,ended_at=? WHERE id=?",state,state==='active'?null:now(),call.id));
          if(state==='active')(await run("UPDATE calls SET caller_seen=?,recipient_seen=? WHERE id=?",now(),now(),call.id));
          if(state!=='active')(await insertIgnore("INSERT INTO messages(thread,sender,[text],client_id,created_at) VALUES(?,?,?,?,?)",call.thread,user.id,`Cuộc gọi ${call.video?'video':'thoại'}: ${state}`,`call:${call.id}`,now()));return {status:state};
        })));
      }
      // Integration contract for Lanh/Nguyen: these endpoints are staff-only, not shortcuts in User UI.
      if(path.startsWith('/api/staff/')) {
        if(!['moderator','admin'].includes(user.role))fail(403,'Không có quyền kiểm duyệt.');
        if(method==='GET'&&path==='/api/staff/reports')return send(res,{items:(await q("SELECT * FROM reports ORDER BY created_at DESC"))});
        if(method==='GET'&&path==='/api/staff/evidence')return send(res,{items:(await q("SELECT * FROM evidence ORDER BY created_at DESC"))});
        if(method==='POST'&&(match=path.match(/^\/api\/staff\/evidence\/([^/]+)$/)))return send(res,(await transaction(async ()=>{
          const e=(await one("SELECT * FROM evidence WHERE id=?",match[1]));if(!e)fail(404,'Không tìm thấy minh chứng.');if(e.status!=='pending')fail(409,'Minh chứng đã được duyệt.');if(e.owner===user.id)fail(403,'Không tự duyệt minh chứng.');if(!['approved','rejected'].includes(body.status))fail(400,'Trạng thái không hợp lệ.');const note=required(body.note,'Lý do');(await run("UPDATE evidence SET status=?,note=?,reviewer=? WHERE id=?",body.status,note,user.id,e.id));(await notify(e.owner,`Minh chứng: ${body.status==='approved'?'đã duyệt':'từ chối'}`,'evidence',e.id));return {ok:true};
        })));
        if(method==='POST'&&(match=path.match(/^\/api\/staff\/reports\/([^/]+)$/)))return send(res,(await transaction(async ()=>{
          const r=(await one("SELECT * FROM reports WHERE id=?",match[1]));if(!r)fail(404,'Không tìm thấy báo cáo.');
          const transitions={NEW:['IN_REVIEW'],IN_REVIEW:['NEEDS_INFO','ESCALATED','RESOLVED','DISMISSED'],NEEDS_INFO:['IN_REVIEW'],ESCALATED:['RETURNED','RESOLVED'],RETURNED:['IN_REVIEW','ESCALATED']};
          if(body.expectedStatus!==r.status)fail(409,'Trạng thái đã thay đổi.');if(!transitions[r.status]?.includes(body.status))fail(409,'Không thể chuyển trạng thái.');if(r.status==='ESCALATED'&&user.role!=='admin')fail(403,'Chỉ Admin quyết định báo cáo đã chuyển cấp.');
          const detail=required(body.detail,'Lý do');(await run("UPDATE reports SET status=? WHERE id=?",body.status,r.id));(await run("INSERT INTO report_events(report_id,actor,action,detail,at) VALUES(?,?,?,?,?)",r.id,user.id,body.status,detail,now()));(await notify(r.owner,`Báo cáo: ${body.status}`,'report',r.id));return {ok:true};
        })));
      }
      fail(404,'API không tồn tại.');
    } catch(error) {
      if([2601,2627].includes(error.number))Object.assign(error,{status:409,code:'duplicate_record',message:'Dữ liệu đã tồn tại. Hãy tải lại trước khi thao tác.'});
      if(error.number===1205)Object.assign(error,{status:409,code:'concurrent_update',message:'Dữ liệu đang được thay đổi từ phiên khác. Hãy tải lại và thử lại.'});
      if(error.number===547)Object.assign(error,{status:400,code:'invalid_relation',message:'Dữ liệu liên quan không còn hợp lệ. Hãy tải lại danh sách.'});
      if(!res.headersSent)send(res,{error:error.status?error.message:'Lỗi máy chủ. Vui lòng thử lại.',code:error.code||'server_error'},error.status||500);
      else res.end();
      if(!error.status)console.error(error);
    }
  }
  const server=http.createServer(handler);
  server.requestTimeout=30000;server.headersTimeout=15000;
  async function seed(includeDemo = false) {
    const password=process.env.SEED_PASSWORD||'StudyDemo!2026';
    const skills=['Kotlin','Android','Figma','UI/UX','C++','Python','Java','SQL','Tiếng Anh','JavaScript','Git','Toán'];
    (await transaction(async ()=>{
      (await mapAsync(skills,async (name,i)=>(await insertIgnore("INSERT INTO skills(id,name) VALUES(?,?)",`skill-${i+1}`,name))));
      const people=[['anh@costudy.example','Ngọc Anh','learner'],['minhanh@costudy.example','Minh Anh','learner'],['huy@costudy.example','Quang Huy','learner'],['moderator@costudy.example','Kiểm duyệt Lanh','moderator'],['admin@costudy.example','Admin Nguyên','admin']];
      people.push(['reviewer@costudy.example','Kiểm duyệt 2','moderator']);
      for(let i=4;i<=30;i++)people.push([`student${i}@costudy.example`,`Bạn học ${i}`,'learner']);
      for(const [email,name,role]of people){
        if((await one("SELECT id FROM accounts WHERE email=?",email)))continue;
        const id=randomUUID();(await run("INSERT INTO accounts VALUES(?,?,?,?,?,?,?)",id,email,name,passwordHash(password),role,0,now()));
        const special={
          'anh@costudy.example':{share:['skill-1','skill-2'],learn:['skill-3','skill-4'],bio:'Mình học Android và muốn cùng bạn luyện thiết kế giao diện.'},
          'minhanh@costudy.example':{share:['skill-3','skill-4'],learn:['skill-1','skill-2'],bio:'Chia sẻ Figma, cùng học Kotlin và Android mỗi ngày.'},
          'huy@costudy.example':{share:['skill-3','skill-10'],learn:['skill-1'],bio:'Thích thiết kế sản phẩm, đang tìm bạn học lập trình di động.'}
        }[email]||{share:[`skill-${(people.findIndex(p=>p[0]===email)%12)+1}`],learn:[`skill-${((people.findIndex(p=>p[0]===email)+2)%12)+1}`],bio:'Dữ liệu mẫu phục vụ học tập'};
        (await run("INSERT INTO profiles VALUES(?,?)",id,JSON.stringify({goal:'Cùng tiến bộ mỗi ngày',availability:'19:00–21:00 các ngày trong tuần',...special})));
      }
    }));
    if(includeDemo)(await transaction(async ()=>{
      const a=(await one("SELECT id FROM accounts WHERE email=?",'anh@costudy.example')).id;
      const b=(await one("SELECT id FROM accounts WHERE email=?",'minhanh@costudy.example')).id;
      const c=(await one("SELECT id FROM accounts WHERE email=?",'huy@costudy.example')).id;
      const moderator=(await one("SELECT id FROM accounts WHERE email=?",'moderator@costudy.example')).id;
      for(const [index,peer]of [b,c].entries()){
        const [x,y]=[a,peer].sort();(await insertIgnore("INSERT INTO connections VALUES(?,?,?,?)",`demo-thread-${index+1}`,x,y,now()-86400000));
        const thread=(await connected(a,peer)).id;
        const messages=['Chào bạn, mình cùng trao đổi kỹ năng nhé!','Được chứ! Bạn muốn học phần nào trước?','Mình muốn luyện Figma và có thể chia sẻ Kotlin.','Vậy mình đặt lịch học cùng nhau nhé.'];
        for(let i=0;i<messages.length;i++)(await insertIgnore("INSERT INTO messages(thread,sender,[text],client_id,created_at) VALUES(?,?,?,?,?)",thread,i%2===0?a:peer,messages[i],`demo-chat-${index}-${i}`,now()-3600000+(i*60000)));
      }
      for(let i=0;i<7;i++){
        const id=`demo-completed-${i+1}`,completed=now()-(6-i)*86400000-3600000;
        (await insertIgnore("INSERT INTO sessions(id,proposer,partner,subject,start_at,minutes,mode,status,started_at,completed_at,policy,created_at) VALUES(?,?,?,?,?,?,?,'completed',?,?,?,?)",id,a,b,i%2?'Thực hành Kotlin':'Thực hành Figma',completed-3600000,60,'Trực tuyến',completed-3600000,completed,JSON.stringify((await rules())),completed-86400000));
        for(const uid of [a,b])(await insertIgnore("INSERT INTO attendance VALUES(?,?,?)",id,uid,completed+60000));
        (await insertIgnore("INSERT INTO reviews VALUES(?,?,?,?,?,?)",id,a,b,5,'Bạn chia sẻ dễ hiểu, buổi học hiệu quả.',completed+120000));
        (await award((await one("SELECT * FROM sessions WHERE id=?",id))));
      }
      const tomorrow=now()+86400000;
      for(const [id,peer,subject,state,start]of [['demo-upcoming',b,'Kotlin Activity & Intent','confirmed',tomorrow],['demo-pending',c,'Thiết kế component Figma','pending',tomorrow+7200000]]){
        (await insertIgnore("INSERT INTO sessions(id,proposer,partner,subject,start_at,minutes,mode,status,created_at) VALUES(?,?,?,?,?,?,?,?,?)",id,a,peer,subject,start,60,'Trực tuyến',state,now()));
      }
      (await insertIgnore("INSERT INTO invitations VALUES(?,?,?,?,?,?)",'demo-invitation',(await one("SELECT id FROM accounts WHERE email=?",'student4@costudy.example')).id,a,'Mình muốn cùng bạn luyện Kotlin.','pending',now()));
      (await insertIgnore("INSERT INTO evidence(id,owner,skills,detail,status,note,reviewer,created_at) VALUES(?,?,?,?,?,?,?,?)",'demo-evidence-approved',a,JSON.stringify(['skill-1']),'Minh chứng mẫu: ứng dụng Android trong học phần.','approved','Đã duyệt dữ liệu mẫu.',moderator,now()-86400000));
      (await insertIgnore("INSERT INTO reports VALUES(?,?,?,?,?,?,?)",'demo-report-needs-info',a,c,'Báo cáo mẫu để trình diễn luồng bổ sung bằng chứng.',null,'NEEDS_INFO',now()-86400000));
      if(!(await one("SELECT id FROM report_events WHERE report_id=?",'demo-report-needs-info')))(await run("INSERT INTO report_events(report_id,actor,action,detail,at) VALUES(?,?,?,?,?)",'demo-report-needs-info',moderator,'NEEDS_INFO','Vui lòng bổ sung mô tả tình huống và bằng chứng.',now()-3600000));
      if(!(await one("SELECT id FROM notifications WHERE user_id=? AND kind='report' AND target=?",a,'demo-report-needs-info')))(await notify(a,'Báo cáo mẫu cần bổ sung thông tin','report','demo-report-needs-info'));
    }));
    return {accounts:(await one("SELECT COUNT(*) AS n FROM accounts")).n,skills:skills.length,demo:includeDemo};
  }
  return {server,handler,db,seed,close:async()=>{if(server.listening)await new Promise((resolve,reject)=>server.close(error=>error?reject(error):resolve()));await db.close();}};
}

if(process.argv[1]&&resolve(process.argv[1])===fileURLToPath(import.meta.url)) {
  try {
  const service=(await createService());
  if(process.argv.includes('--seed')||process.argv.includes('--seed-demo')){console.log('Seed complete:',(await service.seed(process.argv.includes('--seed-demo'))));await service.db.close();}
  else service.server.listen(Number(process.env.PORT||8080),process.env.HOST||'127.0.0.1',()=>console.log(`Co-Study listening on ${process.env.HOST||'127.0.0.1'}:${service.server.address().port}`));
  } catch(error) { console.error('Không khởi động được backend SQL Server:',error.message);process.exitCode=1; }
}
