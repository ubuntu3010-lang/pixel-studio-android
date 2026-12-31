function schoolWeek(date){
 return Planning.week(date.getFullYear(),date.getMonth()+1,date.getDate());
}
function subjectsFor(date){
 return JSON.parse(Planning.names(JSON.stringify(lessons[date.getDay()]),schoolWeek(date)));
}
var shownWeek='';
function updateWeek(date){
 var monday=shifted(date,-((date.getDay()+6)%7));
 if(iso(monday)===shownWeek)return;
 shownWeek=iso(monday);
 el('weekLabel').textContent=tr('Semaine')+' '+schoolWeek(monday);
 var rows='';
 for(var i=0;i<7;i++){
   var current=shifted(monday,i),n=current.getDay();
   var range=courses[n],period=vacation(current);
   var classes=school(current)?hours(range[0])+' – '+hours(range[1]):(period?tr('Vacances'):tr('Libre'));
   var summary=reminders(current).map(function(event){return escaped(modeName(event[1]))+' '+hours(event[0]);});
   rows+='<div class="line"><div class="row"><strong>'+days[n]+' '+current.toLocaleDateString(lang,{month:'numeric',day:'numeric'})+'</strong><b>'+classes+'</b></div><small>'+summary.join(' · ')+'</small></div>';
 }
 el('week').innerHTML=rows;
}
function stop(){clearInterval(timer);timer=null;el('play').textContent=tr('Lecture accélérée');}
var previousMessage='',lastColor='',messageWidth=0;
// Render the exact one-bit glyphs sent over Bluetooth. Cache each canvas independently.
function columns(target,msg,art,clock,isTimer){
 var face=clock?clockOptions[0]:0;
 isTimer=!!isTimer;
 if(target.lastLabel===msg && target.art===art&&target.face===face&&target.isTimer===isTimer)return target.mask;
 target.art=art;target.face=face;target.isTimer=isTimer;
 target.mask=decodeMask(art?Panel.previewArt(msg):(face||isTimer)?Panel.styledPreview(msg,face,isTimer):Panel.preview(msg),screenRows);
 target.lastLabel=msg;
 return target.mask;
}
function decodeMask(encoded,height){
 var data=atob(encoded),rows=data.charCodeAt(29)===2?32:16;
 var bytes=rows/16,blocks=data.charCodeAt(15);
 var mask=new Uint32Array(blocks*bytes*8);
 for(var block=0;block<blocks;block++){
   for(var y=0;y<rows;y++)for(var col=0;col<bytes;col++){
     var row=data.charCodeAt(33+block*(4+rows*bytes)+y*bytes+col);
     for(var i=0;i<8;i++)if(row&(1<<i))mask[(block*bytes+col)*8+i]|=1<<(y+(height-rows)/2);
   }
 }
 return mask;
}
function draw(msg,color,art,clock,isTimer){
 if(msg!==previousMessage || color!==lastColor){
   phase=0;
   previousMessage=msg;
   lastColor=color;
   messageWidth=msg?columns(panel,msg,art,clock,isTimer).length:0;
   el('led').setAttribute('aria-label',art?tr('Dessin pixel'):msg||tr('Bandeau éteint'));
 }
 paint(panel,msg,color,phase,art,clock,isTimer);
}
// Keep the preview in the same physical pixel grid as the connected controller.
var grid=document.createElement('canvas'), screenCols, screenRows;
function resizePreview(force){
 var size=Panel.dimensions().split('x'),w=Number(size[0]),h=Number(size[1]);
 if(!(w>=32&&w<=448&&w%8===0&&(h===16||h===20||h===32)))return;
 if(!force&&w===screenCols&&h===screenRows)return;
 screenCols=w;screenRows=h;
 [grid,el('led'),el('sample'),el('clockSample')].forEach(function(canvas){
   canvas.width=w*8;canvas.height=h*8;
   canvas.getContext('2d').lastLabel=null;
 });
 paintGrid(grid,w,h);
 if(window.resizeDraft&&!force)resizeDraft(w,h===20?16:h);
 phase=sampleOffset=messageWidth=0;
 lastColor='';
}
function paintGrid(grid,w,h){
 var darkGrid=grid.getContext('2d');
 darkGrid.fillStyle='#090e1e';
 darkGrid.fillRect(0,0,grid.width,grid.height);
 darkGrid.fillStyle='#182239';
 for(var y=0;y<h;y++)for(var x=0;x<w;x++)darkGrid.fillRect(x*8+1,y*8+1,6,6);
}
resizePreview();
// Some older WebViews discard canvas backing stores after screen-off.
// Restore both the grid and the visible canvas, even at unchanged dimensions.
function restorePreview(){
 if(document.hidden||!el('welcome').hidden)return;
 if(route==='direct'||route==='studio'){
   panel=el('led').getContext('2d');
   resizePreview(true);
   render();
 }else if(route==='display'||route==='clockStyle'){
   resizePreview(true);
   if(route==='display')previewDisplay();else clockForm();
 }
}
el('led').addEventListener('contextrestored',restorePreview);
el('led').addEventListener('click',restorePreview);
window.addEventListener('pageshow',restorePreview);
function paint(target,msg,color,offset,art,clock,isTimer){
 target.drawImage(grid,0,0);
 if(!msg)return;
 paintMask(target,columns(target,msg,art,clock,isTimer),color,offset,screenCols,screenRows);
}
function paintMask(target,mask,color,offset,screenCols,screenRows){
 var w=mask.length;
 var start=w>screenCols?Math.floor(offset)%(w+16)-3:0;
 target.fillStyle=color;
 var colors=target.effect===1?[0xff6060,0xffb536,0xffed63,0x50ed99,0x54d8ff,0xa893ff,0xff80ca].map(function(c){return ledColor(false,false,c);}):null;
 for(var x=0;x<screenCols;x++){
   var column=(x+start+w+16)%(w+16),bits=mask[column]||0;
   if(colors)target.fillStyle=colors[Math.floor(column/(screenRows===32?16:8))%7];
   for(var y=0;y<screenRows;y++)if(bits&(1<<y))target.fillRect(x*8+1,y*8+1,6,6);
 }
}
function panelLit(mode){
 return mode!=='Cours' && mode!=='Éteint' && mode!=='Arrêt manuel';
}
var powerOn=true,powerStatus='';
function showPowerState(){
 el('powerState').textContent=[window.liveConnection,powerStatus].filter(Boolean).join(' · ');
}
el('power').onclick=function(){
 if(sim||page!==(direct?'direct':'studio'))return;
 if(!Planning.power(!powerOn)){el('powerState').textContent=tr('Commande indisponible');return;}
 phoneLabel='';
 previousApple='';
 render();
};
var secondsTimer=null;
function updateSeconds(){
 if(document.hidden||sim||page!=='studio')return;
 var now=new Date();
 draw(clockText(now.getHours()*60+now.getMinutes(),now.getSeconds()),lastColor,false,true);
 secondsTimer=setTimeout(updateSeconds,1000-Date.now()%1000+5);
}
function render(){
 clearTimeout(secondsTimer);
 if(!el('welcome').hidden||document.hidden){syncAnimation();return;}
 if(page==='direct'){renderLive();return;}
 if(page==='preferences'||page==='panels'){syncAnimation();return;}
 var date=new Date(),active=sim?selected:date,day=active.getDay(),minute=sim?m:date.getHours()*60+date.getMinutes();
 var back=sim?returned:panelStorage.getItem('returnDate')===date.toDateString();
 var state=dailyMode(active,minute,back);
 // In the minute-by-minute simulation a brief reminder belongs to its start minute.
 if(sim&&state==='Lecture'&&minute!==slots(active).read)state=vacation(active)?'Horloge':'Maison';
 var scheduled=state;
 el('powerBar').hidden=sim||direct;
 if(!sim&&!direct){
   state=Planning.effective(state);
   powerOn=panelLit(state);
   el('power').setAttribute('aria-checked',String(powerOn));
   el('power').querySelector('span').textContent=powerOn?tr('Éteindre'):tr('Allumer');
   powerStatus=state==='Arrêt manuel'?tr('Planning actif'):state==='Heure seule'?tr('Allumage temporaire'):powerOn?tr('Automatique'):tr('Arrêt programmé');
   showPowerState();
 }
 updateWeek(active);
 upcoming(active,minute);
 el('subtitle').textContent=page==='preferences'?tr('Affichage et routine'):(sim?tr('Simulation')+' · ':'')+active.toLocaleDateString(lang,{weekday:'long',day:'numeric',month:'long'});
 var period=vacation(active);
 el('holiday').textContent=period?tr('Vacances')+' · '+period[2]+' · '+tr('Reprise des cours')+' '+period[1] : '';
 var time=clockText(minute,sim?0:date.getSeconds());
 var msgs={'Horloge':time,'Nuit':time,'Lecture':tr('Temps de lire'),'Maison':time,'Cours':''};
 var captions={'Horloge':tr('Horloge de vacances · luminosité de jour.'),'Nuit':tr('Horloge à luminosité réduite.'),'Lecture':tr('Rappel de lecture.'),'Maison':back?tr('Retour enregistré pour cette journée.'):tr('Disponible pour tes rappels et notifications.'),'Cours':tr('Bandeau éteint pendant les cours et les pauses.')};
 msgs['Arrêt manuel']='';
 captions['Arrêt manuel']=tr('Le planning continue. Allume le panneau pour reprendre la routine en cours.');
 msgs['Heure seule']=time;
 captions['Heure seule']=tr('Heure seule jusqu’au prochain changement du planning.');
 msgs['Éteint']='';
 captions['Éteint']=tr('Horloge de nuit désactivée.');
 var entry=customEntry(state);
 if(entry){msgs[state]=entry.text;captions[state]=entry.text;}
 if(state==='Météo'){
   var weather=window.weatherBulletin || (direct?tr('Météo'):tr('Chargement de la météo…'));
   msgs['Météo']=weather===tr('Météo indisponible.')?time:weather;
   captions['Météo']=weather+' · Open-Meteo';
 }
 if(state==='Emploi du temps'){
   var subjects=subjectsFor(active);
   msgs[state]=subjects.join('  •  ')||time;
   captions[state]=subjects.join(' · ')||tr('Aucune matière cette semaine.');
 }
 if(state==='Coucher'){msgs.Coucher=tr('Au lit');captions.Coucher=tr('Rappel du coucher.');}
 if(!direct && !sim && phoneLabel && !(state==='Coucher'&&!fixed('night',active)) && alertWins(state,phoneKind)){
   state=phoneSource;msgs[state]=phoneLabel;captions[state]=tr('Alerte temporaire');
 }
 el('status').dataset.mode=state;el('status').textContent=modeName(state);el('caption').textContent=captions[state];el('clock').textContent=days[day]+' · '+hours(minute);
 el('home').hidden=(direct&&!sim)||scheduled!=='Cours'||state==='Arrêt manuel';el('controls').hidden=!sim;el('real').className=sim?'':'active';el('demo').className=sim?'active':'';
 if(el('day').value!==iso(selected))el('day').value=iso(selected);
 clearTimeout(secondsTimer);
 if(clockSeconds && !sim && !document.hidden && page==='studio' && msgs[state]===time)
   secondsTimer=setTimeout(updateSeconds,1000-Date.now()%1000+5);
 el('slider').value=m;draw(msgs[state],ledColor(state==='Nuit'||state==='Heure seule'||state==='Coucher',msgs[state]===time),false,msgs[state]===time);
 syncAnimation();
}
el('real').onclick=function(){sim=false;stop();render();};el('demo').onclick=function(){sim=true;render();};
el('day').onchange=function(){if(!this.value)return;selected=new Date(this.value+"T12:00:00");m=morning(selected);returned=false;phase=0;render();};
el('slider').oninput=function(){stop();m=Number(this.value);phase=0;render();};
function advanceSimulation(){
 var current=dailyMode(selected,m,returned);
 var scroll=customEntry(current)||['Météo','Emploi du temps'].indexOf(current)>=0;
 if(scroll && messageWidth>screenCols && phase<Math.ceil(messageWidth)+4)return;
 var next=transitions(selected).find(function(event){return event[0]>m;});
 m=Math.min(m+5,next?next[0]:1440);
 if(m>=1440){m=0;selected=shifted(selected,1);returned=false;}
 render();
}
el('play').onclick=function(){if(timer){stop();return;}el('play').textContent=tr('Pause');timer=setInterval(advanceSimulation,1000);};
el('home').onclick=function(){if(page!=='studio'||(direct&&!sim))return;if(sim)returned=true;else {panelStorage.setItem('returnDate',new Date().toDateString());Planning.iphone('home');}render();};

var phoneLabel='',phoneSource='iPhone',phoneKind='Notifications',previousApple='';
function refreshApple(){
 if(!sim&&page==="studio"&&["Lecture","Coucher"].indexOf(el("status").dataset.mode)>=0&&Planning.effective(el("status").dataset.mode)!==el("status").dataset.mode)render();
 var raw=Planning.appleState();
 if(raw===previousApple)return;
 previousApple=raw;
 var info=JSON.parse(raw);
 var source=info[7]?'Android':'iPhone';
 var changed=phoneLabel!==info[3] || phoneKind!==info[6] || phoneSource!==source;
 phoneSource=source;
 phoneKind=info[6];
 el('appleStart').hidden=info[0];
 el('appleRecover').hidden=info[0]||info[4]||route!=='phoneLink'||!Planning.canRecoverIphone();
 el('appleStart').textContent=info[4]?tr('Reprendre la connexion'):tr('Relier mon iPhone');
 el('appleForget').hidden=!info[4];
 el('appleAuto').textContent=info[4]?(info[0]?tr('Reconnexion automatique activée'):tr('Reconnexion suspendue')):'';
 el('appleStop').hidden=!info[0];
 el('appleAllow').hidden=!info[1];
 el('appleStatus').textContent=info[0]?(info[2]==='iPhone connecté'?tr('Connecté'):tr('Connexion…')):tr('Déconnecté');
 el('connection').textContent=statusLabel(info[2]);
 phoneLabel=info[3];
 if(changed && !sim && (page==='studio'||page==='direct'))render();
 if(route==='appFilters'||route==='notifications')refreshFilters();
}
el('appleRecover').onclick=function(){Planning.iphone('recover');};
el('appleStart').onclick=function(){Planning.iphone('start');};
el('appleForget').onclick=function(){Planning.iphone('forget');phoneLabel='';previousApple='';};
el('appleStop').onclick=function(){Planning.iphone('stop');phoneLabel='';previousApple='';};
el('appleAllow').onclick=function(){Planning.iphone('allow');};
refreshApple();
setInterval(function(){
 if(!document.hidden && el('welcome').hidden && (['preferences','phoneLink','appFilters'].indexOf(route)>=0 || ((page==='studio'||(page==='direct'&&el('directAlerts').checked)) && !sim && powerOn)))refreshApple();
},800);
showSettings();
if(document.fonts)document.fonts.ready.then(function(){lastColor='';render();});
// A minute change updates the model. Scrolling only moves the text.
function minuteTick(){
 if(!sim&&!document.hidden&&(page==='studio'||page==='calendar'))render();
 setTimeout(minuteTick,60000-Date.now()%60000+10);
}
setTimeout(minuteTick,60000-Date.now()%60000+10);
document.addEventListener('visibilitychange',function(){
 if(!document.hidden){refreshApple();restorePreview();if(route==='health')Panel.diagnostics(false);}
});
var halfTick=false,animationTimer=null,sampleVisible=false,sampleTick=null;
function syncAnimation(){
 var visible=!document.hidden && el('welcome').hidden;
 var sample=visible && route==='display' && sampleVisible;
 var clock=sample && (sampleNight||sampleClock);
 var needed=visible && (((route==='studio'||route==='direct') && messageWidth>screenCols)||(sample&&!clock));
 if(needed && !animationTimer)animationTimer=setInterval(animate,90);
 if(!needed && animationTimer){clearInterval(animationTimer);animationTimer=null;}
 clearTimeout(sampleTick);
 if(visible && (clock||route==='clockStyle')){
   var period=clockSeconds?1000:60000;
   sampleTick=setTimeout(function(){
     if(route==='clockStyle')clockForm();else if(route==='display')previewDisplay();
     syncAnimation();
   },period-Date.now()%period+5);
 }
}
function checkSample(){
 var rect=el('sample').getBoundingClientRect();
 sampleVisible=rect.bottom>0 && rect.top<document.querySelector('main').clientHeight;
 syncAnimation();
}
if(typeof IntersectionObserver!=='undefined'){
 new IntersectionObserver(function(items){
   sampleVisible=items[0].isIntersecting||items[0].intersectionRatio>0;
   syncAnimation();
 }).observe(el('sample'));
}else{
 document.querySelector('main').addEventListener('scroll',checkSample);
 window.addEventListener('resize',checkSample);
}

document.addEventListener('visibilitychange',syncAnimation);
navigate(location.hash==='#panels'?'panels':direct?'direct':'studio');
function animate(){
 if(document.hidden)return;
 if(page==='preferences'){

   sampleOffset+=display.speed;
   previewDisplay();
   return;
 }
 if((route!=='studio'&&route!=='direct')||messageWidth<=screenCols)return;
 var bulletin=['Météo','Emploi du temps'].indexOf(el('status').dataset.mode)>=0;
 halfTick=!halfTick;
 if(!bulletin && !halfTick)return;
 var old=Math.floor(phase);
 phase+=(panel.effect===2?0.4:panel.effect===3?1.8:display.speed)*(bulletin && sim && timer ? 2 : 1);
 if(old!==Math.floor(phase))paint(panel,previousMessage,lastColor,phase);
}
