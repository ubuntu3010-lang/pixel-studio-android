// Only the selected profile is queried. Polling reads cached results and never
// sends a command. An explicit test is serialized with normal panel traffic.
function healthDuration(ms){
 if(ms<0)return '—';
 var s=Math.floor(ms/1000);
 function two(n){return n<10?'0'+n:String(n);}
 return two(Math.floor(s/3600))+':'+two(Math.floor(s/60)%60)+':'+two(s%60);
}
function healthTime(stamp){
 return new Date(stamp).toLocaleTimeString(lang,{hour12:false,hour:'2-digit',minute:'2-digit',second:'2-digit'});
}
function healthRows(data){
 var list=el('healthEvents');
 if(list.dataset.events===data)return;
 var rows=data?data.split(','):[];
 el('healthTotal').textContent=String(rows.length);
 list.dataset.events=data;
 list.textContent='';
 var labels=['',tr('Liaison interrompue'),tr('Connexion impossible'),tr('Identification impossible'),
   tr('Échec de transmission'),tr('Bluetooth désactivé'),tr('Connexion rétablie'),tr('Panneau incompatible'),tr('Déconnexion prolongée')];
 if(!rows.length){
   var none=document.createElement('p');
   none.className='line';none.textContent=tr('Aucun incident enregistré');list.appendChild(none);
 }
 rows.forEach(function(row){
   var parts=row.split(':'), code=Number(parts[1]),stamp=Number(parts[0]);
   if(!labels[code]||!isFinite(stamp))return;
   var line=document.createElement('div'), label=document.createElement('span'),when=document.createElement('small');
   line.className='line'+(code===6?' recovered':'');
   label.textContent=labels[code];
   when.textContent=new Date(stamp).toLocaleDateString(lang)+' · '+healthTime(stamp);
   line.appendChild(label);line.appendChild(when);list.appendChild(line);
 });
}
function showHealth(d){
 if(route!=='health'&&route!=='healthLog')return;
 var selected=fleet.filter(function(item){return item[0]===remembered;})[0];
 var states={ok:tr('Connecté'),transport:tr('Connecté'),empty:tr('Aucun panneau enregistré'),
   off:tr('Bluetooth désactivé'),denied:tr('Accès requis'),paused:tr('En pause'),waiting:tr('Connexion…'),
   confirm:tr('Confirmer mon iPhone'),idle:tr('Déconnecté'),unused:tr('Non configuré'),sleep:tr('Éteint')};
 var ready=d.state==='ok'||d.state==='transport', testing=d.test===1||d.test===2;
 el('healthPanel').classList.toggle('linked',ready);
 el('healthName').textContent=selected?panelLabel(selected):tr('Panneau LED');
 el('healthModel').textContent=selected?[selected[2],selected[3]].filter(Boolean).join(' · '):'';
 el('healthState').textContent=states[d.state]||tr('Déconnecté');
 el('healthPhone').textContent=states[d.iphone]||tr('Déconnecté');
 var grants=systemGrants();
 el('healthAlarm').hidden=!grants.nearby;
 el('healthExact').textContent=grants.exact?tr('Autorisé'):tr('Accès requis');
 el('outage').hidden=!(d.outage>=0);
 el('outage').classList.toggle('prolonged',!!d.prolonged);
 el('outageLabel').textContent=d.prolonged?tr('Déconnexion prolongée'):tr('Connexion…');

 el('healthStats').hidden=d.state==='empty';
 el('healthMs').textContent=d.latency<0?'—':d.latency+' ms';
 if(route==='health'){
   syncDurations(d);
   var canTest=ready&&d.canDisplayTest;
   el('tryLed').disabled=!canTest||!!d.night;
   el('nightTest').disabled=!canTest||!!d.scroll;
   el('tryLed').textContent=d.scroll?tr('Arrêter')+' · '+d.scroll+' s':tr('Tester le défilement · 12 s');
   el('scrollFeedback').textContent=canTest?'':d.alert?tr('Attends la fin de la notification pour lancer un test.'):tr('Test disponible quand le bandeau connecté affiche l’heure de jour.');
   updateNightButton();
   el('weatherResult').textContent=window.weatherBulletin||'';
 }
 el('healthCount').textContent=String(d.count);
 var measured=typeof d.recoveryMs==='number'&&d.recoveryMs>=0;
 el('recoveryRow').hidden=!measured;
 el('recoveryTime').textContent=!measured?'':d.recoveryMs<1000?d.recoveryMs+' ms':
   d.recoveryMs<60000?(d.recoveryMs/1000).toLocaleString(lang,{maximumFractionDigits:2})+' s':healthDuration(d.recoveryMs);
 healthRows(d.events);
 el('runHealth').disabled=!ready||testing;
 var result=tr('Le test conserve l’affichage actuel.');
 if(!ready)result=states[d.state]||tr('Déconnecté');
 else if(testing)result=tr('Vérification en cours…');
 else if(d.test===3)result=tr('Réponse au test')+' · '+d.testMs+' ms · '+healthTime(d.testAt);
 else if(d.test===4)result=tr('Échec de transmission');
 else if(d.test===5||d.state==='transport')result=tr('Écriture Bluetooth uniquement, sans confirmation du panneau.');
 if(el('healthResult').textContent!==result)el('healthResult').textContent=result;
 if(testing){
   clearTimeout(healthTimer);
   healthTimer=setTimeout(function(){if(!document.hidden&&route==='health')Panel.diagnostics(false);},320);
 }
}
var healthTimer;
el('runHealth').onclick=function(){
 this.disabled=true;
 el('healthResult').textContent=tr('Vérification en cours…');
 Panel.diagnostics(true);
};

// Bluetooth polling can take longer than a second. Extrapolate between
// samples using the monotonic browser clock, resetting on reconnection.
var durations=null,durationTick;
function stopHealth(){
 clearTimeout(healthTimer);clearTimeout(durationTick);
 clearTimeout(nightButtonTimer);durations=null;
}
function syncDurations(d){
 var now=performance.now();
 if(!durations||durations.loss!==d.loss||durations.count!==d.count||
    (durations.since>=0)!==(d.since>=0)||(durations.outage>=0)!==(d.outage>=0)||
    (d.since>=0&&Math.abs(d.since-(durations.since+now-durations.at))>500)){
   durations={at:now,since:d.since,outage:d.outage,loss:d.loss,count:d.count};
 }
 clearTimeout(durationTick);
 function tick(){
   if(route!=='health'||document.hidden||!durations)return;
   var delta=performance.now()-durations.at;
   var age=durations.since>=0?durations.since+delta:-1;
   var outage=durations.outage>=0?durations.outage+delta:-1;
   el('healthSince').textContent=healthDuration(age);
   el('outageAge').textContent=healthDuration(outage);
   el('healthLoss').textContent=durations.loss?healthDuration(Math.max(0,Date.now()-durations.loss)):tr('Aucune');
   var running=Math.max(0,age,outage);
   durationTick=setTimeout(tick,1002-running%1000);
 }
 tick();
}
el('tryLed').onclick=function(){
 if(!remembered)return;
 this.disabled=true;
 Panel.test(remembered);
};
el('weatherTest').onclick=function(){
 el('weatherResult').textContent=tr('Chargement de la météo…');
 Planning.refreshWeather();
};
function weatherChanged(){
 var report=window.weatherBulletin||'';
 el('weatherResult').textContent=report;
 el('holidayWeather').textContent=enabled('weather')&&report?report+' · Open-Meteo':'';
 el('weatherTest').disabled=report===tr('Chargement de la météo…')&&!direct&&enabled('weather');
}
