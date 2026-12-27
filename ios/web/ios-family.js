'use strict';
/* EGO's family commands run before model selection. The input here is one user
   utterance, never an attachment, a history entry or generated text. */
(()=>{
const localText=(lang,zh,ug,en)=>lang==='ug'?ug:lang==='en'?en:zh;
const ui=(...items)=>localText(S.cfg.lang,...items);
const choose=(lang,key)=>words[key]?words[key][lang==='ug'?1:lang==='en'?2:0]:key;
const clean=s=>String(s||'').normalize('NFKC').toLowerCase()
 .replace(/ک/g,'ك').replace(/ی/g,'ي').replace(/[\u200b-\u200f\u202a-\u202e\u2066-\u2069\u064b-\u065fـ]/g,'')
 .replace(/[٠-٩۰-۹]/g,c=>String(c.charCodeAt(0)&15)).replace(/[،。！？؟?!,.؛;"“”]/g,' ').replace(/\s+/g,' ').trim();
const map=new Map();
'نۆل بىر ئىككى ئۈچ تۆت بەش ئالتە يەتتە سەككىز توققۇز'.split(' ').forEach((w,i)=>map.set(w,i));
'ئون يىگىرمە ئوتتۇز قىرىق ئەللىك ئاتمىش يەتمىش سەكسەن توقسان'.split(' ').forEach((w,i)=>map.set(w,10*(1+i)));
'zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen'.split(' ').forEach((w,i)=>map.set(w,i));
'twenty thirty forty fifty sixty seventy eighty ninety'.split(' ').forEach((w,i)=>map.set(w,20+10*i));
map.set('يەتتى',7);map.set('ئالتى',6);map.set('ئىكككى',2);
function numbers(q){
 const digits='零一二三四五六七八九';
 const text=q.replace(/两/g,'二').replace(/[一二三四五六七八九十零]+/g,s=>{
  if(s==='十')return '10';
  if(s.length===1)return String(digits.indexOf(s));
  if(s.length===2&&s[0]==='零')return '0'+digits.indexOf(s[1]);
  if(!/^[一二三四五六七八九]?十[一二三四五六七八九]?$/.test(s))return s;
  const [d,u]=s.split('十');return String(10*(d?digits.indexOf(d):1)+(u?digits.indexOf(u):0));
 });
 const parts=text.split(' '),out=[];
 for(let part of parts){
  if(!map.has(part)){
   const stem=part.replace(/(دە|دا|تە|تا|گە|غا|كە|قا|دىن|تىن)$/,'');
   if(map.has(stem))part=stem;
  }
  if(map.has(part)){
   const n=map.get(part),prev=out[out.length-1];
   if(n>0&&n<10&&/^[1-9]0$/.test(prev))out[out.length-1]=String(+prev+n);
   else out.push(String(n));
  }else out.push(part);
 }
 return out.join(' ');
}
function duration(q){
 if(/[-−]\s*\d|负|يېرىم.*\d|\d.*يېرىم|\d.*半|半.*\d/.test(q))return -1;
 const str=numbers(q).replace(/يېرىم سائەت|半小时|half an hour/,'30分钟');
 let seconds=0,previous=3601,valid=true;
 const rest=str.replace(/(\d+)\s*(个?小时|分钟?|秒钟?|مىنۇت|مېنۇت|سېكۇنت|سائەت|hours?\b|minutes?\b|seconds?\b)/g,(_,num,unit)=>{
  const scale=/小时|سائەت|hour/.test(unit)?3600:/秒|سېكۇنت|second/.test(unit)?1:60;
  if(scale>=previous)valid=false;
  seconds+=Number(num)*scale;previous=scale;return ' ';
 });
 return !valid||/\d/.test(rest)||seconds>604800?-1:seconds;
}
function clock(q){
 const s=numbers(q).replace(/يېرىم[د][اە]/g,'يېرىم');
 const match=/(?:سائەت\s*|ساۋەت\s*|^|[^0-9])(\d{1,2})(?:\s*[:点时]\s*(\d{1,2}|半)?|\s+(\d{1,2}|يېرىم))?(?![0-9])/.exec(s);
 if(!match||/\d/.test(s.replace(match[0],''))||/\d+\s*(?:ياكى|到|或|or)/.test(s))return null;
 let h=+match[1];const sub=match[2]||match[3]||0,m=/半|يېرىم/.test(sub)?30:+sub;
 const pm=/下午|晚上|傍晚|چۈشتىن كېيىن|كەچ|ئاخشام|چۈشتە|中午|pm\b|evening/.test(s);
 const am=/早|上午|凌晨|ئەتىگەن|سەھەر|تاڭ|am\b|morning/.test(s);
 if(h>23||m>59||am&&pm||am&&h>12||pm&&h===0)return null;
 if(!pm&&!am&&h>=1&&h<=12&&!/0[1-9]:/.test(s))return 'ampm';
 if(h<12&&pm)h+=12;
 if(h===12&&am)h=0;
 return {hour:h,minute:m};
}
const zones=['phone','Asia/Shanghai','Asia/Urumqi'];
const zoneKey=z=>z==='Asia/Shanghai'?'bjClock':z==='Asia/Urumqi'?'homeClock':'phoneClock';
const localZone=z=>z==='phone'||!z?Intl.DateTimeFormat().resolvedOptions().timeZone:z;
function parts(time,zone){
 const fmt=new Intl.DateTimeFormat('en-GB',{timeZone:localZone(zone),year:'numeric',month:'2-digit',day:'2-digit',hour:'2-digit',minute:'2-digit',second:'2-digit',hourCycle:'h23'});
 const obj={};for(const {type,value} of fmt.formatToParts(new Date(time)))if(type!=='literal')obj[type]=+value;
 return obj;
}
function displayTime(hour,minute){return String(hour).padStart(2,'0')+':'+String(minute).padStart(2,'0');}
function stamp(time,zone){
 const {hour,minute}=parts(time,zone);return displayTime(hour,minute);
}
function nextOccurrence(hour,minute,zone,tomorrow){
 const now=Date.now(),d=parts(now,zone);
 // Resolve the requested clock via the zone at the target date including DST.
 const next=tomorrow||d.hour*60+d.minute>=hour*60+minute;
 const target=Date.UTC(d.year,d.month-1,d.day+Number(next),hour,minute);
 let when=target;
 for(let i=0;i<3;i++){
  const v=parts(when,zone);
  const delta=target-Date.UTC(v.year,v.month-1,v.day,v.hour,v.minute,v.second);
  if(delta===0)return when;
  when+=delta;
 }
 return NaN;
}
const nameOf=p=>p.names.split(/[,،，/\n]/)[0].trim();
const validNumber=n=>/^(?:\+86)?1[3-9]\d{9}$/.test(n);
const validName=n=>/^[\u0621-\u063a\u0641-\u064a\u0671-\u06d5A-Za-z\u4e00-\u9fff '\-]{1,32}$/.test(n);
const aliases=p=>p.names.split(/[,،，/\n]/).map(clean).filter(Boolean);
const isUy=name=>/[\u0621-\u06ff]/.test(name);
const identify=(q,p)=>aliases(p).some(name=>q.includes(name));
function precise(q,p){
 const who=q.replace(/^(?:给|帮我给|请给|请打给|帮我打给|打给|呼叫|call |phone )/,'')
   .replace(/打个?电话$|(?:غا|گە|قا|كە) (?:تېلې ?فون|تېلفون|تېلېفۇن|تېلىفون|قوڭغۇراق)(?: قىل| قىلىڭ| قىلىپ بەر| قىلىپ بېرىڭ| ئۇر| ئۇرۇپ بەر| ئۇرۇڭ)?$/,'').trim();
 return aliases(p).includes(who);
}
function uid(){const a=new Uint32Array(3);crypto.getRandomValues(a);return Array.from(a,n=>n.toString(16).padStart(8,'0')).join('');}
let store,loading,pending=null,epoch=0,writing=false;
const fresh=()=>({contacts:[],reminders:[],zone:'',practice:true});
async function load(){
 if(store)return store;
 if(!loading)loading=(async()=>{
  const item=await iosCall('get',{key:'family'});
  const obj=item.value?JSON.parse(item.value):fresh();
  if(!Array.isArray(obj.contacts)||!Array.isArray(obj.reminders))throw Error('storeError');
  if(!zones.includes(obj.zone))obj.zone='';
  if(obj.practice!==false)obj.practice=true;
  return store=obj;
 })().finally(()=>loading=null);
 return loading;
}
const activeRows=()=>store.reminders.filter(r=>r.daily||r.due>Date.now());
async function change(delta){
 if(writing)throw Error('busy');writing=true;
 try{
  const updated={...store,reminders:activeRows(),...delta};
  await iosCall('set',{key:'family',value:JSON.stringify(updated)});store=updated;
 }finally{writing=false;}
}
function label(lang,kind){
 const L=(...a)=>localText(lang,...a);
 return [L('倒计时','ۋاقىت ساناق','Timer'),L('牛奶倒计时','سۈت ۋاقتى','Milk timer'),L('闹钟','قوڭغۇراق','Alarm'),L('每日吃药提醒','ھەر كۈنى دورا ئەسكەرتمىسى','Daily medicine reminder')][kind];
}
function span(lang,n){
 const units=localText(lang,['小时','分钟','秒'],['سائەت','مىنۇت','سېكۇنت'],['h','min','s']);
 const values=[Math.floor(n/3600),Math.floor(n%3600/60),n%60];
 return values.map((v,i)=>v||!n&&i===2?v+' '+units[i]:'').filter(Boolean).join(' ');
}
function describe(lang,r){
 const L=(...a)=>localText(lang,...a),name=label(lang,r.kind);
 if(r.kind<2)return name+L('，剩余 ','، قالغىنى ', ' · remaining ')+span(lang,Math.max(0,Math.ceil((r.due-Date.now())/1000)));
 const now=parts(Date.now(),r.zone),day=parts(r.due,r.zone);
 const date=r.daily?'':day.day===now.day?L('今天 ','بۈگۈن ','today '):L('明天 ','ئەتە ','tomorrow ');
 return name+' · '+choose(lang,zoneKey(r.zone))+' '+date+displayTime(r.hour,r.minute);
}
function nativeSchedule(r){
 const args={id:r.id,title:'EGO',body:label(r.lang,r.kind)};
 if(r.daily)Object.assign(args,{hour:r.hour,minute:r.minute,zone:localZone(r.zone),daily:true});
 else {
  const seconds=Math.ceil((r.due-Date.now())/1000);if(seconds<1)throw Error('alarmFailed');
  args.seconds=seconds;
 }
 return iosCall('schedule',args);
}
let scheduling=false;
async function commitReminder(next,old){
 if(scheduling||writing)throw Error('busy');
 const rows=activeRows();
 if(old&&!rows.includes(old))throw Error('alarmFailed');
 if(!old&&(rows.length>=48||rows.some(r=>next.kind<2?r.kind<2&&Math.abs(r.due-next.due)<1500:next.daily===r.daily&&next.due===r.due)))throw Error('alarmFailed');
 scheduling=true;
 try{
  if(next)await nativeSchedule(next);else await iosCall('unschedule',{id:old.id});
  try{await change({reminders:[...rows.filter(v=>v!==old),...(next?[next]:[])]});}
  catch(err){
   if(old)await nativeSchedule(old);else await iosCall('unschedule',{id:next.id});
   throw err;
  }
 }finally{scheduling=false;}
}
const repeat=q=>/^(?:قايتا ئېيت|قايتا ئوقۇ|يەنە بىر قېتىم ئېيت|قايتا ئاڭلاش|قايتا قوي|قايتا ئوقۇپ بەر|تەكرارلا|重复|再说一遍|再听一遍|重新播放|重复播放|重播|play again|repeat that)$/.test(clean(q));
window.familyRepeat=repeat;
window.familyPending=()=>!!pending&&Date.now()<=pending.until&&pending.session===S.id;
window.familyReset=()=>{pending=null;epoch++;};
document.addEventListener('visibilitychange',()=>{if(document.hidden){familyReset();dismissFamily();releaseHold();}});
window.addEventListener('pagehide',()=>familyReset());
window.iosLocal=async function(raw,voice){
 const lang=voice?'ug':S.cfg.lang,L=(...a)=>localText(lang,...a);
 const cancelled=L('已取消这次操作。','بۇ مەشغۇلات بىكار قىلىندى.','Cancelled this action.');
 const unclear=L('没听清，请再说一遍。','ئېنىق ئاڭلىيالمىدىم، قايتا ئېيتىڭ.','Please say that again.');
 const token=epoch;
 try{await load();}catch(_){return choose(lang,'storeError');}
 if(token!==epoch||document.hidden)return cancelled;
 const p=pending;pending=null;
 const q=clean(raw).replace(/ھەركۈنى/g,'ھەر كۈنى');
 const prompt=(step,data,text)=>{
  pending={step,data,text,voice,session:S.id,until:Date.now()+45000};return text;
 };
 const yes=/^(?:ھەئە|ھە ئە|ماقۇل|ما قۇل|ھەئە قىل|ھەئە شۇنداق|ھەئە ماقۇل|شۇنداق|ماقۇل بولىدۇ|ھە شۇنداق|是|是的|确认|好的|好|对|yes|confirm)$/.test(q);
 const no=/ياق|بولدى|قىلما|قويما|ئۇرما|كەتمە|ئىچمە|ئويغاتما|ئەسكەرتمە|قايناتما|توشمى|不要|不打|别|不是|否|不用|不对|停止|^不$|^no$|don't/.test(q);
 const remove=/بىكار قىل|ئۆچۈر|取消|删除|关掉|关闭|cancel|delete/.test(q);
 const end=/^(?:توختا|توختات|توختىتىڭ|خوش|رەھمەت بولدى|بولدى|停|停止|再见|stop|bye)$/.test(q);
 const quoted=/[“”「」"<>]|翻译|例子|举例|转述|网页说|新闻说|تەرجىمە|مىسال|translate|example/i.test(raw);
 const question=/怎么|如何|什么是|可不可以|为什么|要多久|够不够|[吗么]$|مۇ$|قانداق|نېمىشقا|بولامدۇ|كېرەكمۇ|قىلامدۇ|دېگەن نېمە/.test(q)||/[?？؟]/.test(raw);
 if(!q)return unclear;
 if(p&&(p.session!==S.id||Date.now()>p.until||voice!==p.voice||end||no||remove||quoted))return cancelled;
 if(repeat(q)){
  pending=p;return (p?p.text:window.iosLatest())||L('还没有可重复的回答。','تېخى جاۋاب يوق.','No previous reply.');
 }
 if(yes&&p&&!question){
  if(p.step==='call'){
   const c=store.contacts.find(x=>x.id===p.data.id&&x.names===p.data.names&&x.number===p.data.number);
   if(!c||!validNumber(c.number))return cancelled;
   if(store.practice)return L('练习确认通过，没有拨号。','سىناق تامام، تېلېفون قىلمىدىم.','Practice complete. No call was made.');
   try{
    await iosCall('dial',{number:c.number});
    return L('请在手机上确认呼叫。','تېلېفوندا جەزملەشتۈرۈڭ.','Confirm the call on your phone.');
   }catch(_){return L('没有拨号，请检查号码和手机设置。','تېلېفون قىلمىدىم. نومۇرنى تەكشۈرۈڭ.','No call made. Check the number and settings.');}
  }
  if(p.step==='schedule'&&p.data.zone===store.zone){
   try{await commitReminder(p.data);return L('已设好。','تەڭشەلدى. ','Scheduled. ')+describe(lang,p.data);}
   catch(_){return choose(lang,'alarmFailed');}
  }
  if(p.step==='remove'){
   try{await commitReminder(null,p.data);return L('已取消每日提醒。','كۈندىلىك ئەسكەرتىش بىكار قىلىندى.','Cancelled the daily reminder.');}
   catch(_){return choose(lang,'alarmFailed');}
  }
  return cancelled;
 }
 if(yes||/^(?:ياق|ماقۇل ئەمەس|不|否|no|取消|بىكار قىل)$/.test(q))return cancelled;
 if(end)return L('已停止。','توختىتىلدى.','Stopped.');
 if(/^(?:سائەت قانچە( بولدى)?|ھازىر سائەت قانچە|现在几点(了)?|几点了|what time is it)$/.test(q))return choose(lang,zoneKey(store.zone))+' '+stamp(Date.now(),store.zone);
 const phone=/تېلې\s*فون|تېلى\s*فون|تېل[ېى] تون|تېلې كون|تىلى تون|كېلى فون|قوڭغۇراق قىل|تېلفون|تېلېفۇن|电话|拨号|打给|呼叫|号码|\bcall\b|\bphone\b|نومۇر/.test(q);
 const personal=store.contacts.some(c=>identify(q,c));
 if(phone||personal||p&&p.step==='person'||/\d[\d +*#-]{6,}\d/.test(q)){
  if(no||remove||quoted||question||/[\d*#]/.test(q)||p&&p.step!=='person')return cancelled;
  if(!store.contacts.length)return L('请家属先添加联系人。','ئالدى بىلەن ئائىلىڭىزدىكىلەر نومۇرنى قوشۇپ بەرسۇن.','Add a family contact first.');
  if(!phone&&!p)return unclear;
  const matches=store.contacts.filter(c=>precise(q,c));
  if(matches.length!==1)return prompt('person',null,L('请说一个具体的称呼。','كىمگە تېلېفون قىلاي؟ ئىسمىنى ئېيتىڭ.','Who should I call? Say their name.'));
  const who=matches[0],name=nameOf(who);
  if(voice&&!isUy(name))return choose(lang,'memberHint');
  return prompt('call',who,L('要打给'+name+'吗？请说确认或取消。',name+' بىلەن سۆزلىشەمسىز؟ شۇنداق ياكى ياق دەڭ.','Call '+name+'? Say yes or no.'));
 }
 const med=/دورا|吃药|服药|medicine|medication/.test(q);
 const milk=/سۈت|牛奶|煮奶|قاينات|milk/.test(q);
 const alarm=/قوڭغۇراق|ئويغات|ئويغا$|闹钟|叫醒|叫我起床|alarm|wake me/.test(q);
 const timer=/倒计时|计时|مىنۇت|مېنۇت|سېكۇنت|分钟|秒|小时|ساناق|توشسا|سائەتتىن كېيىن|timer|\b(?:hour|minute|second)s?\b/.test(q);
 const remind=/ئەسكەرت|提醒|ئەس كەت|ئەستە تۇت|remind/.test(q);
 const daily=/ھەر *كۈنى|كۈندە|每天|每日|every day|daily/.test(q);
 const left=/قانچ[ەى].*قالدى|还剩|剩几|剩余|time left/.test(q);
 const add=/加时|延长|追加|再加|قوش$|ئۇزارت|extend|^add /.test(q);
 const list=/查询|有哪些|查看|几点响|哪[些个]|نېمىلەر|قايسى.*بار|قاچان|قانچىدە.*(بار|چالىدۇ)|^list /.test(q);
 if(!(p||med||milk||alarm||timer||remind||left||remove||add||list&&daily))return null;
 if(no)return cancelled;
 if(quoted||raw.length>512||/\d{4,}|都取消|全部|ھەممى|بارلىق|ھەر ھەپتە|ھەپتى|每周|星期|周[一二三四五六日天]|ھەر ئاي|后天|昨天|ئۆگۈن|تۈنۈگۈن|\d+月|\d+日|\d+号/.test(q)||/\d[.,٫]\d/.test(raw))return unclear;
 if(question&&!left&&!list)return unclear;
 const schedule=(str,isDaily)=>{
  if(!store.zone)return L('请家属先确认家里的时间基准。','ئائىلىڭىزدىكىلەر ئالدى بىلەن ۋاقىتنى بېكىتىپ بەرسۇن.','Ask family to choose the clock first.');
  const time=clock(str);
  if(time==='ampm')return prompt('ampm',{str,isDaily},L('是上午还是下午？','ئەتىگەنمۇ ياكى چۈشتىن كېيىنمۇ؟','AM or PM?'));
  if(!time)return prompt('clock',{tomorrow:/ئەتە|明天|tomorrow/.test(str),isDaily},L('几点？请说上午或下午。','سائەت قانچىدە؟ ئەتىگەن ياكى كەچلىكىنى قوشۇپ ئېيتىڭ.','What time, including AM or PM?'));
  const due=nextOccurrence(time.hour,time.minute,store.zone,/ئەتە|明天|tomorrow/.test(str));
  if(!Number.isFinite(due))return unclear;
  const item={id:uid(),lang,kind:isDaily?3:2,zone:store.zone,daily:isDaily,...time,due};
  return prompt('schedule',item,describe(lang,item)+L('，确认吗？','، شۇنداقمۇ؟','. Confirm?'));
 };
 if(p&&p.step==='ampm')return /^(?:上午|早上|下午|晚上|ئەتىگەن|سەھەر|كەچتە|چۈشتىن كېيىن|am|pm)$/.test(q)?schedule(q+' '+p.data.str,p.data.isDaily):cancelled;
 if(p&&p.step==='clock')return schedule((p.data.tomorrow?'ئەتە ':'')+q,p.data.isDaily);
 if(p&&!/^(?:pick|duration)$/.test(p.step))return cancelled;
 const action=async(item,op,delta)=>{
  try{
   if(op==='remove'){
    if(item.daily)return prompt('remove',item,describe(lang,item)+L('，永久取消吗？','، ھەر كۈنى ئەسكەرتىشنى بىكار قىلامسىز؟','. Cancel every day?'));
    await commitReminder(null,item);return L('已取消。','بىكار قىلىندى.','Cancelled.');
   }
   if(op==='extend'&&delta>0&&item.due-Date.now()+delta*1000<=604800000){
    await commitReminder({...item,due:item.due+delta*1000},item);return L('已追加 ','ئۇزارتتىم، ','Added ')+span(lang,delta);
   }
  }catch(_){return choose(lang,'alarmFailed');}
  return unclear;
 };
 if(p&&p.step==='pick'){
  const rank=numbers(q.replace(/第|个/g,'').replace('بىرىنچى','1').replace('ئىككىنچى','2').replace('ئۈچىنچى','3'));
  const item=/^\d{1,2}$/.test(rank)&&p.data.items[Number(rank)-1];
  return item?action(item,p.data.op,p.data.delta):cancelled;
 }
 if(!p&&(remove||add||left||list)){
  const delta=add?duration(q):0;
  if(add&&delta<=0||remove&&(/\d|[一二三四五六七八九十]|سائەت|مىنۇت/.test(q)||!(med||milk||alarm||timer||remind)))return unclear;
  const items=activeRows().filter(r=>med?r.kind===3:milk?r.kind===1:alarm?r.kind===2:timer||left||add?r.kind<2:true);
  if(!items.length)return L('没找到对应的提醒。','بۇنداق ئەسكەرتىش يوق.','No matching reminder.');
  const values=items.map((item,i)=>(items.length===1?'':(i+1)+'. ')+describe(lang,item)).join('\n');
  if(left||list)return values;
  const op=remove?'remove':'extend';
  if(items.length===1)return action(items[0],op,delta);
  return prompt('pick',{items,op,delta},values+'\n'+L('选第几个？','قايسىسى؟ نومۇرىنى ئېيتىڭ.','Which number?'));
 }
 if(med&&daily&&(remind||/دورا ئىچىش|设|定|闹钟|medicine|medication/.test(q)))return schedule(q,true);
 if(daily||med)return unclear;
 if(alarm&&/定|设置|设|叫醒|叫我|ئويغات|ئويغا$|تەڭشە|تەنشە|قوي|قۇر|set|wake me/.test(q)&&(!timer||/点|سائەت /.test(q)))return schedule(q,false);
 if(p||/计时|分钟后提醒|秒后提醒|煮奶|煮牛奶|قاينات|ساناق|توشسا|مىنۇتتىن كېيىن|سېكۇنتتىن كېيىن|مىنۇتقا|مىنۇتلۇق|سېكۇنتقا|timer/.test(q)||timer&&(remind||milk)||/^\d+ *(分钟|秒|مىنۇت|سېكۇنت)$/.test(numbers(q))){
  const seconds=duration(q),kind=p?p.data.kind:milk?1:0;
  if(seconds<0)return unclear;
  if(!seconds)return p||/\d/.test(numbers(q))?unclear:prompt('duration',{kind},L('要计时几分钟？','قانچە مىنۇت؟','How many minutes?'));
  try{
   const item={id:uid(),kind,lang,due:Date.now()+seconds*1000};
   await commitReminder(item);
   return label(lang,kind)+' '+span(lang,seconds)+L('，到点时间 ','، توشىدىغان ۋاقتى ', ', ends at ')+stamp(item.due,store.zone);
  }catch(_){return choose(lang,'alarmFailed');}
 }
 return unclear;
};


// The simple layout is an opt-in view over the same session as standard chat.
const simple=el('section','easyHome'),top=el('div','easyTop'),main=el('div','easyMain');
const gear=circle('settings','holdFamily',()=>toast('holdFamily'),'glass');
const heading=el('h1'),caption=el('div','easyCaption'),answer=el('article','easyAnswer glass');
const controls=el('div','easyControls'),talk=act(t('talk'),'easyTalk',()=>startVoice('talk'));
const stopBtn=major('stop','stop',stop,'easyStop glass');
const replay=major('replay','replay',()=>native('replayLast'),'easyReplay primary');
const orb=el('img');orb.src='drop.svg';orb.alt='';orb.draggable=false;
const mic=icon('mic');mic.classList.add('easyMic');talk.append(orb,mic);
top.append(el('b','logo','EGO'),gear);
heading.setAttribute('aria-live','polite');
main.append(heading,caption,answer);controls.append(replay,talk,stopBtn);
simple.append(top,main,controls);simple.hidden=true;root.append(simple);
let hold=null,holding=null;
function releaseHold(){
 clearTimeout(hold);hold=null;holding=null;gear.classList.remove('holding');
}
function startHold(){
 if(hold!==null)return;
 gear.classList.add('holding');
 hold=setTimeout(()=>{
  releaseHold();
  if(!document.hidden&&!simple.hidden&&overlay.hidden&&!S.sheets.length){
   if(S.cfg.haptic)native('haptic');
   familyAction({op:'familyPanel'});
  }
 },2000);
}
gear.onclick=()=>{if(overlay.hidden)toast('holdFamily');};
gear.onpointerdown=e=>{
 if(e.isPrimary===false||e.button!==0)return;
 holding=e.pointerId;
 if(gear.setPointerCapture)gear.setPointerCapture(holding);
 startHold();
};
gear.onpointermove=e=>{
 if(hold===null||holding!==e.pointerId)return;
 const r=gear.getBoundingClientRect();
 if(e.clientX<r.left||e.clientX>r.right||e.clientY<r.top||e.clientY>r.bottom)releaseHold();
};
gear.onpointerup=gear.onpointercancel=gear.onlostpointercapture=gear.onblur=releaseHold;
gear.oncontextmenu=e=>e.preventDefault();
gear.onkeydown=e=>{if(e.key==='Enter'||e.key===' '){e.preventDefault();if(!e.repeat)startHold();}};
gear.onkeyup=releaseHold;
function easyState(){
 const on=S.cfg.simpleHome===true;
 root.classList.toggle('easyView',on);simple.hidden=!on;
 if(!on){releaseHold();return;}
 const speaking=!!S.replaying;
 const text=S.pending?S.partial||'':S.localReply||(S.turns.length?S.turns[S.turns.length-1].a:'');
 if(text!==answer.textContent){
  answer.textContent=text||'';answer.dir='auto';answer.classList.toggle('uy',isUy(text||''));
  main.scrollTop=0;
 }
 answer.hidden=!text;
 heading.textContent=S.failure?t(S.failure):speaking?t('replaying'):S.busy?phaseText():t('tapMic');
 caption.textContent=S.phase==='listen'?t('listenHint'):!S.busy&&!text?t('easyHint'):'';
 caption.hidden=!caption.textContent;
 gear.setAttribute('aria-label',t('holdFamily'));talk.setAttribute('aria-label',t('talk'));
 talk.disabled=S.busy||S.sendPending;
 stopBtn.disabled=!S.busy&&!S.sendPending;
 replay.hidden=!text||!!S.pending||familyPending();
 replay.disabled=S.sendPending||!S.canReplayTurn||speaking;
 for(const [button,key] of [[stopBtn,'stop'],[replay,speaking?'replaying':'replay']]){
  button.querySelector('span').textContent=t(key);button.setAttribute('aria-label',t(key));
 }
 controls.classList.toggle('hasReply',!replay.hidden);
 controls.classList.toggle('hearing',S.phase==='listen');
}
window.familyEvent=e=>{
 if(e.type==='level'){if(!simple.hidden&&S.cfg.motion)talk.style.setProperty('--pulse',String(1+.06*Math.min(1,e.n||0)));return;}
 if(['session','settings','begin','partial','homeReply','state','resetDraft','toast'].includes(e.type))easyState();
};
const overlay=el('div','familyLayer'),sheet=el('section','familySheet'),bar=el('div','sheetBar'),body=el('div','sheetScroll');
sheet.setAttribute('role','dialog');sheet.setAttribute('aria-modal','true');sheet.tabIndex=-1;
sheet.append(bar,body);overlay.hidden=true;overlay.append(sheet);document.body.append(overlay);
let returnFocus=null,backAction=null,showing=0;
function dismissFamily(){
 ++showing;
 if(overlay.hidden)return;
 overlay.hidden=true;empty(body);empty(bar);backAction=null;
 panel.inert=false;mask();easyState();
 if(returnFocus&&returnFocus.isConnected)returnFocus.focus({preventScroll:true});
 returnFocus=null;
}
overlay.addEventListener('click',e=>{if(e.target===overlay)dismissFamily();});
window.addEventListener('keydown',e=>{
 if(overlay.hidden)return;
 if(e.key==='Escape'){e.preventDefault();e.stopImmediatePropagation();(backAction||dismissFamily)();return;}
 if(e.key==='Tab'){
  e.stopImmediatePropagation();
  const list=Array.from(sheet.querySelectorAll('button:not(:disabled),input'));
  if(!list.length)return;
  const first=list[0],last=list[list.length-1];
  if(e.shiftKey&&document.activeElement===first||!e.shiftKey&&document.activeElement===last){
   e.preventDefault();(e.shiftKey?last:first).focus();
  }
 }
},true);
function page(key,back){
 if(overlay.hidden)returnFocus=document.activeElement;
 document.activeElement?.blur();
 backAction=back||null;
 overlay.hidden=false;root.inert=panel.inert=side.inert=true;root.setAttribute('aria-hidden','true');
 sheet.setAttribute('aria-label',t(key));
 empty(bar).append(back?circle('back','back',back):pad(),el('b','',t(key)),circle('close','close',dismissFamily));
 empty(body);body.scrollTop=0;
 sheet.focus({preventScroll:true});
}
function guarded(fn,err='storeError'){
 return async e=>{
  const btn=e.currentTarget;btn.disabled=true;
  try{await fn();}catch(_){toast(err);}
  finally{btn.disabled=false;}
 };
}
function confirmPage(title,detail,back,commit,err){
 page(title,back);body.append(el('div','note',detail),major('ok',null,guarded(commit,err)),gap(),major('cancel',null,back,'secondary'));
}
function modes(back){
 page('homeMode',back);
 for(const easy of [false,true]){
  const key=easy?'simpleMode':'standardMode';
  const pick=guarded(async()=>{
   familyReset();closeAll();dismissFamily();
   await iosPref('simpleHome',easy);easyState();
  });
  body.append(group(row(key,easy?'mic':'chat',pick,{selected:!!S.cfg.simpleHome===easy,noArrow:true,note:easy?'simpleHint':'standardHint',tag:key})));
 }
}
function clocks(){
 page('timeBasis',overview);
 body.append(note('chooseClock'));
 for(const zone of zones){
  const key=zoneKey(zone),time=stamp(Date.now(),zone);
  const hint=time+' · '+localZone(zone);
  body.append(group(row(key,'history',()=>confirmPage('timeBasis',t(key)+'\n'+hint,clocks,async()=>{
   await change({zone});overview();
  }),{selected:store.zone===zone,note:hint,rawNote:true,tag:key})));
 }
}
function members(){
 page('members',overview);
 body.append(note('memberHint'),group(row('addMember','plus',()=>editContact(),{tag:'addMember'})));
 if(store.contacts.length)body.append(group(...store.contacts.map(p=>
  row(p.names,'profile',()=>editContact(p),{raw:true,value:'•••• '+p.number.slice(-4)}))));
 body.append(group(row('practice','train',guarded(async()=>{await change({practice:!store.practice});members();}),{on:store.practice,tag:'practice'})));
 body.append(el('div','note',ui('关闭练习模式后，EGO 会先复述称呼。确认后还需在 iPhone 上确认呼叫。','سىناق ھالىتىنى تاقىغاندىن كېيىن ئىسىمنى ئاڭلاپ جەزملەڭ، ئاندىن iPhone دا يەنە جەزملەڭ.','After practice is off, confirm the name in EGO and approve the call on your iPhone.')));
}
function editContact(entry){
 page(entry?'members':'addMember',members);
 function field(key,type,value,placeholder,max){
  const input=el('input','single');input.type=type;input.maxLength=max;input.placeholder=placeholder;input.value=value;input.dir=type==='tel'?'ltr':'auto';
  input.autocomplete='off';input.spellcheck=false;input.setAttribute('aria-label',t(key));input.id='family-'+key;
  const label=el('label','section',t(key));label.htmlFor=input.id;body.append(label,input,gap());return input;
 }
 const names=field('aliases','text',entry?.names||'','ئوغلىم، 儿子',140),phone=field('mobile','tel',entry?.number||'','+86',24);
 const save=major('save',null,guarded(async()=>{
  const number=phone.value.replace(/[\s-]/g,''),parts=names.value.split(/[,،，/\n]/).map(s=>s.trim()).filter(Boolean);
  if(!validNumber(number)||!parts.length||!parts.every(validName)||store.contacts.some(p=>p!==entry&&clean(nameOf(p))===clean(parts[0]))){
   toast('badMember');return;
  }
  const updated={names:parts.join(', '),number,id:entry?.id||uid()};
  await change({contacts:entry?store.contacts.map(c=>c===entry?updated:c):store.contacts.concat(updated)});
  members();
 }));
 body.append(note('memberHint'),save);
 if(entry)body.append(gap(),major('removeMember','trash',()=>confirmPage('removeMember',nameOf(entry),members,async()=>{
  await change({contacts:store.contacts.filter(c=>c!==entry)});members();
 }),'secondary destructive'));
}
function reminders(){
 page('reminders',overview);
 body.append(el('div','note',ui('使用 iPhone 本地通知。静音、专注模式和通知设置会影响提醒，请保留系统闹钟。','iPhone نىڭ يەرلىك ئۇقتۇرۇشى ئىشلىتىلىدۇ. ئاۋازسىز ياكى فوكۇس ھالىتىگە دىققەت قىلىڭ. ئەسلىدىكى قوڭغۇراقنى ساقلاڭ.','Uses local iPhone notifications. Silent mode, Focus and notification settings can affect alerts. Keep your system alarms.')));
 body.append(group(row('notifications','sound',guarded(()=>iosCall('settings',{}),'unsupported'),{external:true}),
 row('testTimer','play',()=>confirmPage('testTimer',t('testTimer'),reminders,async()=>{
  await commitReminder({id:uid(),kind:0,lang:S.cfg.lang,due:Date.now()+120000});reminders();toast('settingSaved');
 },'alarmFailed'),{tag:'testTimer'})));
 const current=activeRows();
 if(!current.length){body.append(note('noTasks'));return;}
 body.append(group(...current.map(r=>{
  const label=describe(S.cfg.lang,r);
  return row(label,'trash',()=>confirmPage('reminders',label+'\n'+t(r.daily?'cancelSeries':'cancelTask'),reminders,async()=>{
   await commitReminder(null,r);reminders();
  },'alarmFailed'),{raw:true});
 })));
}
function overview(){
 page('familyTitle');
 body.append(group(row('homeMode','appearance',()=>modes(overview),{tag:'homeMode',value:t(S.cfg.simpleHome?'simpleMode':'standardMode')})));
 body.append(note('familyGuide'),section('dailyGroup'));
 body.append(group(row('timeBasis','history',clocks,{tag:'timeBasis',value:t(store.zone?zoneKey(store.zone):'notSet')}),
  row('members','profile',members,{tag:'members'}),row('reminders','radio',reminders,{tag:'reminders'})));
 body.append(section('moreGroup'),group(
  row('voiceCheck','sound',()=>{dismissFamily();closeAll();native('preview');},{noArrow:true}),
  row('follow','voice',guarded(async()=>{await iosPref('follow',!S.cfg.follow);overview();}),{tag:'follow',on:!!S.cfg.follow,note:'followInfo'}),
  row('lang','lang',()=>{dismissFamily();show('lang');}),
  row('appearance','appearance',()=>{dismissFamily();show('appearance');}),
  row('settings','settings',()=>{dismissFamily();if(activeSheet()!=='settings')show('settings');})));
}
window.familyAction=async function(cmd){
 familyReset();releaseHold();
 const generation=++showing;
 if(cmd.op==='chooseLayout'){modes();return;}
 try{await load();if(generation===showing&&!document.hidden)overview();}
 catch(_){toast('storeError');}
};
})();
