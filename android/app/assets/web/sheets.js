'use strict';
function segment(parent,key,choices,selected,choose){
 const bar=el('div','swatch');bar.setAttribute('role','group');bar.setAttribute('aria-label',t(key));
 choices.forEach(pair=>{
  const name=t(pair[1]),on=pair[0]===selected;
  const b=act(name,on?'selected':'',()=>{if(!on)choose(pair[0]);},null,name);
  b.setAttribute('aria-pressed',String(on));bar.appendChild(b);
 });
 parent.appendChild(bar);
}
function range(label,key,lo,hi,formatFn,preview){
 const block=el('div','field'),l=el('label','',t(label)),n=el('b','nums',formatFn(S.cfg[key]));
 const e=el('input');e.type='range';e.min=lo;e.max=hi;e.value=S.cfg[key];e.dir='ltr';e.id='select-'+key;l.htmlFor=e.id;
 e.oninput=()=>{n.textContent=formatFn(+e.value);if(preview)preview(+e.value);};
 e.onchange=()=>{pref(key,+e.value);};
 l.appendChild(n);block.append(l,e);return block;
}
function row(title,ic,click,opts){
 const opt=opts||{},b=el(click?'button':'div','srow'+(opt.danger?' destructive':'')+(opt.selected?' selected':''));
 if(click)b.onclick=click;
 if(ic){const leading=icon(ic);leading.className="tileIcon tile-"+ic;b.appendChild(leading);}
 const body=el('div','rowMain'),titleNode=el('span','',opt.raw?title:t(title));
 titleNode.dir='auto';body.appendChild(titleNode);
 if(opt.note){const note=el('small','',opt.rawNote?opt.note:t(opt.note));note.dir='auto';body.appendChild(note);}
 b.appendChild(body);
 if(opt.value!=null){const v=el('div','metaVal',opt.value);v.dir='auto';b.appendChild(v);}
 if(typeof opt.on==='boolean'){
  b.appendChild(el('div','toggle'+(opt.on?' on':'')));b.setAttribute('role','switch');b.setAttribute('aria-checked',String(opt.on));
 }else if(opt.selected)b.appendChild(icon('check'));
 else if(click&&!opt.noArrow)b.appendChild(icon(opt.external?'external':'arrow'));
 if(opt.disabled)b.disabled=true;
 if(opt.tag)b.dataset.row=opt.tag;
 return b;
}
function link(title,ic,value,note){return row(title,ic,()=>show(title),{value:value,note:note,tag:title});}
function toggle(title,key,note,ic,after){
 return row(title,ic,()=>{
  if((key==='private'||key==='history')&&S.busy)return toast('stopFirst');
  pref(key,!S.cfg[key]);if(after)after();
 },{on:!!S.cfg[key],note:note,tag:key});
}
function group(){
 const box=el('div','box');
 for(const item of arguments)if(item)box.appendChild(item);
 return box;
}
function section(key){return el('div','section',t(key));}
function note(key){return el('div','note',t(key));}
function major(key,ic,click,extra){return act(t(key),extra||'primary',click,ic,t(key));}
function gap(){return el('div','gap');}
function pad(){return el('div','sheetPad');}
function topSheet(){return S.sheets[S.sheets.length-1];}
function activeSheet(){const page=topSheet();return page?page.key:'';}
function capturePosition(){
 const current=topSheet(),body=panel.querySelector('.sheetScroll');
 if(current&&body)current.y=body.scrollTop;
}
let previousFocus;
function modalFocus(e){
 if(!previousFocus)previousFocus=document.activeElement;
 if(document.activeElement&&document.activeElement.blur)document.activeElement.blur();
 try{e.focus({preventScroll:true});}catch(_){e.focus();}
}
function mask(){
 const dialog=!!S.sheets.length,active=dialog||S.side;
 $('mask').hidden=!active;panel.hidden=!dialog;side.hidden=!S.side;
 root.setAttribute('aria-hidden',String(active));root.inert=active;
 side.setAttribute('aria-hidden',String(dialog||!S.side));side.inert=dialog||!S.side;
 if(!active&&previousFocus){
  if(previousFocus.tagName==='BUTTON'&&previousFocus.isConnected)previousFocus.focus({preventScroll:true});
  previousFocus=null;
 }
}
function show(key,data){
 capturePosition();S.sheets.push({key:key,data:data||{},y:0});
 buildSheet(false);mask();modalFocus(panel);
 if((key==='usage'||key==='account')&&S.linked&&!S.checking&&(!S.account.at||Date.now()-S.account.at>90000))native('balance');
}
function redrawSheet(){
 if(!topSheet())return;
 if(['custom','rename','train','confirm'].indexOf(activeSheet())>=0)return;
 capturePosition();buildSheet(true);
}
function closeAll(){
 S.sheets=[];S.side=false;S.search='';empty(panel);empty(side);mask();
}
function goBack(){
 if(S.sheets.length){
  S.sheets.pop();
  if(S.sheets.length){buildSheet(false);modalFocus(panel);}else{empty(panel);if(S.side)modalFocus(side);}
  mask();
 }else if(S.side)closeAll();
 else if(S.edit>=0){input.value='';S.edit=-1;updateExtras();resizeInput();}
 else native('back');
}
function confirmBox(title,detail,go,goKey,danger){
 show('confirm',{title:title,detail:detail,go:go,goKey:goKey||'ok',danger:!!danger});
}
function renderHistory(){
 const list=$('historyList');if(!list)return;
 const y=list.scrollTop;empty(list);
 const prefix=S.search.trim().toLocaleLowerCase();
 const items=S.rows.filter(r=>(r.title||'').toLocaleLowerCase().includes(prefix));
 if(!items.length)list.appendChild(note(prefix?'noResults':'noChats'));
 items.forEach(r=>{
  const line=el('div','entry'+(r.id===S.id?' active':''));
  if(r.pin)line.appendChild(icon('pin'));
  const b=act(r.title,'subject',()=>{
   if(S.busy)return toast('stopFirst');
   closeAll();native('select',r.id);
  });b.dir='auto';b.textContent=r.title||t('new');
  line.append(b,circle('more','more',()=>show('manage',r)));list.appendChild(line);
 });
 list.scrollTop=y;
}
function drawer(){
 S.side=true;empty(side);
 const top=el('div','sideTop');
 top.append(el('b','logo','EGO'),circle('close','close',closeAll));
 const find=el('input');find.type='search';find.dir='auto';find.placeholder=t('search');find.setAttribute('aria-label',t('search'));find.autocomplete='off';
 find.value=S.search;find.oninput=()=>{S.search=find.value;renderHistory();};
 const list=el('div');list.id='historyList';
 const settings=act(t('settings'),'profile',()=>show('settings'));
 const img=el('img');img.src='drop.svg';img.alt='';
 const label=el('div','rowMain');label.append(el('b','',t('settings')),el('small','',S.linked?'DeepSeek · '+t('linkedShort'):t('setup')));
 settings.append(img,label,icon('settings'));
 side.append(top,find,gap(),row('new','new',newChat,{noArrow:true}),row(S.temp?'tempOff':'temp','temp',()=>{
  if(S.busy)return toast('stopFirst');
  if(!S.cfg.history){show('privacy');return;}
  pref('private',!S.cfg.private);closeAll();
 },{noArrow:true,selected:S.temp}),list,settings);
 renderHistory();mask();modalFocus(side);
}
function layoutPanel(op){
 // A layout switch can destroy the WebView. Preserve the unsent input in memory only.
 native(op,'',{unsent:input.value,id:S.id,edit:S.edit});
}
function listSettings(content){
 const c=S.cfg,profile=act(t('account'),'profile',()=>show('account'));
 const glyphBox=el('div','glyph'),label=el('div','rowMain');
 glyphBox.appendChild(icon(S.linked?'profile':'key'));
 label.append(el('b','','DeepSeek'),el('small','',S.linked?t('linked')+(balanceText()?' · '+balanceText():''):t('setup')));
 profile.append(glyphBox,label,icon('arrow'));
 const totals=S.usage.today||{};
 content.append(group(
  row('homeMode','appearance',()=>layoutPanel('chooseLayout'),{value:t(c.simpleHome?'simpleMode':'standardMode'),tag:'homeMode'}),
  row('familyTitle','profile',()=>layoutPanel('familyPanel'),{tag:'familyTitle'})),profile,group(
  link('usage','chart','≈ '+price(totals.units),t('day')+' · '+format((totals.input||0)+(totals.output||0))+' Token'),
  link('model','flash',modelName(c.model))),
  group(link('lang','lang',localeNames[c.lang]),link('appearance','appearance',t(c.theme)),link('sound','voice',t(c.tone)),link('prefs','sliders',t(c.style))),
  group(link('privacy','lock'),link('diagnose','radio'),link('about','info','2.0.0-rc2')));
}
function models(content){
 const c=S.cfg;
 for(const key of ['flash','pro']){
  const b=row('DeepSeek '+modelName(key),key,()=>pref('model',key),{raw:true,note:key,selected:c.model===key,noArrow:true,tag:key});
  content.appendChild(group(b));
 }
 content.append(group(toggle('think','think','thinkInfo','reason'),toggle('web','web','webInfo','web')),
   note('modelInfo'),group(row('context','history',()=>show('context'),{value:format(S.used)+' / 1M'})));
}
function balanceText(){
 if(!S.linked)return '';
 const rows=S.account.rows||[];
 return rows.map(b=>{
  const cur=b.currency,n=String(b.total_balance==null?'':b.total_balance);
  return (cur==='CNY'?'¥':cur==='USD'?'$':cur+' ')+n;
 }).join('  ');
}
function balanceCard(){
 const card=el('div','money'),top=el('div','flexline');
 const refresh=act(t('refresh'),'mini',()=>native('balance'),'refresh',t(S.checking?'checking':'refresh'));
 refresh.disabled=S.checking;
 top.append(el('small','',t('balance')),refresh);
 card.append(top,el('div','val nums',balanceText()||'—'));
 if(S.account.at)card.appendChild(el('small','',t('cachedAt')+' '+dateString(S.account.at)));
 return card;
}
function account(content){
 if(S.linked)content.appendChild(balanceCard());
 content.append(group(row('openPlatform','profile',()=>native('portal'),{external:true,tag:'platform'}),row('manageKeys','key',()=>native('portal','keys'),{external:true}),row('browser','web',()=>native('browser'),{external:true})),
  note('portalInfo'));
 const b=major(S.checking?'checking':S.linked?'replaceKey':'addKey','key',()=>native('editKey'));b.disabled=S.checking;
 content.append(b,gap());
 content.appendChild(group(link('diagnose','radio')));
 if(S.linked)content.append(group(link('usage','chart'),row('unlink','trash',()=>confirmBox('unlink','unlinkInfo',()=>native('removeKey'),'unlink',true),{danger:true,disabled:S.checking})));
}
function stats(c,full){
 const stats=el('div','stats');
 const add=(label,n)=>{
  const a=el('div');a.append(el('small','',t(label)),el('b','nums',n));stats.appendChild(a);
 };
 add('estimate',price(c.units));add(full?'requests':'webCount',format(full?c.calls:c.searches));
 add('inTok',format(c.input));add('outTok',format(c.output));add('cached',format(c.cached));
 if(full)add('webCount',format(c.searches));
 return stats;
}
function costs(content){
 if(S.linked)content.appendChild(balanceCard());else content.append(group(link('account','key')));
 segment(content,'usage',[['today','day'],['month','month'],['all','all']],S.period,v=>{S.period=v;redrawSheet();});
 const u=S.usage,c=u[S.period]||{},days=u.days||[];
 const card=group(stats(c,true));
 if(!c.calls)card.appendChild(note('noUsage'));
 content.appendChild(card);
 if(days.length){
  const chart=el('div','chart'),points=days.map(d=>(d.sum.input||0)+(d.sum.output||0)),max=Math.max(1,...points);
  days.forEach((d,i)=>{
   const w=el('div'),bar=el('i'),count=points[i];
   bar.style.height=(4+count*68/max)+'px';if(!count)bar.style.opacity='.18';
   const btn=act(d.day+' · '+format(count)+' Token','barButton',()=>show('daily',d));
   btn.append(bar,el('span','',d.day.slice(-2)));w.appendChild(btn);
   chart.appendChild(w);
  });
  const field=el('div','field');
  field.append(section('week'),chart);content.appendChild(group(field));
 }
 content.append(group(row('bill','profile',()=>native('portal'),{external:true}),row('price','external',()=>native('price'),{external:true})),note('costInfo'));
 if((u.recent||[]).length){
  const rows=group();content.append(section('recent'),rows);
  u.recent.forEach(c=>rows.appendChild(row(modelName(c.model)+' · '+dateString(c.date),'',()=>show('turnCost',{cost:c}),{raw:true,value:price(c.units),note:format(c.input+c.output)+' Token',rawNote:true})));
 }
}
function voicePrefs(content,wakeOnly){
 const c=S.cfg,armed=S.busy&&S.mode==='wake';
 if(!wakeOnly){
  content.appendChild(section('tone'));
  segment(content,'tone',[['clear','clear'],['warm','warm']],c.tone,v=>pref('tone',v));
  content.append(group(range('speed','speed',80,120,n=>n+'%'),row(S.busy&&S.mode==='play'?'stop':'playTest',S.busy&&S.mode==='play'?'stop':'play',()=>S.busy&&S.mode==='play'?stop():native('preview'),{noArrow:true,tag:'preview'})),
   group(toggle('autoRead','read','autoReadInfo','sound'),toggle('follow','follow','followInfo','chat')),note('voiceHelp'));
 }
 const name=S.phrase||t('yourWord');
 const phrase=el('div','phrase');phrase.append(section('wakeWord'),textDir(el('b','',name),name));
 const repeat=row('sample','sound',()=>S.busy&&S.mode==='play'?stop():native('sample'),{noArrow:true,disabled:S.busy&&S.mode!=='play'});
 content.append(group(phrase,S.customWake?null:repeat,row('enroll','mic',()=>show('train'),{disabled:S.busy}),
  S.customWake?row('resetWake','refresh',()=>confirmBox('resetWake','resetInfo',()=>native('resetWake'),'resetWake',true),{danger:true,disabled:S.busy}):null));
 if(!wakeOnly){
  content.appendChild(section('sens'));segment(content,'sens',[[0,'low'],[1,'medium'],[2,'high']],c.sens,v=>pref('sens',v));
 }else content.appendChild(group(toggle('follow','follow','followInfo','chat'),link('sound','sliders')));
 content.append(note('wakeInfo'),major(armed?'endWake':'startWake',armed?'stop':'radio',()=>{if(armed){stop();closeAll();}else startVoice('wake');}),note('readWarn'));
}
function editField(text,hint,max,multi){
 const f=el(multi?'textarea':'input',multi?'multi':'single');
 f.placeholder=t(hint);f.setAttribute('aria-label',t(hint));f.dir='auto';f.value=text||'';f.maxLength=max;f.autocomplete='off';
 return f;
}
function buildSheet(refresh){
 const item=topSheet(),k=item.key,rec=item.data||{},c=S.cfg;
 const bar=el('div','sheetBar'),body=el('div','sheetScroll'),nested=S.sheets.length>1||S.side;
 let heading=t(k),focus=null;
 switch(k){
  case 'settings':listSettings(body);break;
  case 'account':account(body);break;
  case 'diagnose':{
   const result=S.diagnostic;
   body.appendChild(note('diagnosticNote'));
   if(result){
    const tile=(title,v)=>row(title,v==='connectionOK'?'check':v==='checking'?'refresh':'info',null,{raw:true,note:v});
    const playing=S.busy&&S.mode==='play';
    body.appendChild(group(tile('DeepSeek API',result.api),tile('Open-Meteo',result.meteo),
      result.observation?row('korla','',null,{note:'\u2066'+result.observation+'\u2069',rawNote:true}):null,
      result.observation?row(playing?'stop':'weatherPreview',playing?'stop':'play',()=>playing?stop():native('weatherPreview'),{noArrow:true,disabled:S.busy&&!playing}):null));
    if(result.adjusted)body.appendChild(note('timeCorrected'));
   }
   const run=major(result?result.active?'checking':'testAgain':'testNow','radio',()=>native('diagnose'));
   run.disabled=!!(result&&result.active);body.appendChild(run);
   if(result&&['badKey','needKey','keyStore','connectionNoKey','noMoney'].includes(result.api))body.append(gap(),group(link('account','key')));
   break;
  }
  case 'model':models(body);break;
  case 'usage':costs(body);break;
  case 'daily':heading=rec.day;body.append(group(stats(rec.sum,true)),note('costInfo'));break;
  case 'turnCost':{
   const usage=rec.cost;heading=t('wordsUsed');
   body.append(section(modelName(usage.model)+' · '+dateString(usage.date)),group(stats(usage,false)),note('costInfo'),group(link('usage','chart')));break;
  }
  case 'lang':{
   const box=group();heading=t('chooseLang');
   for(const l of ['zh','ug','en']){
    const b=row(localeNames[l],'',()=>pref('lang',l),{raw:true,selected:c.lang===l,noArrow:true,tag:l});
    b.querySelector('span').lang=l;box.appendChild(b);
   }
   body.appendChild(box);break;
  }
  case 'appearance':{
   body.appendChild(section('theme'));
   segment(body,'theme',[['auto','auto'],['light','light'],['dark','dark']],c.theme,v=>pref('theme',v));
   const example=el('div','sampleText',t('previewText'));
   body.append(group(range('font','font',14,27,n=>n+' sp',themeFont),example),
    group(toggle('haptic','haptic'),toggle('motion','motion')),
    group(row('renderer','appearance',()=>confirmBox('renderer','rendererChange',()=>native('renderer','native'),'switchNative'),{value:t('glass'),note:'rendererInfo'})));break;
  }
  case 'prefs':
   body.appendChild(section('style'));
   segment(body,'style',[['short','short'],['balanced','balanced'],['detail','detail']],c.style,v=>pref('style',v));
   body.append(group(toggle('ugReply','ugReply','ugReplyInfo','voice')),group(link('custom','edit',c.custom?t('enable'):''),
     toggle('think','think','thinkInfo','reason'),toggle('web','web','webInfo','web')),note('modelInfo'));break;
  case 'custom':{
   const f=editField(c.custom,'customHint',1400,true);focus=f;
   body.append(f,note('customNote'),major('save','check',()=>{pref('custom',f.value);goBack();toast('settingSaved');}));break;
  }
  case 'privacy':
   body.append(group(toggle('history','history','historyInfo','history'),c.history?toggle('temp','private','tempNote','temp'):null,
    toggle('quiet','quiet','quietInfo','eye')),group(row('clearChats','trash',()=>confirmBox('clearChats','clearInfo',()=>{native('history','clear');closeAll();},'clearChats',true),{danger:true})),
    section('terms'),note('dataNote'),note('voicePrivacy'));break;
  case 'about':{
   const logo=el('div','aboutLogo'),img=el('img');img.src='drop.svg';img.alt='';
   logo.append(img,el('b','logo','EGO'),el('small','sub',t('newVersion')+' 2.0.0-rc2'));
   body.append(logo,note('offline'),note('readWarn'),group(link('privacy','lock'),link('license','file')),note('personal'));break;
  }
  case 'license':body.append(note('personal'),el('pre','credits',window.egoCredits||''));break;
  case 'sound':case 'wake':voicePrefs(body,k==='wake');break;
  case 'train':{
   heading=t('enroll');const f=editField('', 'phraseName',36,false);
   body.append(note('trainInfo'),f,gap(),major('startTrain','mic',()=>startVoice('train',f.value.trim())));break;
  }
  case 'consent':
   heading=t('firstUse');body.append(note('voicePrivacy'),note('readWarn'),major(rec.which==='wake'?'startWake':'speakNow','voice',()=>{
    pref('confirm',true);closeAll();native('mic',rec.which);
   }),gap(),major('cancel',null,goBack,'secondary'));break;
  case 'context':{
   const box=el('div','field'),p=el('progress');p.max=1048576;p.value=S.used;
   const reading=el('b','nums',format(S.used)+' / 1,048,576');
   box.append(reading,p);
   body.append(group(box),note('contextInfo'),group(link('usage','chart'),row('new','new',newChat)));break;
  }
  case 'add':
   body.append(group(row('picture','image',()=>{closeAll();if(c.model==='pro')pref('model','flash');native('pick','image');},{note:'pictureInfo'}),
    row('document','file',()=>{closeAll();native('pick','doc');},{note:'documentInfo'})),
    group(link('wake','radio'),link('context','history'),link('settings','settings')),note('attachNote'));break;
  case 'refs':{
   heading=t(rec.cited?'citations':'results');
   const refs=group();
   (rec.refs||[]).forEach((ref,i)=>{
    const r=row(ref.title||ref.host,'',()=>native('openRef','',{index:rec.index,ref:i}),{raw:true,note:ref.host+(ref.date?' · '+ref.date:''),rawNote:true,external:true});
    r.querySelector('small').dir='ltr';refs.appendChild(r);
   });
   body.append(refs,note('sourceNote'));break;
  }
  case 'manage':
   heading=t('more');
   body.append(textDir(el('div','note',rec.title),rec.title),group(row(rec.pin?'unpin':'pin','pin',()=>{native('history','pin',{id:rec.id});goBack();}),
    row('rename','edit',()=>show('rename',rec)),row('delete','trash',()=>confirmBox('delete','deleteInfo',()=>{
     native('history','delete',{id:rec.id});goBack();
    },'delete',true),{danger:true})));break;
  case 'rename':{
   const f=editField(rec.title,'rename',64,false);focus=f;
   const save=()=>{if(f.value.trim()){native('history','rename',{id:rec.id,name:f.value.trim()});goBack();goBack();}};
   f.onkeydown=e=>{if(e.key==='Enter'&&!e.isComposing)save();};body.append(f,gap(),major('save','check',save));break;
  }
  case 'confirm':
   heading=t(rec.title);body.append(note(rec.detail),major(rec.goKey,null,()=>{goBack();rec.go();},'primary'+(rec.danger?' dangerBtn':'')),gap(),major('cancel',null,goBack,'secondary'));break;
 }
 bar.append(nested?circle('back','back',goBack):pad(),el('b','',heading),circle('close','close',closeAll));
 panel.setAttribute('aria-label',heading);empty(panel).append(bar,body);panel.hidden=false;
 body.scrollTop=item.y||0;
 if(focus&&!refresh)requestAnimationFrame(()=>{if(document.contains(focus)){focus.focus();if(k==='rename')focus.select();}});
}
