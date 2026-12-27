'use strict';
const $=id=>document.getElementById(id);
const html=document.documentElement, root=$('root'), input=$('input'), panel=$('dialog'), side=$('side'), conv=$('conversation'), thread=$('thread');
const localeNames={zh:'简体中文',ug:'ئۇيغۇرچە',en:'English'};
const S={
 cfg:{lang:'zh',theme:'auto',font:17,motion:true,web:true,model:'flash',history:true,follow:true,tone:'clear',style:'balanced',speed:100,sens:1},
 phase:'idle',mode:'',busy:false,canReplayTurn:true,replaying:false,replayIndex:-1,localReply:"",replayable:false,failure:'',step:'',checking:false,linked:false,account:{},usage:{},phrase:'سالام ئېگو',customWake:false,
 id:'',turns:[],older:0,total:0,temp:false,used:0,rows:[],dark:false,partial:'',pending:null,edit:-1,file:'',picture:false,
 sheets:[],period:'today',search:'',side:false,sendPending:false,diagnostic:null
};
let toastTimer,scrollJob,liveBox=null,liveReply=null,liveStatus=null;
const t=k=>words[k]?words[k][S.cfg.lang==='ug'?1:S.cfg.lang==='en'?2:0]:String(k||'');
function empty(e){while(e.firstChild)e.removeChild(e.firstChild);return e;}
function el(tag,style,s){
 const e=document.createElement(tag);
 if(style)e.className=style;
 if(s!=null)e.textContent=String(s);
 return e;
}
function act(label,style,click,ic,txt){
 const b=el('button',style);
 b.type='button';b.setAttribute('aria-label',label);
 if(ic)b.appendChild(icon(ic));if(txt)b.appendChild(el('span','',txt));
 b.onclick=click;return b;
}
function circle(ic,key,click,extra){return act(t(key),'round '+(extra||''),click,ic);}
function textDir(node,s){
 node.dir='auto';if(/[\u0600-\u06ff]/.test(s||'')){node.classList.add('uy');node.lang='ug';}
 return node;
}
function addText(node,text){node.appendChild(document.createTextNode(text));}
function native(op,value,extra){
 if(typeof window.EgoHost==='undefined')return;
 window.EgoHost.post(JSON.stringify(Object.assign({op:op,value:value==null?'':value},extra||{})));
}
function feedback(){if(S.cfg.haptic)native('haptic');}
function pref(key,value){
 if(key==='web'&&value&&S.cfg.model==='pro')toast('webFlash');
 native('settings',value,{key:key});
}
function toast(key){
 const e=$('toast');e.textContent=t(key);e.hidden=false;
 clearTimeout(toastTimer);toastTimer=setTimeout(()=>{e.hidden=true;},3000);
}
function format(n){return Number(n||0).toLocaleString('en-US');}
function modelName(s){if(!s)return '';return /flash/i.test(s)?'Flash':/pro/i.test(s)?'Pro':s;}
function price(n){
 const value=Number(n||0)/1e8;
 return '¥'+(value&&value<.0001?value.toFixed(8).replace(/0+$/,''):value.toFixed(value>=1||!value?2:5).replace(/(\.\d{2}\d*?)0+$/,'$1'));
}
function dateString(ms,onlyTime){
 const d=new Date(ms),pair=n=>(n<10?'0':'')+n;
 if(isNaN(+d))return '';
 return (onlyTime?'':(d.getMonth()+1)+'/'+d.getDate()+' ')+pair(d.getHours())+':'+pair(d.getMinutes());
}
function bindStaticIcons(){
 document.querySelectorAll('[data-icon]').forEach(e=>{e.appendChild(glyph(e.dataset.icon));});
}
function themeFont(size){
 html.style.setProperty('--font',size+'px');
 html.classList.toggle('large',size>=20);
}
function refreshTheme(){
 const c=S.cfg;
 html.classList.toggle('dark',c.theme==='dark'||(c.theme==='auto'&&S.dark));
 html.classList.toggle('noMotion',!c.motion);
 themeFont(c.font);
}
function localize(){
 const c=S.cfg;
 html.lang=c.lang;html.dir=c.lang==='ug'?'rtl':'ltr';refreshTheme();
 document.querySelectorAll('[data-t]').forEach(e=>{e.textContent=t(e.dataset.t);});
 document.querySelectorAll('[data-a]').forEach(e=>{e.setAttribute('aria-label',t(e.dataset.a));});
 input.placeholder=t('message');input.setAttribute('aria-label',t('message'));
 const starter=empty($('starter'));
 ['gold','cloud','train'].forEach((ic,i)=>{
  const name=t('starter'+(i+1));
  starter.appendChild(act(name,'chip',()=>{
   if(!S.cfg.web)pref('web',true);
   input.value=t('seed'+(i+1));input.focus();resizeInput();
  },ic,name));
 });
}
function updateHome(){
 const home=!S.total&&!S.pending&&!S.localReply;
 root.classList.toggle('home',home);
 $('empty').hidden=!home;thread.hidden=home;
 $('starter').hidden=!home||!!S.file||!!input.value||S.busy||!!S.failure;
 $('privateFlag').hidden=!S.temp;
 const w=$('wakeChip');
 w.hidden=S.busy&&S.mode==='wake';
 $('hint').classList.toggle('hasContext',S.used>0);
 $('context').textContent=S.used>0?format(S.used)+' / 1M':'';
 $('context').setAttribute('aria-label',t('context')+' '+format(S.used));
 $('accountHint').textContent=t(S.linked?'hint':'setup');
 $('accountHint').classList.toggle('link',!S.linked);
 document.querySelector('.modelname').textContent=modelName(S.cfg.model);
 for(const k of ['think','web']){
  $(k).classList.toggle('on',!!S.cfg[k]);$(k).setAttribute('aria-pressed',String(!!S.cfg[k]));
 }
}
function fitTools(force){
 const bar=document.querySelector('.actions'),w=bar.clientWidth;
 if(!w)return;
 const key=[S.cfg.lang,S.cfg.font,w].join('.');
 if(!force&&bar.dataset.fit===key)return;
 bar.dataset.fit=key;
 const text=short=>{
  $('web').querySelector('span').textContent=t(short?'searchShort':'web');
  $('think').querySelector('span').textContent=t(short?'thinkShort':'think');
 };
 bar.classList.remove('compact','tight');text(false);
 if(bar.scrollWidth>w+1)bar.classList.add('tight');
 if(bar.scrollWidth>w+1)text(true);
 if(bar.scrollWidth>w+1){bar.classList.remove('tight');bar.classList.add('compact');}
}
function resizeInput(){
 input.dir=input.value?'auto':html.dir;
 input.style.height='auto';
 input.style.height=Math.min(input.scrollHeight+1,Math.max(48,innerHeight*.23),190)+'px';
 fitTools(false);
 updateHome();updateActions();followPosition();
}
function updateActions(){
 const has=!!input.value.trim()||!!S.file, sending=S.busy||S.sendPending;
 const k=sending?'stop':has?'send':'voice',b=$('send');
 if(b.dataset.show!==k){empty(b).appendChild(glyph(k));b.dataset.show=k;}
 b.setAttribute('aria-label',t(k==='voice'?'talk':k));b.classList.toggle('sending',sending||has);
 $('mic').disabled=sending;$('plus').disabled=sending;
}
function updateExtras(){
 const a=empty($('attachView')),b=empty($('editBanner'));a.hidden=!S.file;b.hidden=S.edit<0;
 if(S.file)a.append(icon(S.picture?'image':'file'),textDir(el('span','',S.file),S.file),circle('close','remove',()=>native('detach')));
 if(S.edit>=0)b.append(icon('edit'),el('span','',t('editNote')),circle('close','cancel',()=>{S.edit=-1;input.value='';updateExtras();resizeInput();}));
 updateHome();updateActions();
}
function remaining(){return conv.scrollHeight-conv.clientHeight-conv.scrollTop;}
function followPosition(){
 $('down').style.bottom=($('dock').offsetHeight+8)+'px';
 $('down').hidden=thread.hidden||remaining()<135;
}
function toEnd(animate){
 cancelAnimationFrame(scrollJob);
 scrollJob=requestAnimationFrame(()=>{
  if(animate&&S.cfg.motion&&conv.scrollTo)conv.scrollTo({top:conv.scrollHeight,behavior:'smooth'});
  else conv.scrollTop=conv.scrollHeight;
  followPosition();
 });
}
function fillInline(line,node){
 // Parse only small text tokens. Web content cannot introduce DOM attributes or actions.
 const pat=/(\*\*[^*\n]{1,500}\*\*|`[^`\n]{1,500}`|\[[^\]\n]{1,300}\]\(https?:\/\/[^\s)]{1,2000}\))/g;
 let m,last=0;
 while((m=pat.exec(line))){
  if(m.index>last)addText(node,line.slice(last,m.index));
  const s=m[0];
  if(s[0]==='*')node.appendChild(el('strong','',s.slice(2,-2)));
  else if(s[0]==='[')node.appendChild(el('span','weblink',s.slice(1,s.indexOf(']('))+' ('+s.slice(s.indexOf('](')+2,-1)+')'));
  else node.appendChild(el('code','',s.slice(1,-1)));
  last=pat.lastIndex;
 }
 if(last<line.length)addText(node,line.slice(last));
}
function richText(text,node){
 const block=/^\x60\x60\x60[^\n]*\n([\s\S]*?)(?:^\x60\x60\x60\s*$|$(?![\s\S]))/gm;
 const body=(part)=>{
  const chunks=part.trim().split(/\n{2,}/);
  for(let p of chunks){
   if(!p)continue;
   const h=/^#{1,5} /.test(p);
   if(h)p=p.replace(/^#{1,5} /,'');
   p=p.replace(/^\s*[-*] /gm,'• ');
   const item=textDir(el(h?'h3':'p'),p);fillInline(p,item);node.appendChild(item);
  }
 };
 if(text.length>180000){const p=textDir(el('p','',text),text);node.appendChild(p);return;}
 let m,last=0;
 while((m=block.exec(text))){
  body(text.slice(last,m.index));last=block.lastIndex;
  const value=m[1],code=el('div','code');
  code.dir='ltr';code.append(circle('copy','copyCode',()=>native('copy',value)),el('code','',value));node.appendChild(code);
 }
 body(text.slice(last));
}
function phaseText(){return t(S.phase==='search'?'searching':S.phase==='answer'?'fetch':S.phase==='idle'?'prepare':S.phase);}
function header(busy,model){
 const h=el('div','responsehead'),img=el('img');img.src='drop.svg';img.alt='';
 const detail=el('span',busy?'thinking':'',busy?phaseText():modelName(model));
 h.append(img,el('strong','','EGO'),detail);
 if(busy)liveStatus=detail;
 return h;
}
// Reading only references a completed, locally stored response. It never submits the prompt.
function refreshReplay(){
 thread.querySelectorAll('.replay').forEach(button=>{
  const playing=S.replaying&&S.replayIndex===Number(button.dataset.index);
  const word=t(playing?'replaying':'replay');
  if(button.getAttribute('aria-label')!==word){
   button.setAttribute('aria-label',word);
   button.querySelector('span').textContent=word;
   empty(button.querySelector('i')).appendChild(glyph(playing?'sound':'replay'));
  }
  button.classList.toggle('playing',playing);
  button.disabled=playing||S.sendPending||!S.canReplayTurn;
 });
}
function replayButton(index){
 const owner=S.id;
 const play=act(t('replay'),'replay',()=>{
  if(owner!==S.id||S.replaying||!S.canReplayTurn||S.sendPending)return;
  input.blur();
  native(index<0?'replayLast':'read','',{index,id:owner});
 },'replay',t('replay'));
 play.dataset.index=index;return play;
}
function createTurn(turn,pending){
 const block=el('article','turn'),userLine=el('div','userrow'),user=textDir(el('div','user'),turn.q);
 block.dataset.index=turn.index==null?'active':String(turn.index);
 if(turn.file)user.appendChild(textDir(el('span','filetext',turn.file),turn.file));
 addText(user,turn.q);userLine.appendChild(user);block.appendChild(userLine);
 const answer=el('div','answerbox');answer.appendChild(header(pending,turn.model));block.appendChild(answer);
 const reply=el('div','reply');answer.appendChild(reply);
 if(pending){
  liveBox=block;liveReply=reply;reply.dir='auto';reply.classList.add('stream');reply.textContent=S.partial||'';
  return block;
 }
 richText(turn.a||'',reply);
 for(const item of [['uncertain','unverified'],['cut','truncated'],['trim','trimmed']]){
  if(turn[item[0]])answer.appendChild(el('div','meta warn',t(item[1])));
 }
 const tools=el('div','tools');
 if(turn.a&&Number.isInteger(turn.index)&&turn.index>=0){
  tools.appendChild(replayButton(turn.index));
 }
 const extras=el('div','responseActions');
 extras.appendChild(circle('copy','copy',()=>native('copy',turn.a)));
 if(!turn.file){
  extras.appendChild(circle('edit','edit',()=>{
   if(S.busy)return toast('stopFirst');
   S.edit=turn.index;input.value=turn.q;updateExtras();input.focus();resizeInput();
  }));
 }
 extras.appendChild(circle('share','share',()=>native('share',turn.a)));
 if(!turn.file&&turn.index===S.total-1){
  extras.appendChild(circle('refresh','retry',()=>{
   if(S.busy||S.file||S.sendPending)return toast('stopFirst');
   const owner=S.id;
   confirmBox('retry','retryInfo',()=>{
    if(owner===S.id&&!S.file&&turn.index===S.total-1&&S.turns[S.turns.length-1]===turn)sendMessage(turn.q,turn.index);
   },'retry');
  }));
 }
 tools.appendChild(extras);
 if(turn.refs&&turn.refs.length){
  const label=t(turn.cited?'citations':'results')+' '+turn.refs.length;
  tools.appendChild(act(label,'actlink',()=>show('refs',turn),'web',label));
 }
 answer.appendChild(tools);
 if(turn.cost&&turn.cost.calls){
  const c=turn.cost;
  const bill=act(t('wordsUsed'),'bill',()=>show('turnCost',turn),null,format(c.input+c.output)+' Token · ≈ '+price(c.units));
  bill.dir='ltr';answer.appendChild(bill);
 }
 return block;
}
function renderThread(position){
 const before=conv.scrollHeight,top=conv.scrollTop,bottom=remaining()<130;
 liveBox=liveReply=liveStatus=null;
 const frag=document.createDocumentFragment();
 if(S.older>0){
  const b=act(t('older'),'mini',()=>{b.disabled=true;native('more','',{end:S.older});},'history',t('older'));
  frag.appendChild(b);
 }
 S.turns.forEach(turn=>frag.appendChild(createTurn(turn,false)));
 if(S.pending)frag.appendChild(createTurn(S.pending,true));
 else if(S.localReply){
  const box=el('article','answerbox localReply');
  const text=textDir(el('div','reply',S.localReply),S.localReply);
  box.append(header(false,''),text);
  if(S.replayable){const tools=el('div','tools');tools.appendChild(replayButton(-1));box.appendChild(tools);}
  frag.appendChild(box);
 }
 empty(thread).appendChild(frag);refreshReplay();updateHome();
 if(position==='older')conv.scrollTop=top+conv.scrollHeight-before;
 else if(position==='end'||bottom)toEnd(false);
 else conv.scrollTop=top;
 followPosition();
}
function showPartial(){
 const stick=remaining()<135;
 if(!liveReply&&S.pending)renderThread('end');
 if(!liveReply)return;
 liveReply.textContent=S.partial;
 liveReply.classList.toggle('uy',/[\u0600-\u06ff]/.test(S.partial.slice(0,200)));
 if(stick)toEnd(false);
}
function isKeyIssue(k){return /^(?:badKey|needKey|keyStore|noMoney)$/.test(k);}
function updateState(){
 refreshReplay();
 if(liveStatus)liveStatus.textContent=phaseText();
 const voice=S.busy&&S.mode!=='text'||S.busy&&/^(synth|speak)$/.test(S.phase);
 const talking=S.busy&&/^(wake|talk|train)$/.test(S.mode);
 const intent=talking&&S.phase==='armed'?(S.phrase||t('yourWord')):'';
 const homeCall=talking&&!S.total&&!S.pending&&!S.localReply;
 $('composer').hidden=talking;
 if(!talking)fitTools(false);
 $('wakeChip').classList.toggle('inactive',!!voice);
 $('hero').setAttribute('aria-label',t(voice?'stop':'talk'));
 $('greeting').textContent=homeCall?phaseText():t('hello');
 $('talkTips').hidden=!homeCall;
 $('talkTips').textContent=intent||((S.phase==='training'?S.step:t('listeningHint')));
 $('talkTips').dir='auto';
 root.classList.toggle('callMode',!!talking);
 $('voicePane').hidden=!voice;
 root.classList.toggle('speaking',!!voice);
 if(voice){
  $('current').textContent=phaseText()+(S.step?'  '+S.step:'');
  if(homeCall)$('current').textContent=t(S.mode==='wake'?'wake':S.mode==='train'?'enroll':'voice');
  const help=homeCall?t('local'):S.phase==='armed'?(S.phrase||t('yourWord')):S.phase==='listen'?t('listeningHint'):S.phase==='training'?t('speakNow'):/^(fetch|thinking|search|answer)$/.test(S.phase)?'DeepSeek':t('local');
  $('liveHint').dir='auto';$('liveHint').textContent=help;
  $('bars').hidden=!/^(listen|armed|speak|training|ready)$/.test(S.phase);
 }
 const f=empty($('failure'));f.hidden=!S.failure;
 if(S.failure){
  f.appendChild(el('span','',t(S.failure)));
  if(isKeyIssue(S.failure))f.appendChild(act(t('setup'),'mini',()=>show('account'),'key'));
  if(['network','server','badReply','interrupted'].includes(S.failure))f.appendChild(act(t('diagnose'),'mini',()=>show('diagnose'),'web',t('diagnose')));
  f.appendChild(circle('close','close',()=>{S.failure='';updateState();}));
 }
 updateHome();updateActions();followPosition();
}
function sendMessage(text,replace){
 if(S.busy||S.sendPending)return;
 if(!text.trim()&&!S.file)return;
 S.sendPending=true;updateActions();refreshReplay();input.blur();
 native('send',text.trim()||t('describe'),{replace:replace==null?-1:replace});
}
function stop(){native('stop');}
function startVoice(which,phrase){
 if(S.busy||S.sendPending)return toast('stopFirst');
 if(which==='wake'||which==='talk'){
  if(!S.cfg.confirm){show('consent',{which:which});return;}
 }
 closeAll();input.blur();native('mic',which,{phrase:phrase||''});
}
function newChat(){
 function go(){closeAll();input.blur();native('new');}
 if(S.busy||S.sendPending)confirmBox('new','stopInfo',go,'new');else go();
}
