'use strict';
const {chromium}=require('playwright'),path=require('node:path'),fs=require('node:fs'),assert=require('node:assert/strict');
const web=path.resolve(__dirname,'../web'),record=path.resolve(__dirname,'../../samples');
fs.mkdirSync(record,{recursive:true});
(async()=>{
 const browser=await chromium.launch({channel:'chrome',headless:true,args:['--disable-background-networking']});
 try{
 const page=await browser.newPage({viewport:{width:393,height:772},deviceScaleFactor:2,isMobile:true,hasTouch:true});
 const errors=[];
 page.on('pageerror',e=>{console.error(e);errors.push(String(e));});
 page.on('console',m=>{if(m.type()==='error')errors.push(m.text())});
 await page.route('**/*',r=>{
  const u=new URL(r.request().url());
  if(u.hostname!=='ego.invalid'||!/^\/[\w-]+\.(?:html|css|svg|ttf|js)$/.test(u.pathname)){errors.push('Unexpected '+u);return r.abort();}
  return r.fulfill({path:path.join(web,u.pathname)});
 });
 await page.addInitScript(()=>{
  window.calls=[];window.testQueue=[];window.webkit={messageHandlers:{ego:{postMessage:async({op,data})=>{
   calls.push(op);
   switch(op){
    case 'get':return {value:localStorage.getItem(data.key)||''};
    case 'set':localStorage.setItem(data.key,data.value);return {};
    case 'linked':return {linked:true};
    case 'chat':return {usage:{prompt_tokens:45,completion_tokens:24},choices:[{finish_reason:'stop',message:{role:'assistant',content:'ياخشىمۇسىز، سىزگە قانداق ياردەم قىلاي؟'}}]};
    case 'stopAudio':if(window.interrupt)interrupt();return {};
    case 'speak':return new Promise(r=>setTimeout(()=>r({}),60));
    case 'listen':if(window.testQueue.length)return window.testQueue.shift();return new Promise((r,j)=>window.interrupt=()=>j(Error('interrupted')));
    default:return {};
   }
  }}}};
 });
 await page.goto('https://ego.invalid/index.html');await page.evaluate(()=>iosReady);
 const snap=async name=>{await page.evaluate(()=>document.fonts.ready);await page.screenshot({path:path.join(record,name+'.png'),animations:'disabled'})};
 const count=async op=>page.evaluate(op=>calls.filter(x=>x===op).length,op);
 assert.equal(await count('chat'),0);assert.equal(await count('listen'),0);
 await snap('standard');
 await page.evaluate(()=>show('settings'));await page.locator('[data-row="homeMode"]').click();
 await snap('choose');
 await page.locator('[data-row="simpleMode"]').click();await page.waitForSelector('.easyTalk');
 await page.reload();await page.evaluate(()=>iosReady);await page.waitForSelector('.easyTalk');
 await page.locator('.easyTalk').click();await page.waitForSelector('#dialog .primary');
 assert.equal(await count('listen'),0);await page.evaluate(()=>testQueue.push({text:'ئىككى مىنۇتتىن كېيىن ئەسكەرت'}));
 await page.locator('#dialog .primary').click();await page.waitForFunction(()=>S.phase==='listen'&&!!S.localReply);
 assert.equal(await count('schedule'),1);assert.equal(await count('chat'),0);
 await page.locator('.easyReplay').click();await page.waitForFunction(()=>calls.filter(x=>x==='listen').length>=3);
 assert.equal(await count('schedule'),1);assert.equal(await count('chat'),0);
 await page.locator('.easyStop').click();await page.waitForFunction(()=>!S.busy);
 await page.evaluate(()=>iosPref('lang','ug'));await snap('simple');
 await page.evaluate(()=>familyAction({op:'familyPanel'}));await page.locator('.familyLayer [data-row="homeMode"]').click();
 await page.locator('[data-row="standardMode"]').click();await page.waitForSelector('#bar');
 await page.evaluate(async()=>{await iosPref('lang','zh');await iosPref('theme','dark');await iosSubmit('用维语问个好吧。',false)});
 await page.waitForSelector('.replay');await snap('replay');
 const n=await count('speak');await page.locator('.replay').click();
 await page.waitForFunction(()=>!S.busy);assert.equal(await count('speak'),n+1);assert.equal(await count('chat'),1);
 const sid=await page.evaluate(()=>S.id);await page.reload();await page.evaluate(()=>iosReady);
 assert.ok(await page.evaluate(id=>S.id!==id&&!S.total&&!S.cfg.simpleHome&&S.cfg.theme==='dark',sid));
 await page.evaluate(id=>native('select',id),sid);await page.waitForSelector('.replay');
 await page.locator('.replay').click();await page.waitForFunction(()=>!S.busy);assert.equal(await count('chat'),0);
 await page.evaluate(()=>startVoice('wake'));await page.waitForFunction(()=>S.phase==='armed');
 await page.evaluate(()=>window.iosPause());await page.waitForFunction(()=>!S.busy);
 assert.deepEqual(errors,[]);console.log('Integrated EGO iOS UI + engine + mock native bridge passed. No external traffic.');
 }finally{await browser.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});
