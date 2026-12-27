// Build a self-contained UI demo from the iOS WebView. No external dependencies.
'use strict';
const fs=require('node:fs'), path=require('node:path');
const root=path.resolve(__dirname,'..');
const read=file=>fs.readFileSync(path.join(root,'ios/web',file));
const asset=(file,type)=>'data:'+type+';base64,'+read(file).toString('base64');
const source=file=>read(file).toString('utf8');
const svg=asset('drop.svg','image/svg+xml');
const font=asset('arabic.ttf','font/ttf');

function previewBridge(){
  const store=new Map(), delay=ms=>new Promise(ok=>setTimeout(ok,ms));
  const sample='ياخشىمۇسىز، سىزگە قانداق ياردەم قىلاي؟';
  let next=true;
  const display=message=>{document.getElementById('demoStatus').textContent=message;};
  // Keep the demo in memory. No device APIs, clipboard, location, or network.
  window.webkit={messageHandlers:{ego:{postMessage:async({op,data})=>{
    switch(op){
      case 'get':return {value:store.get(data.key)||''};
      case 'set':store.set(data.key,data.value);return {};
      case 'linked':return {linked:true};
      case 'chat':
        display('示例回复 · 未联网');
        await delay(350);
        return {usage:{prompt_tokens:0,completion_tokens:0},
          choices:[{finish_reason:'stop',message:{role:'assistant',content:sample}}]};
      case 'listen':
        if(data.wake)throw Error('unsupported');
        display('模拟维语输入 · 麦克风未开启');
        await delay(650);
        if(!next){next=true;display('离线演示 · 不会执行真实操作');return {text:''};}
        next=false;
        return {text:'ئىككى مىنۇتتىن كېيىن ئەسكەرت'};
      case 'speak':
        if(!data.beep)display('模拟播放 · 无声');
        await delay(data.beep?80:900);
        return {};
      case 'schedule':case 'unschedule':display('演示提醒 · 未写入设备');return {};
      case 'stopAudio':next=true;return {};
      case 'quiet':case 'ready':case 'haptic':case 'cancel':return {};
      default:display('演示版未接入此功能');throw Error('unsupported');
    }
  }}}};
  document.addEventListener('click',e=>{
    if(e.target.closest('[data-a="add"],a,input[type="file"]')){
      e.preventDefault();e.stopImmediatePropagation();display('演示版不打开附件或外部网页');
    }
  },true);
  document.getElementById('demoMode').onclick=async()=>{
    await window.iosReady;
    await window.iosPref('simpleHome',!window.iosCurrent().prefs.simpleHome);
  };
  document.getElementById('demoLang').onclick=async()=>{
    await window.iosReady;
    await window.iosPref('lang',window.iosCurrent().prefs.lang==='ug'?'zh':'ug');
  };
}

const toolbar='<div id="demoBar" dir="ltr"><span id="demoStatus">离线演示 · 不会执行真实操作</span><button id="demoMode">换首页</button><button id="demoLang">中文 / ئۇيغۇرچە</button></div>';
const style='<style>html{height:100%}body{margin:0 auto;max-width:600px;top:44px}#demoBar{position:fixed;top:0;margin:auto;max-width:600px;left:0;right:0;height:44px;display:flex;align-items:center;justify-content:center;gap:5px;font:12px sans-serif;color:#12416c;background:#e3f2ff;z-index:99999}#demoBar button{font:inherit;background:#fff;color:#084782;padding:5px 8px;border-radius:12px;min-height:30px;cursor:pointer}#demoStatus{max-width:48%;text-align:center}</style>';
const html=source('index.html')
  .replace("script-src 'self'","script-src 'unsafe-inline'")
  .replace("font-src 'self'","font-src data:")
  .replace('<title>EGO</title>','<title>EGO · 离线演示</title>')
  .replace(/<link rel="stylesheet" href="([^"]+)">/g,(_,file)=>'<style>'+source(file).replace('arabic.ttf',font)+'</style>')
  .replace('</head>',style+'</head>')
  .replace('<body>',()=>'<body>'+toolbar+'<script>('+previewBridge.toString()+')()</script>')
  .replace(/<script src="([^"]+)"><\/script>/g,(_,file)=>'<script>\n'+source(file).replace('Math.round(viewport.height)','Math.round(viewport.height)-44')+'\n</script>')
  .replaceAll('drop.svg',svg);
const dest=path.join(root,'build','EGO-demo.html');
fs.mkdirSync(path.dirname(dest),{recursive:true});
fs.writeFileSync(dest,html);
console.log(dest);
