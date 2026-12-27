'use strict';
(()=>{
 let token=0,voiceMode='',phase='idle',audioBusy=false,lastQuiet,shortcutPending=false;
 const ios=window.iosCall=async (op,data={})=>{
  if(op==='editKey')data={lang:S.cfg.lang};
  const bridge=window.webkit?.messageHandlers?.ego;
  if(!bridge)throw Error('unsupported');
  return bridge.postMessage({op,data});
 };
 const bg=(op,data)=>ios(op,data).catch(()=>{});
 const wait=ms=>new Promise(resolve=>setTimeout(resolve,ms));
 const errorKey=(e,fallback='generalError')=>Object.prototype.hasOwnProperty.call(words,e?.message)?e.message:fallback;
 const check=id=>{if(id!==token||document.hidden)throw Error('interrupted');};
 function showState(p,mode='',index=null,failure=''){
  phase=p;audioBusy=p!=='idle';voiceMode=mode;
  egoReceive({type:'state',phase:p,mode,busy:audioBusy,step:'',failure,replaying:index!==null,replayIndex:index??-1,
   canReplayTurn:(!audioBusy||p==='listen'||p==='armed')&&!familyPending()});
 }
 function idle(err=''){
  familyReset();showState('idle','',null,err);
 }
 window.iosStopAudio=()=>{
  ++token;voiceMode='';audioBusy=false;phase='idle';familyReset();bg('stopAudio');
 };
 window.iosSettings=()=>{
  const hide=!!S.cfg.quiet;
  if(lastQuiet!==hide){lastQuiet=hide;bg('quiet',{value:hide});}
 };
 window.iosPause=()=>{if(audioBusy||S.busy||familyPending())native('stop');};
 window.iosShortcut=async()=>{
  if(shortcutPending)return;
  shortcutPending=true;await iosReady;
  try{if(!S.busy){closeAll();startVoice('talk');}}finally{shortcutPending=false;}
 };
 window.iosTranscribing=()=>{if(phase==='listen')showState('transcribe',voiceMode);};
 function segments(raw){
  const s=raw.replace(/\x60{3}[\s\S]*?\x60{3}/g,' ').replace(/https?:\/\/[^\s]+/g,' ').replace(/[*#\x60]/g,'').trim();
  const parts=[];let start=0,last=0;
  for(let i=0;i<s.length;i++){
   const c=s[i];if(/\s/.test(c))last=i;
   if(/[.?!؟。！\n]/.test(c)&&i-start>=28&&!/\d/.test(s[i+1]||'')||i-start>=155){
    if(i-start>=155&&last>start+70)i=last;
    const t=s.slice(start,i+1).trim();if(t)parts.push(t);start=i+1;
   }
  }
  if(s.slice(start).trim())parts.push(s.slice(start).trim());
  return parts;
 }
 async function play(id,text,mode,index=null,speed=S.cfg.speed){
  check(id);showState('speak',mode,index);
  const parts=segments(text);
  if(!parts.length)throw Error('playError');
  for(const part of parts){
   check(id);await ios('speak',{text:part,tone:S.cfg.tone,speed});
  }
 }
 async function drive(id,mode,armed,follow){
  try{
   while(id===token){
    check(id);
    if(!armed){
     showState('ready',mode);
     await ios('speak',{beep:true});check(id);
    }
    showState(armed?'armed':'listen',mode);
    const result=await ios('listen',{wake:armed,sens:S.cfg.sens});check(id);
    if(armed){if(result.matched)armed=false;continue;}
    const text=String(result.text||'').trim();
    if(mode==='dictate'){
     if(text)egoReceive({type:'dictation',text});
     idle(text?'':'emptyMic');return;
    }
    const end=/^(?:توختا|توختات|توختىتىڭ|خوش|رەھمەت بولدى|بولدى|停|停止|再见|stop|bye)$/.test(text);
    if(!text||end){
     familyReset();
     if(mode==='wake'&&!end){armed=true;follow=false;continue;}
     idle(!text&&!follow?'emptyMic':'');return;
    }
    showState('transcribe',mode);
    const resultTurn=await iosSubmit(text,true,-1,follow);
    check(id);
    if(!resultTurn?.answer){idle(S.failure);return;}
    const slow=/ئاستا|ئاستىراق|慢一|慢点/.test(text);
    await play(id,resultTurn.answer,mode,null,slow?80:S.cfg.speed);
    check(id);
    if(!S.cfg.follow&&!familyPending()){
     if(mode!=='wake'){idle();return;}
     armed=true;follow=false;
    }else follow=true;
    await wait(380);
   }
  }catch(e){if(id===token)idle(errorKey(e,'micError'));}
 }
 async function read(text,index,replay){
  const current=iosCurrent();
  if(!text||current.busy||document.hidden||replay&&familyPending())return;
  const resume=audioBusy&&(phase==='listen'||phase==='armed')&&/^(talk|wake)$/.test(voiceMode);
  if(audioBusy&&!resume)return;
  const id=++token,mode=voiceMode,standby=phase==='armed';
  try{
   showState('synth','play',replay?index:null);
   if(resume)await ios('stopAudio');
   await play(id,text,'play',replay?index:null);check(id);
   if(resume){await wait(380);check(id);return drive(id,mode,standby,true);}
   showState('idle');
  }catch(e){if(id===token)showState('idle','',null,errorKey(e,'playError'));}
 }
 window.iosRead=(text,index)=>read(text,index,false);
 function replay(index,owner){
  if(owner&&owner!==S.id||!S.canReplayTurn||S.sendPending||S.replaying)return;
  const data=iosCurrent();
  const row=index<0?null:data.turns[index];
  const prefix=row?.uncertain&&/[\u0621-\u06ff]/.test(row.a)?'بۇ ئۇچۇر تور مەنبەسىدىن دەلىللەنمىدى. ':'';
  const answer=index<0?iosLatest():row?.a;
  if(answer)return read(prefix+answer,index,true);
 }
 function pick(kind){
  if(S.busy)return;
  const picker=document.createElement('input');picker.type='file';picker.accept=kind==='image'?'image/*':'text/plain,.txt,.md,.csv';
  picker.onchange=async()=>{
   try{
    const f=picker.files[0];if(!f)return;
    if(f.size>(kind==='image'?16000000:400000))return toast('tooLarge');
    if(kind!=='image'){iosAttach({name:f.name,text:await f.text()});return;}
    const url=URL.createObjectURL(f);
    try{
     const image=new Image();image.src=url;await image.decode();
     const scale=Math.min(1,1700/Math.max(image.width,image.height)),canvas=document.createElement('canvas');
     canvas.width=Math.round(image.width*scale);canvas.height=Math.round(image.height*scale);
     canvas.getContext('2d').drawImage(image,0,0,canvas.width,canvas.height);
     iosAttach({name:f.name,image:canvas.toDataURL('image/jpeg',.86)});
    }finally{URL.revokeObjectURL(url);}
   }catch(_){toast('fileError');}
  };
  picker.click();
 }
 window.iosAction=async cmd=>{
  const v=cmd.value;
  switch(cmd.op){
   case 'chooseLayout':case 'familyPanel':return familyAction(cmd);
   case 'mic':
    if(!['talk','wake','dictate'].includes(v)||audioBusy||iosCurrent().busy||document.hidden)return;
    if(v!=='dictate'&&!S.cfg.confirm)return show('consent',{which:v});
    input.blur();familyReset();return drive(++token,v,v==='wake',false);
   case 'read':return replay(cmd.index,cmd.id);
   case 'replayLast':return replay(-1,cmd.id);
   case 'sample':return iosRead('سالام ئېگو',-1);
   case 'preview':return iosRead('ياخشىمۇسىز، مەن ئېگو. سىزگە قانداق ياردەم قىلاي؟',-1);
   case 'copy':await ios('copy',{value:v});toast('copied');return;
   case 'share':return ios('share',{value:v});
   case 'haptic':return bg('haptic');
   case 'openRef':return ios('open',{url:cmd.url});
   case 'price':return ios('open',{url:'https://api-docs.deepseek.com/zh-cn/quick_start/pricing/'});
   case 'portal':case 'browser':return ios('open',{url:'https://platform.deepseek.com/'+(v==='keys'?'api_keys':'')});
   case 'pick':return pick(v);
   case 'back':return;
   default:toast('unsupported');
  }
 };
 iosReady.then(()=>bg('ready'));
 // WKWebView's visual viewport shrinks when the system keyboard is shown.
 const viewport=window.visualViewport;
 function fit(){
  if(!viewport)return;
  html.style.setProperty('--usable',Math.round(viewport.height)+'px');
  html.style.setProperty('--topInset',Math.round(viewport.offsetTop)+'px');
 }
 if(viewport){viewport.addEventListener('resize',fit);viewport.addEventListener('scroll',fit);fit();}
})();
