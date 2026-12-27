'use strict';
// Capture the actual packaged WebView assets with sample data, never a live account.
const {chromium}=require('playwright');
const path=require('node:path'),fs=require('node:fs'),assert=require('node:assert/strict');
(async()=>{
 const browser=await chromium.launch({channel:'chrome',headless:true,args:['--disable-background-networking']});
 try{
  const folder=path.resolve(__dirname,'../app/assets/web');
  const page=await browser.newPage({viewport:{width:1319,height:944},deviceScaleFactor:1.5});
  const errors=[];
  page.on('pageerror',e=>errors.push(String(e)));
  await page.route('**/*',route=>{
   const url=new URL(route.request().url());
   if(url.hostname!=='ego.invalid'||!/^\/[\w-]+\.(html|js|svg|css|ttf)$/.test(url.pathname)){
    errors.push('Unexpected resource');return route.abort();
   }
   return route.fulfill({path:path.join(folder,url.pathname)});
  });
  await page.addInitScript(()=>{window.EgoHost={post:()=>{}};});
  const file=path.resolve(__dirname,'../checks-v2/previews');
  fs.mkdirSync(file,{recursive:true});
  for(const lang of ['zh','ug']){
   const captions=lang==='zh'?['标准对话','设置与首页模式','再听一遍']:['维语首页','维语设置','维语重播'];
   await page.setContent('<!doctype html><html lang="zh"><style>*{box-sizing:border-box}body{min-height:100vh;background:linear-gradient(145deg,#f0f5fc,#e1eaf8 68%,#e9eafa);margin:0;display:flex;justify-content:center;gap:30px;color:#152747;font:600 20px/1.4 "Microsoft YaHei",sans-serif} section{width:393px}h2{display:flex;align-items:center;gap:12px;font-size:22px;line-height:1;margin:30px 8px 21px;letter-spacing:.4px}b{font:600 16px/30px "Segoe UI";color:#476389;letter-spacing:1px}iframe{display:block;border:0;border-radius:34px;width:393px;height:808px;box-shadow:0 16px 36px #28457c1e,0 1px 5px #1930501f,0 0 0 1px #ffffffaa}</style><body>'+
     captions.map((t,i)=>'<section><h2><b>0'+(i+1)+'</b>'+t+'</h2><iframe name="frame'+i+'" src="https://ego.invalid/index.html"></iframe></section>').join('')+'</body></html>');
   for(let i=0;i<3;i++){
    const frame=page.frame('frame'+i);
    await frame.waitForFunction(()=>typeof window.egoReceive==='function');
    await frame.evaluate(async ({index,lang})=>{
     egoReceive({type:'settings',prefs:{...S.cfg,lang,theme:index===2?'dark':'light',font:17,motion:false,simpleHome:false},linked:false});
     const q=lang==='ug'?'ماڭا بىر تېپىشماق ئېيتىپ بەرگىن.':'用维语给我讲个谜语。';
     const a='ئۆزى يوق، ئاۋازى بار. سەن نېمە دېسەڭ، ئۇمۇ شۇنى دەيدۇ. بۇ نېمە؟';
     const turns=index===2?[{q,a,index:0,model:'flash'}]:[];
     egoReceive({type:'session',id:'sample',turns,total:turns.length});
     if(index===1){drawer();show('settings');}
     await document.fonts.ready;
     await new Promise(r=>requestAnimationFrame(()=>requestAnimationFrame(r)));
    },{index:i,lang});
   }
   const total=await page.frame("frame1").evaluate(()=>panel.querySelector(".sheetBar").offsetHeight+panel.querySelector(".sheetScroll").scrollHeight+4);
   const height=Math.max(808,Math.ceil(total/.94));
   await page.setViewportSize({width:1319,height:height+130});
   await page.evaluate(h=>document.querySelectorAll("iframe").forEach(frame=>frame.style.height=h+'px'),height);
   assert.ok(await page.frame("frame1").evaluate(()=>{const box=panel.querySelector(".sheetScroll");return box.scrollHeight<=box.clientHeight+1;}));
   await page.screenshot({path:path.join(file,'overview-'+lang+'.png'),animations:'disabled'});
  }
  assert.deepEqual(errors,[]);
  console.log('Rendered two offline EGO previews.');
 }finally{await browser.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});
