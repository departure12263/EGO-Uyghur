'use strict';
// Static in-memory asset host, no microphone, real credentials or network.
const assert = require('node:assert/strict'), path=require('node:path'), fs=require('node:fs');
const {chromium}=require('playwright');
(async()=>{
 const browser=await chromium.launch({channel:'chrome',headless:true,args:['--disable-background-networking']});
 const base=path.resolve(__dirname,'../app/assets/web'),errors=[],unexpected=[];
 let panels=0;
 try{
  for(const lang of ['zh','ug','en'])for(const theme of ['dark','light']){
   const page=await browser.newPage({viewport:{width:theme==='dark'?320:393,height:theme==='dark'?560:790}});
   page.on('pageerror',e=>errors.push(String(e)));
   await page.route('**/*',route=>{
    const url=new URL(route.request().url());
    if(url.hostname!=='ego.invalid'||!/^\/[\w-]+\.(html|js|svg|css|ttf)$/.test(url.pathname)){
      unexpected.push(url.toString());return route.abort();
    }
    return route.fulfill({path:path.join(base,url.pathname)});
   });
   await page.addInitScript(()=>{window.calls=[];window.EgoHost={post:s=>window.calls.push(JSON.parse(s))};});
   await page.goto('https://ego.invalid/index.html');
   await page.waitForFunction(()=>typeof window.egoReceive==='function');
   const result=await page.evaluate(({lang,theme})=>{
    egoReceive({type:'settings',prefs:{...S.cfg,lang,theme,confirm:true,follow:true,font:27},linked:false});
    egoReceive({type:'nativeTheme',dark:theme==='dark'});
    egoReceive({type:'session',id:'one',turns:[],total:0});
    const dir=document.documentElement.dir;
    const panes=[];
    for(const id of ['settings','account','sound','wake','appearance','usage','diagnose','privacy','context','lang','model','about']){
      show(id);
      if(!panel.hidden&&panel.innerText.trim().length>1&&panel.clientWidth<=innerWidth)panes.push(id);
      closeAll();
    }
    show('settings');
    input.value='unsent draft';
    const choose=panel.querySelector('[data-row="homeMode"]');
    const modeDefault=choose.innerText.includes(t('standardMode'));
    choose.click();panel.querySelector('[data-row="familyTitle"]').click();
    egoReceive({type:'settings',prefs:{...S.cfg,simpleHome:true},linked:false});
    const carried=calls.some(c=>c.op==='chooseLayout'&&c.unsent==='unsent draft'&&c.id==='one');
    const selected=panel.querySelector('[data-row="homeMode"]').innerText.includes(t('simpleMode'));
    closeAll();$('hero').click();
    input.value='计时两分钟';$('send').click();$('send').click();
    egoReceive({type:'clearInput'});egoReceive({type:'state',busy:false,phase:'idle'});
    egoReceive({type:'homeReply',text:'<b>Test</b>',id:'one',replayable:true});
    const local=thread.querySelector('.localReply .reply');
    const plain=local.textContent==='<b>Test</b>'&&!local.querySelector('b');
    thread.querySelector('.replay').click();
    egoReceive({type:'state',phase:'listen',busy:true,mode:'talk',canReplayTurn:false});
    const protectedAction=thread.querySelector('.replay').disabled;
    egoReceive({type:'state',phase:'idle',busy:false});
    egoReceive({type:'begin',text:'question'});
    egoReceive({type:'partial',text:'partial'});
    const streamSafe=!thread.querySelector('.replay');
    egoReceive({type:'session',id:'one',turns:[{q:'hi',a:'<img src=x onerror=alert(1)>',index:0}],total:1,used:426});
    const play=thread.querySelector('.replay');
    const fits=play.clientWidth>=90&&play.getBoundingClientRect().right<=innerWidth+1&&play.getBoundingClientRect().left>=-1&&play.scrollWidth<=play.clientWidth+1&&play.textContent===t('replay');
    play.click();
    egoReceive({type:'state',phase:'speak',mode:'play',busy:true,replayIndex:0,replaying:true,canReplayTurn:false});
    const locked=play.disabled&&play.textContent===t('replaying')&&!$('endVoice').hidden;
    play.click();
    egoReceive({type:'state',phase:'listen',mode:'talk',busy:true,canReplayTurn:true});
    play.click();
    egoReceive({type:'state',phase:'idle',busy:false});
    thread.querySelector('.responseActions button:last-child').click();
    const retryChecked=activeSheet()==='confirm'&&panel.innerText.includes(t('retryInfo'));
    goBack();
    egoReceive({type:'older',id:'one',items:[{q:'x',a:'older',index:5}]});
    thread.querySelector('[data-index="5"] .replay').click();
    const readIndex=calls.filter(c=>c.op==='read'&&c.id==='one').map(c=>c.index);
    input.value='draft';
    egoReceive({type:'session',id:'two',turns:[],total:0,used:0});
    return {panes,dir,plain,carried,modeDefault,selected,protectedAction,streamSafe,fits,locked,retryChecked,readIndex,cleared:!thread.querySelector(".replay"),fresh:!S.total&&!S.used&&!input.value&&!S.pending&&!S.partial,ops:calls.map(c=>c.op)};
   },{lang,theme});
   assert.equal(result.dir,lang==='ug'?'rtl':'ltr');assert.equal(result.panes.length,12);
   panels+=result.panes.length;
   for(const flag of ['plain','fresh','carried','modeDefault','selected','protectedAction','streamSafe','fits','locked','retryChecked','cleared']){
    assert.ok(result[flag],lang+' '+theme+' '+flag+' '+JSON.stringify(result));
   }
   assert.deepEqual(result.readIndex,[0,0,5]);
   for(const op of ['chooseLayout','familyPanel','replayLast'])assert.equal(result.ops.filter(v=>v===op).length,1);
   assert.equal(result.ops.filter(op=>op==='send').length,1);
   assert.equal(result.ops.filter(op=>op==='mic').length,1);
   assert.equal(result.ops.filter(op=>!['init','mic','send','haptic','stop','read','replayLast','familyPanel','chooseLayout'].includes(op)).length,0);
   if(process.env.EGO_PREVIEW&&lang!=='en'){
    const folder=path.resolve(process.env.EGO_PREVIEW);
    fs.mkdirSync(folder,{recursive:true});
    await page.setViewportSize({width:393,height:808});
    const snap=async name=>{
     await page.evaluate(async()=>{await document.fonts.ready;});
     await page.screenshot({path:path.join(folder,lang+'-'+theme+'-'+name+'.png'),animations:'disabled'});
    };
    await page.evaluate(()=>{
     closeAll();$('toast').hidden=true;
     egoReceive({type:'settings',prefs:{...S.cfg,simpleHome:false,font:17,motion:false},linked:false});
     egoReceive({type:'session',id:'sample',turns:[],total:0});
    });
    await snap('home');
    await page.evaluate(()=>{drawer();show('settings');});await snap('settings');
    await page.evaluate(lang=>{
     closeAll();
     const q=lang==='ug'?'ماڭا بىر تېپىشماق ئېيتىپ بەرگىن.':'给我讲个谜语吧。';
     const a=lang==='ug'?'ئۆزى يوق، ئاۋازى بار. سەن نېمە دېسەڭ، ئۇمۇ شۇنى دەيدۇ. بۇ نېمە؟':'住在山谷里，看不见身影。\n你说一句，它就跟着说一句。\n\n猜猜它是什么？';
     egoReceive({type:'session',id:'sample',turns:[{q,a,index:0,model:'flash'}],total:1});
    },lang);
    await snap('replay');
   }
   await page.close();
  }
  assert.deepEqual(errors,[]);assert.deepEqual(unexpected,[]);
  console.log('Web checks passed, Chrome headless, '+panels+' panels, 3 languages, 2 themes, large type, layout choices, local / saved replay, guarded retry, no outbound requests.');
 }finally{await browser.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});
