'use strict';
// Offline fixture only. All microphone, network, notification and dialer operations are simulated.
const {chromium}=require('playwright');
const path=require('node:path'),fs=require('node:fs'),assert=require('node:assert/strict');
const dir=path.resolve(__dirname,'../web');
(async()=>{
 const browser=await chromium.launch({channel:'chrome',headless:true,args:['--disable-background-networking']});
 const page=await browser.newPage({viewport:{width:393,height:790},isMobile:true,hasTouch:true});
 const errors=[];
 try{
  page.on('pageerror',e=>errors.push(String(e)));
  await page.route('**/*',route=>{
   const u=new URL(route.request().url());
   if(u.hostname!=='ego.invalid'||!/^\/[\w-]+\.(?:html|css|svg|ttf|js)$/.test(u.pathname)){
    errors.push('Unexpected request');return route.abort();
   }
   if(u.pathname==='/index.html'){
    const scripts=['lang','icons','notices','app','sheets','ios-family','events'].map(name=>'<script src="'+name+'.js"></script>').join('');
    const markup=fs.readFileSync(path.join(dir,'index.html'),'utf8').replace(/<script[^>]*><\/script>/g,'')
      .replace('</head>','<link rel="stylesheet" href="ios-family.css"></head>').replace('</body>',scripts+'</body>');
    return route.fulfill({contentType:'text/html',body:markup});
   }
   return route.fulfill({path:path.join(dir,u.pathname)});
  });
  await page.addInitScript(()=>{
   window.actions=[];window.commands=[];
   window.EgoHost={post:s=>commands.push(JSON.parse(s))};
   window.iosCall=async(op,data)=>{
    actions.push({op,data});
    if(op==='get')return {value:JSON.stringify({
     zone:'Asia/Shanghai',contacts:[
      {names:'ئوغلىم,儿子,son',number:'13000000001',id:'a'},
      {names:'دادام,爸爸,father',number:'13000000002',id:'b'}
     ],reminders:[],practice:true})};
    if(window.rejectAlarm&&op==='schedule')throw Error('alarmFailed');
    return {};
   };
   window.iosLatest=()=> 'قايتا ئاڭلاش';
  });
  await page.goto('https://ego.invalid/index.html');
  const proof=await page.evaluate(async()=>{
   let checks=0;
   const verify=(x,reason)=>{if(!x)throw Error(reason);checks++;};
   const receive=e=>{egoReceive(e);familyEvent(e);};
   const prefs={...S.cfg,lang:'zh',font:17,motion:false,confirm:true};
   window.iosPref=(key,value)=>{prefs[key]=value;receive({type:'settings',prefs:{...prefs}});};
   window.preferences=prefs;window.receive=receive;
   receive({type:'settings',prefs});receive({type:'session',id:'a',turns:[],total:0});
   const c=(q,v=false)=>iosLocal(q,v);
   const did=op=>actions.filter(a=>a.op===op);
   verify(!root.classList.contains('easyView'),'standard default');
   verify(await c('今天的新闻')===null,'cloud query');
   verify(await c('ئەتە كورلىدا ھاۋا قانداق بولىدۇ؟',true)===null,'weather');
   verify(await c('قايتا ئېيت',true)===iosLatest(),'repeat');
   verify((await c('几点了')).includes('北京时间'),'clock');
   verify((await c('计时两分钟')).includes('2 分钟'),'typed timer');
   verify((await c('还剩多久')).includes('2 分钟'),'query');
   await c('再加五分钟');verify(did('schedule').at(-1).data.seconds===420,'extension');
   verify(did('schedule')[0].data.id===did('schedule')[1].data.id,'replace first timer');
   await c('取消计时');verify(did('unschedule').length===1,'cancel');
   verify((await c('سۈتنى ئون مىنۇت قاينات',true)).includes('10 مىنۇت'),'milk');
   verify((await c('قانچە ۋاقىت قالدى',true)).includes('10 مىنۇت'),'remaining');
   await c('يەنە بەش مىنۇت قوش',true);verify(did('schedule').at(-1).data.seconds===900,'extension spoken');
   await c('牛奶倒计时取消');verify(did('unschedule').length===2,'cancel milk');
   await c('ئىككى مىنۇتتىن كېيىن ئەسكەرت',true);verify(did('schedule').at(-1).data.seconds===120,'voice timer');
   await c('取消倒计时');
   await c('明早八点叫醒我');verify(familyPending(),'alarm prompt');await c('不要');verify(!familyPending(),'negative');
   await c('ئەتە ئەتىگەن سائەت سەككىزدە ئويغات',true);verify(familyPending(),'alarm prompt ug');await c('شۇنداق',true);
   verify(did('schedule').at(-1).data.seconds>0,'alarm');
   await c('ھەر كۈنى ئەتىگەن سائەت سەككىزدە دورا ئىچىشنى ئەسكەرت',true);verify(familyPending(),'daily prompt');await c('شۇنداق',true);
   const daily=did('schedule').at(-1).data;
   verify(daily.hour===8&&daily.minute===0&&daily.daily&&daily.zone==='Asia/Shanghai','daily local clock');
   await c('取消每天吃药提醒');verify(familyPending(),'remove protected');await c('确认');
   verify(did('unschedule').at(-1).data.id===daily.id,'daily removed');
   const before=did('schedule').length;
   for(const q of ['计时1.5分钟','翻译“计时两分钟”','明天给我设每周三上午八点的闹钟','不要给我设置两小时倒计时','计时-2分钟','计时500小时']){
    await c(q);verify(!familyPending()&&did('schedule').length===before,q);
   }
   window.rejectAlarm=true;
   verify((await c('计时两分钟')).includes('未能安排'),'notification rejected');window.rejectAlarm=false;
   await c('给儿子打电话');verify(familyPending(),'ask call');verify((await c('确认')).includes('练习'),'practice');
   await c('ئوغلىمغا تېلېفون قىل',true);verify(familyPending(),'call UG');await c('ياق',true);
   await c('打给儿子');familyReset();await c('确认');verify(!familyPending(),'stale prompt');
   await c('打给儿子');await c('شۇنداق',true);verify(!familyPending(),'mixed channels blocked');
   await c('翻译“给儿子打电话”');verify(!familyPending(),'quoted');
   await c('给13000000000打电话');verify(!familyPending()&&!did('dial').length,'numbers rejected');
   await familyAction({op:'familyPanel'});
   const view=document.querySelector('.familyLayer'),click=key=>view.querySelector('[data-row="'+key+'"]').click();
   click('members');click('practice');await new Promise(r=>setTimeout(r,10));
   view.querySelector('button[aria-label="'+t('close')+'"]').click();
   await c('ئوغلىمغا تېلېفون قىل',true);await c('شۇنداق',true);
   verify(did('dial').length===1&&did('dial')[0].data.number==='13000000001','single simulated dial after explicit practice opt-out');
   await familyAction({op:'chooseLayout'});click('simpleMode');
   verify(root.classList.contains('easyView')&&$('bar').offsetWidth===0,'simple');
   document.querySelector('.easyTalk').click();
   verify(commands.at(-1).op==='mic','tap voice');
   receive({type:'session',id:'a',turns:[{index:0,a:'离线回复',q:'问题'}],total:1});
   const replay=document.querySelector('.easyReplay');replay.click();
   verify(commands.at(-1).op==='replayLast','simple replay');
   document.querySelector('.easyTop button').click();verify(view.hidden,'short press blocked');
   receive({type:'state',busy:true,phase:'listen',mode:'talk',canReplayTurn:true});
   verify(!replay.disabled,'continuous replay');
   receive({type:'state',busy:false,phase:'idle'});
   return checks;
  });
  await page.locator('.easyTop button').focus();await page.keyboard.down('Space');
  await page.locator('.familyLayer').waitFor({state:'visible',timeout:3600});await page.keyboard.up('Space');
  await page.locator('.familyLayer [data-row="homeMode"]').click();
  await page.locator('.familyLayer [data-row="standardMode"]').click();
  assert.ok(await page.locator('#bar').isVisible());
  let layouts=0;
  for(const lang of ['zh','ug','en'])for(const [width,height] of [[320,490],[390,780],[650,300]]){
   await page.setViewportSize({width,height});
   const bad=await page.evaluate(({lang,width,height})=>{
    receive({type:'settings',prefs:{...preferences,lang,theme:height<500?'dark':'light',simpleHome:true,font:27}});
    receive({type:'session',id:'a',turns:[{index:0,q:'A',a:'ئۆزى يوق، ئاۋازى بار. '.repeat(42)}],total:1});
    const bounds=Array.from(document.querySelectorAll('.easyHome button')).map(el=>el.getBoundingClientRect());
    return bounds.filter(r=>!r.width||r.top<0||r.left<0||r.right>innerWidth+1||r.bottom>innerHeight+1).map(r=>[r.x,r.y,r.width,r.height]);
   },{lang,width,height});
   assert.deepEqual(bad,[],lang+' '+width+': '+JSON.stringify(bad));layouts++;
  }
  assert.deepEqual(errors,[]);
  console.log('iOS family UI and local commands passed '+proof+' functional checks, long press, switch-back and '+layouts+' large-print layouts. All device services simulated.');
 }finally{await browser.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});
