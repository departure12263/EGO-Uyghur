'use strict';
function replaceSession(e){
 const changed=S.id!==e.id,oldTotal=S.total;
 if(changed){
  S.edit=-1;input.value='';S.file='';S.picture=false;S.sendPending=false;S.failure='';
 }
 S.localReply=e.localReply||"";S.replayable=!!e.replayable;
 S.id=e.id||'';S.turns=e.turns||[];S.total=e.total||0;S.temp=!!e.temp;S.used=+e.used||0;S.older=e.older||0;
 S.pending=e.draft?{q:e.draft,file:S.file}:null;
 if(!S.pending)S.partial='';
 updateExtras();resizeInput();
 renderThread(changed||oldTotal<e.total&&!liveBox?'end':'stay');
 if(S.side)renderHistory();
 if(activeSheet()==='context')redrawSheet();
}
function webReceive(e){
 if(!e||!e.type)return;
 switch(e.type){
  case 'settings':{
   const old=S.cfg,oldLink=S.linked,langChanged=old.lang!==e.prefs.lang;
   S.cfg=e.prefs;S.linked=!!e.linked;S.phrase=e.phrase||'';S.customWake=!!e.customWake;S.account=e.account||{};
   if(!oldLink&&S.linked&&isKeyIssue(S.failure))S.failure='';
   if(langChanged){localize();renderThread('stay');}
   refreshTheme();updateExtras();resizeInput();updateState();
   if(S.side&&(langChanged||oldLink!==S.linked))drawer();
   if(activeSheet()!=='appearance'||old.font===S.cfg.font)redrawSheet();
   break;
  }
  case 'nativeTheme':S.dark=!!e.dark;refreshTheme();break;
  case 'list':S.rows=e.rows||[];if(S.side)renderHistory();break;
  case 'usage':S.usage=e.data||{};S.account=e.account||{};if(['settings','usage','account'].includes(activeSheet()))redrawSheet();break;
  case 'checking':S.checking=!!e.on;if(['usage','account'].includes(activeSheet()))redrawSheet();break;
  case 'diagnostic':S.diagnostic=e;if(activeSheet()==='diagnose')redrawSheet();break;
  case 'session':replaceSession(e);break;
  case 'older':{
   if(e.id&&e.id!==S.id)break;
   const known=new Set(S.turns.map(v=>v.index));
   S.turns=(e.items||[]).filter(v=>!known.has(v.index)).concat(S.turns);
   S.older=+e.older||0;renderThread('older');break;
  }
  case 'state':{
   const busy=S.busy;
   S.phase=e.phase||'idle';S.mode=e.mode||'';S.busy=!!e.busy;S.step=e.step||'';S.failure=e.failure||'';
   S.sendPending=false;
   S.replaying=!!e.replaying;
   S.canReplayTurn=e.canReplayTurn==null?!S.busy:!!e.canReplayTurn;
   S.replayIndex=Number.isInteger(e.replayIndex)?e.replayIndex:-1;
   if(!S.busy)$('bars').style.setProperty('--level','0');
   updateState();
   if(busy!==S.busy&&['sound','wake','diagnose'].includes(activeSheet()))redrawSheet();
   break;
  }
  case 'clearInput':input.value='';S.edit=-1;resizeInput();updateExtras();break;
  case 'homeReply':
   if(e.id&&S.id!==e.id)break;
   S.localReply=e.localReply==null?e.text:e.localReply;S.replayable=!!e.replayable;renderThread('end');break;
  case 'begin':
   S.localReply='';
   if(S.mode==='text'){input.value='';S.edit=-1;resizeInput();}
   S.pending={q:e.text,file:e.file};S.partial='';S.sendPending=false;S.failure='';
   updateExtras();renderThread('end');break;
  case 'partial':S.partial=e.text||'';showPartial();break;
  case 'level':$('bars').style.setProperty('--level',String(Math.max(0,Math.min(1,+e.n||0))));break;
  case 'file':S.file=e.name||'';S.picture=!!e.picture;updateExtras();break;
  case 'dictation':
   input.value=(input.value.trim()?input.value.trim()+' ':'')+(e.text||'');resizeInput();break;
  case 'restore':
   if(!input.value.trim()){input.value=e.text||'';S.edit=e.replace==null?-1:e.replace;}
   updateExtras();resizeInput();break;
  case 'resetDraft':
   S.pending=null;S.partial='';renderThread('stay');break;
  case 'toast':
   S.sendPending=false;updateActions();toast(e.key||'generalError');break;
 }
};
window.egoReceive=function(e){
 webReceive(e);
 if(window.familyEvent)familyEvent(e);
 if(e.type==='settings'&&window.iosSettings)iosSettings();
};
window.egoBack=goBack;
window.egoDismiss=closeAll;
function listen(){
 bindStaticIcons();localize();
 panel.setAttribute('role','dialog');side.setAttribute('role','dialog');panel.setAttribute('aria-modal','true');side.setAttribute('aria-modal','true');
 panel.tabIndex=-1;side.tabIndex=-1;
 $('mask').onclick=goBack;
 $('menu').onclick=drawer;$('model').onclick=()=>show('model');$('create').onclick=newChat;
 $('wakeChip').onclick=()=>show('wake');$('hero').onclick=()=>S.busy?stop():startVoice('talk');
 $('plus').onclick=()=>show('add');$('accountHint').onclick=()=>show(S.linked?'settings':'account');
 $('context').onclick=()=>show('context');$('down').onclick=()=>toEnd(true);
 $('web').onclick=()=>pref('web',!S.cfg.web);$('think').onclick=()=>pref('think',!S.cfg.think);
 $('mic').onclick=()=>startVoice('dictate');$('endVoice').onclick=stop;$('liveOrb').onclick=stop;
 $('send').onclick=()=>{
  if(S.busy||S.sendPending)stop();
  else if(input.value.trim()||S.file)sendMessage(input.value,S.edit);
  else startVoice('talk');
 };
 input.oninput=resizeInput;
 input.addEventListener('keydown',e=>{
  if(e.key==='Enter'&&(e.ctrlKey||e.metaKey)&&!e.isComposing){e.preventDefault();if(input.value.trim()||S.file)sendMessage(input.value,S.edit);}
 });
 conv.addEventListener('scroll',followPosition,{passive:true});
 window.addEventListener('resize',()=>{const bottom=remaining()<140;resizeInput();if(bottom)toEnd(false);});
 document.addEventListener('click',e=>{
  if(e.target.closest&&e.target.closest('button')&&!e.target.closest('#mask'))feedback();
 },true);
 document.addEventListener('keydown',e=>{
  if(e.key==='Escape'){e.preventDefault();goBack();}
  if(e.key==='Tab'&&(S.side||S.sheets.length)){
   const tabRoot=S.sheets.length?panel:side;
   const choices=Array.from(tabRoot.querySelectorAll('button:not(:disabled),input,textarea')).filter(e=>!!e.offsetWidth);
   const first=choices[0],last=choices[choices.length-1];
   if(first&&(e.shiftKey&&document.activeElement===first||!e.shiftKey&&document.activeElement===last)){e.preventDefault();(e.shiftKey?last:first).focus();}
  }
 });
 if(document.fonts){document.fonts.ready.then(()=>{resizeInput();fitTools(true);});document.fonts.onloadingdone=()=>fitTools(true);}
 resizeInput();updateState();native('init');
}
listen();
