'use strict';
// Offline protocol checks. This process has no HTTP transport or real credentials.
const assert=require('node:assert/strict'),fs=require('node:fs'),vm=require('node:vm'),path=require('node:path');
const read=name=>fs.readFileSync(path.join(__dirname,'../web',name),'utf8');
const next=()=>new Promise(resolve=>setImmediate(resolve));
const store=new Map(),balance={is_available:true,balance_infos:[{currency:'CNY',total_balance:'12.34'}]};
function reply(text='Hello',msg={},usage={}){
 return {usage:{prompt_tokens:120,completion_tokens:48,prompt_cache_hit_tokens:17,...usage},
  choices:[{finish_reason:'stop',message:{role:'assistant',content:text,...msg}}]};
}
function weather(){
 const times=[0,1,2].map(i=>new Date(Date.now()+28800000+i*86400000).toISOString());
 return {current:{time:times[0].slice(0,16),weather_code:2,temperature_2m:-4},
  daily:{time:times.map(s=>s.slice(0,10)),weather_code:[2,45,85],temperature_2m_min:[-10,-8,-9],temperature_2m_max:[-1,3,5]}};
}
let linked=false,checks=0;
function ok(v){assert.ok(v);checks++;}
function eq(a,b){assert.equal(a,b);checks++;}
async function app(){
 const events=[],calls=[],audio=[],external=[],replies=[];
 let waiting=false;
 const w={events,calls,audio,external,replies,navigator:{language:'zh-CN'},crypto,URL,TextEncoder,
  iosCall:async(op,data)=>{
   calls.push({op,data});
   switch(op){
    case 'linked':return {linked};
    case 'get':return {value:store.get(data.key)||''};
    case 'set':store.set(data.key,data.value);return {};
    case 'chat':{
     assert.equal(data.stream,false);
     assert.ok(replies.length,'unexpected cloud submission');
     const item=replies.shift();if(item instanceof Error)throw item;
     return item;
    }
    case 'probe':return {ok:true};
    case 'editKey':linked=true;return balance;
    case 'balance':return balance;
    case 'removeKey':linked=false;return {};
    case 'cancel':return {};
    case 'weather':return weather();
    default:throw new Error(op);
   }
  },
  egoReceive:e=>events.push(e),iosStopAudio:()=>audio.push('stop'),
  iosRead:(answer,index)=>audio.push({answer,index}),iosAction:cmd=>external.push(cmd),
  iosLocal:async q=>{
   if(q==='打给儿子'){waiting=true;return '确定要拨号吗？';}
   if(q==='计时'){return '定时成功';}
   if(q==='再听一遍')return w.iosLatest();
   return null;
  },
  familyReset:()=>{waiting=false;},familyRepeat:q=>q==='再听一遍',familyPending:()=>waiting
 };
 w.window=w;
 const sandbox=vm.createContext(w);
 vm.runInContext(read('lang.js'),sandbox);
 vm.runInContext(read('ios-engine.js'),sandbox);
 w.post=(op,value='',args={})=>w.EgoHost.post(JSON.stringify({op,value,...args}));
 w.last=type=>events.findLast(e=>e.type===type);
 w.chats=()=>calls.filter(c=>c.op==='chat').map(c=>c.data);
 w.turns=()=>w.iosCurrent().turns;
 await w.post('init');await w.iosReady;
 return w;
}
(async()=>{
 const w=await app(),{post,last,iosSubmit:send,iosPref:pref,iosCurrent:current}=w;
 eq(current().prefs.simpleHome,false);eq(last('session').total,0);eq(current().linked,false);
 eq(current().prefs.follow,true);
 await pref('simpleHome',true);await pref('lang','ug');await pref('font',100);eq(current().prefs.font,27);
 await pref('simpleHome','false');eq(current().prefs.simpleHome,true);
 await pref('model','pro');eq(current().prefs.web,false);
 await pref('web',true);eq(current().prefs.model,'flash');
 eq((await send('计时')).index,-1);eq(w.turns().length,0);
 await send('再听一遍');eq(w.audio.at(-1).answer,'定时成功');
 await send('打给儿子');eq(last('state').canReplayTurn,false);
 await post('stop');eq(last('state').canReplayTurn,true);
 await send('试一下');eq(last('state').failure,'needKey');eq(last('restore').text,'试一下');eq(w.chats().length,0);
 await post('diagnose');eq(last('diagnostic').api,'connectionNoKey');eq(last('diagnostic').meteo,'connectionOK');
 await post('weatherPreview');ok(w.audio.at(-1).answer.includes('كورلىدا'));
 await post('editKey');eq(current().linked,true);eq(last('settings').account.rows[0].total_balance,'12.34');
 await send('تېلېفون قىل',true);eq(last('state').failure,'emptyMic');
 await send('ئېگو',true);eq(w.chats().length,0);
 const forecast=await send('كورلىدا ھاۋا قانداق',true);
 ok(forecast.answer.includes('نۆلدىن تۆۋەن'));eq(forecast.index,0);
 const tomorrow=await send('ئەتەچۇ',true,-1,true);
 ok(tomorrow.answer.startsWith('ئەتە'));eq(w.chats().length,0);
 await post('new');const first=current().id;
 const url='https://example.org/news';
 const refs={server_tool_calls:[{calls:[{status:'completed',sources:[
  {url:'javascript:bad'},{url:'https://user:secret@a.test/'},{url:'http://127.0.0.1/'},
  {url,title:'\u202e Source',published_at:'2026-10-20T00:00:00Z'}]}]}],annotations:[{url_citation:{url}}]};
 w.replies.push(reply('ئىشىنىمەن',refs));
 await pref('ugReply',true);
 await send('查 https://example.org/news');eq(w.audio.at(-1).index,0);
 eq(w.chats().at(-1).tools.length,2);eq(w.chats().at(-1).messages.length,2);
 eq(w.turns()[0].refs.length,1);eq(w.turns()[0].refs[0].title,'Source');
 ok(w.turns()[0].cited);eq(last('usage').data.today.calls,1);
 eq(last('usage').data.today.cached,17);eq(last('session').used,168);
 await post('openRef','',{index:0,ref:0});eq(w.external.at(-1).url,url);
 await post('read','',{index:0,id:first});eq(w.external.at(-1).op,'read');
 eq(w.chats().length,1);
 await pref('ugReply',false);
 w.replies.push(reply('Again'));await send('再讲一次');
 const body=w.chats().at(-1);eq(body.messages.length,4);eq(body.messages[2].server_tool_calls.length,1);
 w.replies.push(new Error('rate'));eq(await send('重写',false,0),null);
 eq(last('state').failure,'rate');eq(w.turns().length,2);eq(last('restore').replace,0);
 w.replies.push(new Error('toolHistory'),reply('after fallback'));
 await send('换个例子');eq(w.chats().at(-1).messages[2].server_tool_calls,undefined);
 eq(last('usage').data.today.calls,3);
 await post('history','rename',{id:first,name:'我的记录'});await post('history','pin',{id:first});
 await next();
 const nextRun=await app();
 eq(nextRun.turns().length,0);ok(nextRun.iosCurrent().id!==first);
 eq(nextRun.iosCurrent().prefs.simpleHome,true);eq(nextRun.iosCurrent().prefs.lang,'ug');
 eq(nextRun.last('list').rows[0].title,'我的记录');eq(nextRun.last('list').rows[0].pin,true);
 await post('new');await post('select',first);eq(w.turns().length,3);
 await pref('private',true);eq(w.turns().length,0);
 w.replies.push(reply('secret'));await send('临时聊天');await next();
 ok(!store.has('chat'+current().id));
 await pref('private',false);
 w.iosAttach({name:'photo.jpg',image:'YWJj'});w.replies.push(reply('Photo'));
 await send('打给儿子');eq(w.chats().at(-1).messages[1].content[1].image_url.url,'data:image/jpeg;base64,YWJj');
 eq(last('file').name,'');ok(!last('session').turns[0].raw);
 w.iosAttach({name:'read.txt',text:'sample'});w.replies.push(reply('Document'));await send('Read');
 ok(w.chats().at(-1).messages.at(-1).content.includes('<reference_document>'));
 eq(last('session').turns[1].q,'Read');
 await post('new');
 let release;w.replies.push(new Promise(r=>{release=r;}));
 const old=send('不要重复发送');await next();
 const count=w.chats().length;
 eq(await send('不要重复发送'),null);eq(w.chats().length,count);
 await post('new');release(reply('stale'));eq(await old,null);eq(w.turns().length,0);
 ok(w.calls.some(c=>c.op==='cancel'));
 await pref('model','pro');
 for(let i=0;i<31;i++){
  w.replies.push(reply('第'+i+'次回答',{}, {prompt_tokens:150+i*100}));await send('第'+i+'次提问');
 }
 eq(w.chats().at(-1).model,'deepseek-v4-pro');eq(w.chats().at(-1).messages.length,62);
 eq(last('session').turns.length,28);eq(last('session').older,3);
 await post('more','',{end:3});eq(last('older').items.length,3);eq(last('older').items[0].index,0);
 w.replies.push(new Error('contextFull'),reply('trimmed'));await send('上下文限制');
 ok(last('session').turns.at(-1).trim>0);
 w.replies.push(reply('done',{}, {prompt_tokens:1048000,completion_tokens:500}));await send('满上下文');
 w.replies.push(reply('after'));await send('后续问题');eq(w.chats().at(-1).messages.length,2);
 await post('history','clear');eq(last('list').rows.length,0);eq(w.turns().length,0);eq(current().prefs.simpleHome,true);
 await post('removeKey');eq(current().linked,false);eq(w.replies.length,0);
 console.log('Offline iOS conversation engine checks passed:',checks);
})().catch(e=>{console.error(e);process.exitCode=1;});
