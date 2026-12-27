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
function columns(target,msg){
 if(target.lastLabel===msg)return target.mask;
 var data=atob(Panel.preview(msg)),rows=data.charCodeAt(29)===2?32:16;
 var bytes=rows/16,blocks=data.charCodeAt(15);
 var mask=new Uint32Array(blocks*bytes*8);
 for(var block=0;block<blocks;block++){
   for(var y=0;y<rows;y++)for(var col=0;col<bytes;col++){
     var row=data.charCodeAt(33+block*(4+rows*bytes)+y*bytes+col);
     for(var i=0;i<8;i++)if(row&(1<<i))mask[(block*bytes+col)*8+i]|=1<<(y+(screenRows-rows)/2);
   }
 }
 target.lastLabel=msg;target.mask=mask;
 return mask;
}
function draw(msg,color){
 if(msg!==previousMessage || color!==lastColor){
   phase=0;
   previousMessage=msg;
   lastColor=color;
   messageWidth=msg?columns(panel,msg).length:0;
   el('led').setAttribute('aria-label',msg||tr('Bandeau éteint'));
 }
 paint(panel,msg,color,phase);
}
// Keep the preview in the same physical pixel grid as the connected controller.
var grid=document.createElement('canvas'), screenCols, screenRows;
function resizePreview(){
 var size=Panel.dimensions().split('x'),w=Number(size[0]),h=Number(size[1]);
 if(w===screenCols&&h===screenRows)return;
 screenCols=w;screenRows=h;
 [grid,el('led'),el('sample')].forEach(function(canvas){
   canvas.width=w*8;canvas.height=h*8;
   canvas.getContext('2d').lastLabel=null;
 });
 var darkGrid=grid.getContext('2d');
 darkGrid.fillStyle='#090e1e';
 darkGrid.fillRect(0,0,grid.width,grid.height);
 darkGrid.fillStyle='#182239';
 for(var y=0;y<h;y++)for(var x=0;x<w;x++)darkGrid.fillRect(x*8+1,y*8+1,6,6);
 lastColor='';
}
resizePreview();
function paint(target,msg,color,offset){
 target.drawImage(grid,0,0);
 if(!msg)return;
 var mask=columns(target,msg),w=mask.length;
 var start=w>screenCols?Math.floor(offset)%(w+16)-3:0;
 target.fillStyle=color;
 for(var x=0;x<screenCols;x++){
   var bits=mask[(x+start+w+16)%(w+16)]||0;
   for(var y=0;y<screenRows;y++)if(bits&(1<<y))target.fillRect(x*8+1,y*8+1,6,6);
 }
}
function panelLit(mode){
 return mode!=='Cours' && mode!=='Éteint' && mode!=='Arrêt manuel';
}
var powerOn=true;
el('power').onclick=function(){
 if(!Planning.power(!powerOn)){el('powerState').textContent=tr('Commande indisponible');return;}
 phoneLabel='';
 previousApple='';
 render();
};
var secondsTimer=null;
function updateSeconds(){
 if(document.hidden||sim||page!=='studio')return;
 var now=new Date();
 draw(hours(now.getHours()*60+now.getMinutes())+':'+('0'+now.getSeconds()).slice(-2),lastColor);
 secondsTimer=setTimeout(updateSeconds,1000-Date.now()%1000+5);
}
function render(){
 var date=new Date(),active=sim?selected:date,day=active.getDay(),minute=sim?m:date.getHours()*60+date.getMinutes();
 var back=sim?returned:localStorage.getItem('returnDate')===date.toDateString();
 var state=dailyMode(active,minute,back);
 var scheduled=state;
 el('powerBar').hidden=sim;
 if(!sim){
   state=Planning.effective(state);
   powerOn=panelLit(state);
   el('power').setAttribute('aria-checked',String(powerOn));
   el('power').querySelector('span').textContent=powerOn?tr('Éteindre'):tr('Allumer');
   el('powerState').textContent=state==='Arrêt manuel'?tr('Planning actif'):state==='Heure seule'?tr('Allumage temporaire'):powerOn?tr('Automatique'):tr('Arrêt programmé');
 }
 updateWeek(active);
 upcoming(active,minute);
 el('subtitle').textContent=page==='preferences'?tr('Affichage et routine'):(sim?tr('Simulation')+' · ':'')+active.toLocaleDateString(lang,{weekday:'long',day:'numeric',month:'long'});
 var period=vacation(active);
 el('holiday').textContent=period?tr('Vacances')+' · '+period[2]+' · '+tr('Reprise des cours')+' '+period[1] : '';
 var time=hours(minute)+':'+(sim?'00':('0'+date.getSeconds()).slice(-2));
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
   var weather=window.weatherBulletin || tr('Chargement de la météo…');
   msgs['Météo']=weather;
   captions['Météo']=weather+' · Open-Meteo.';
 }
 if(state==='Emploi du temps'){
   var subjects=subjectsFor(active);
   msgs[state]=subjects.join('  •  ')||time;
   captions[state]=subjects.join(' · ')||tr('Aucune matière cette semaine.');
 }
 if(state==='Coucher'){msgs.Coucher=tr('Au lit');captions.Coucher=tr('Rappel du coucher.');}
 if(!sim && phoneLabel && !(state==='Coucher'&&!fixed('night')) && alertWins(state,phoneKind)){
   msgs.iPhone=phoneLabel;captions.iPhone=tr('Alerte temporaire · iPhone');state='iPhone';
 }
 el('status').dataset.mode=state;el('status').textContent=modeName(state);el('caption').textContent=captions[state];el('clock').textContent=days[day]+' · '+hours(minute);
 el('home').hidden=scheduled!=='Cours'||state==='Arrêt manuel';el('controls').hidden=!sim;el('real').className=sim?'':'active';el('demo').className=sim?'active':'';
 if(el('day').value!==iso(selected))el('day').value=iso(selected);
 clearTimeout(secondsTimer);
 if(!sim && !document.hidden && page==='studio' && msgs[state]===time)
   secondsTimer=setTimeout(updateSeconds,1000-Date.now()%1000+5);
 el('slider').value=m;draw(msgs[state],ledColor(state==='Nuit'||(state==='Heure seule'&&scheduled==='Éteint')));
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
el('home').onclick=function(){if(sim)returned=true;else {localStorage.setItem('returnDate',new Date().toDateString());Planning.iphone('home');}render();};

var phoneLabel='',phoneKind='Notifications',previousApple='';
function refreshApple(){
 var raw=Planning.appleState();
 if(raw===previousApple)return;
 previousApple=raw;
 var info=JSON.parse(raw);
 var changed=phoneLabel!==info[3] || phoneKind!==info[6];
 phoneKind=info[6];
 el('appleStart').hidden=info[0];
 el('appleStart').textContent=info[4]?tr('Reprendre la connexion'):tr('Relier mon iPhone');
 el('appleForget').hidden=!info[4];
 el('appleAuto').textContent=info[4]?(info[0]?tr('Reconnexion automatique activée'):tr('Reconnexion suspendue')):'';
 el('appleStop').hidden=!info[0];
 el('appleAllow').hidden=!info[1];
 el('appleStatus').textContent=info[0]?statusLabel(info[2]):tr('Déconnecté');
 el('connection').textContent=statusLabel(info[2]);
 phoneLabel=info[3];
 if(changed && !sim && page==='studio')render();
 if(page==='preferences')refreshFilters();
}
el('appleStart').onclick=function(){Planning.iphone('start');};
el('appleForget').onclick=function(){Planning.iphone('forget');phoneLabel='';previousApple='';};
el('appleStop').onclick=function(){Planning.iphone('stop');phoneLabel='';previousApple='';};
el('appleAllow').onclick=function(){Planning.iphone('allow');};
refreshApple();
setInterval(function(){
 if(!document.hidden && (page==='preferences' || (page==='studio' && !sim && powerOn)))refreshApple();
},800);
showSettings();
if(document.fonts)document.fonts.ready.then(function(){lastColor='';render();});
// A minute change updates the model. Scrolling only moves the text.
function minuteTick(){
 if(!sim && !document.hidden)render();
 setTimeout(minuteTick,60000-Date.now()%60000+10);
}
setTimeout(minuteTick,60000-Date.now()%60000+10);
document.addEventListener('visibilitychange',function(){
 if(!document.hidden){refreshApple();render();}
});
var halfTick=false,animationTimer=null,sampleVisible=false;
function syncAnimation(){
 var needed=!document.hidden && ((page==='studio' && messageWidth>screenCols)||
   (page==='preferences' && !el('display').hidden && sampleVisible));
 if(needed && !animationTimer)animationTimer=setInterval(animate,90);
 if(!needed && animationTimer){clearInterval(animationTimer);animationTimer=null;}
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
navigate("studio");
function animate(){
 if(document.hidden)return;
 if(page==='preferences'){

   sampleOffset+=display.speed;
   previewDisplay();
   return;
 }
 if(page!=='studio'||messageWidth<=screenCols)return;
 var bulletin=['Météo','Emploi du temps'].indexOf(el('status').dataset.mode)>=0;
 halfTick=!halfTick;
 if(!bulletin && !halfTick)return;
 var old=Math.floor(phase);
 phase+=display.speed*(bulletin && sim && timer ? 2 : 1);
 if(old!==Math.floor(phase))paint(panel,previousMessage,lastColor,phase);
}
