var paths={
 pulse:'M2 12h5l3-8 4 16 3-8h5',
 bed:'M3 5v15m18 0v-7q0-3-3-3H9v6M3 16h18M3 9h4v5',
 reminders:'M10 6h10M10 12h10M10 18h10M3 6l1 1 2-3M3 12l1 1 2-3M3 18l1 1 2-3',
 clock:'M12 2a10 10 0 1 0 .01 0M12 6v6l4 2',
 android:'M3 16a9 9 0 0 1 18 0Z M7 8 5 5M17 8l2-3M8 12h.2M16 12h.2',
 pairPhones:'M3 5q0-2 2-2h6q2 0 2 2v12q0 2-2 2H5q-2 0-2-2Z M7 16h2M16 6h3q2 0 2 2v11q0 2-2 2h-4M17 18h.5',
 weather:'M7 18a4 4 0 1 1 1-7 6 6 0 0 1 11 1 3 3 0 0 1 0 6Z M5 8a4 4 0 0 1 7-2M7 2v1M2 5l1 1M14 3l-1 1',
 archive:'M3 4h18v5H3z M5 9v11h14V9 M10 13h4',
 globe:'M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0M2 12h20M12 2q-9 10 0 20q9-10 0-20',
 bell:'M4 17h16l-2-3V9a6 6 0 0 0-12 0v5z M10 20q2 3 4 0M12 2v1',
 phone:'M7 2h10q2 0 2 2v16q0 2-2 2H7q-2 0-2-2V4q0-2 2-2M10 19h4',
 rank:'M4 5h16M4 12h12M4 19h8',
 apps:'M4 4h6v6H4z M14 4h6v6h-6z M4 14h6v6H4z M14 14h6v6h-6z',
 ble:'M5 6l14 11-7 5V2l7 5L5 18',
 led:'M12 2v2m0 16v2M2 12h2m16 0h2M5 5l1 1m12 12 1 1M5 19l1-1M18 6l1-1M7 12a5 5 0 1 0 10 0a5 5 0 1 0-10 0',
 direct:'M13.5 2 4 14h7l-.5 8L20 10h-7z',
 calendar:'M5 5h14q2 0 2 2v12q0 2-2 2H5q-2 0-2-2V7q0-2 2-2z M7 3v4m10-4v4M3 10h18M7 14h2m4 0h3m-9 3h2',
 preferences:'M3 6h5m5 0h8M3 12h11m5 0h2M3 18h3m5 0h10M8 6a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0M14 12a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0M6 18a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0',
 moon:'M20 15A9 9 0 0 1 9 4a9 9 0 1 0 11 11Z',
 sun:'M7 12a5 5 0 1 0 10 0a5 5 0 1 0-10 0M12 2v2m0 16v2M2 12h2m16 0h2M5 5l1 1m12 12 1 1M5 19l1-1M18 6l1-1',
 book:'M12 6Q7 3 2 5v14q5-2 10 1 5-3 10-1V5q-5-2-10 1v14'
};
paths.panels='M4 4h16q2 0 2 2v10q0 2-2 2H4q-2 0-2-2V6q0-2 2-2M7 21h10M7 9h.1M12 9h.1M17 9h.1M7 13h.1M12 13h.1M17 13h.1';
paths.routine=paths.calendar;paths.local=paths.phone;
function icon(name){
 return '<svg aria-hidden="true" viewBox="0 0 24 24"><path d="'+paths[name]+'"/></svg>';
}
function appearance(dark){
 document.body.classList.toggle('dark',dark);
 el('theme').checked=dark;
 localStorage.setItem('appearance',dark?'dark':'light');
}
appearance(localStorage.getItem('appearance')==='dark');
el('theme').onchange=function(){appearance(this.checked);};
Array.prototype.forEach.call(document.querySelectorAll('.tile'),function(tile){
 tile.innerHTML=icon(tile.classList[1]);
});
el('chooseDirect').insertAdjacentHTML('afterbegin',icon('direct'));
el('chooseRoutine').insertAdjacentHTML('afterbegin',icon('calendar'));
var buttons=document.querySelectorAll('nav button');
var page='studio',route='',stack=[];
function showPage(target,title,save,scroll){
 if(route==='priority'&&target!=='priority')finishRank(false);
 if(route==='androidRemote'&&target!=='androidRemote')resetRelay();
 if(route==='backup'&&target!=='backup')resetBackup();
 if(route==='pairPanel'&&target!=='otherList'&&target!=='confirmPanel'&&target!=='pairPanel')Panel.cancel();
 if(target==='bluetooth'){el('confirmForget').hidden=true;el('forget').hidden=false;}
 if(route==='health')stopHealth();
 route=target;
 stop();
 el('saved').textContent=el('error').textContent='';
 saveForm=save||null;
 el('formActions').hidden=!saveForm;
 var livePage=target==='direct';
 document.body.classList.toggle('livePage',livePage);
 el('studio').hidden=!livePage&&target!=='studio';
 el('desk').hidden=!livePage;
 el('runBar').hidden=true;
 el('home').hidden=el('controls').hidden=true;
 el('powerBar').hidden=livePage!==direct;
 Array.prototype.forEach.call(document.querySelectorAll('.screen'),function(screen){screen.hidden=screen.id!==target;});
 el('back').hidden=!stack.length;
 document.querySelector('header').classList.toggle('sub',!!stack.length);
 el('subtitle').hidden=!!stack.length||page==='preferences'||page==='panels';
 var routineRoot=target==='studio'||target==='calendar';
 el('routineTabs').hidden=!routineRoot;
 el('simulationMode').hidden=!routineRoot||target!=='studio';
 setSelected(el('overview'),target==='studio');
 setSelected(el('weekTab'),target==='calendar');
 el('title').textContent=title||(livePage?tr('Direct'):el(target).getAttribute('data-title')||tr('Programme'));
 if(target==='preferences'||target==='androidLink'||target==='androidLocal'||target==='androidRemote')androidForm();
 if(['permissions','preferences','panels','androidRemote','pairPanel','phoneLink'].indexOf(target)>=0)updateAccess();
 if(target==='phoneLink'){previousApple='';refreshApple();}
 if(target==='editor')weekForm();
 if(target==='catalog'||target==='preferences')categoryForm();
 if(target==='preferences'||target==='appFilters'||target==='notifications')refreshFilters();
 if(target==='notifications'||target==='preferences')notificationForm();
 if(target==='bluetooth'||target==='panels'||target==='preferences'||target==='direct'||target==='studio')Panel.status();
 clearInterval(formatTimer);
 if(target==='health'||target==='healthLog'){Panel.status();Panel.diagnostics(false);}
 if(target==='formats')showFormats();
 if(target==='display')showSettings();
 if(target==='clockStyle')clockForm();
 render();
 document.querySelector('main').scrollTop=scroll||0;
 if(target==='display')checkSample();
 if(livePage||target==='studio')restorePreview();
}
function setSelected(button,active){
 button.classList.toggle('active',active);
 button.setAttribute('aria-pressed',String(active));
}
function navigate(target){
 if(window.stopCreative)stopCreative();
 // The first tab always represents the active mode.
 if(target==='direct'||target==='studio'||target==='calendar'){
   if(direct)target='direct';else if(target==='direct')target='studio';
 }
 if(scanning)Panel.cancel();
 if(target!=='studio'&&target!=='calendar')sim=false;
 page=target;stack=[];
 var tab=target==='studio'||target==='calendar'?'routine':target;
 for(var i=0;i<buttons.length;i++)setSelected(buttons[i],buttons[i].dataset.page===tab);
 showPage(target);
}
el('overview').onclick=function(){navigate('studio');};
el('weekTab').onclick=function(){navigate('calendar');};
function openPage(target,title,save){
 stack.push([route,el('title').textContent,saveForm,document.querySelector('main').scrollTop]);
 showPage(target,title,target==='holidays'?holidaysForm():save);
}
function goBack(){
 if(route==='androidRemote'&&pairingAndroid){resetRelay();androidForm();return true;}
 if(!el('welcome').hidden){el('firstBack').click();return true;}
 if(!stack.length)return false;
 showPage.apply(null,stack.pop());
 return true;
}
el('back').onclick=goBack;
Array.prototype.forEach.call(document.querySelectorAll('[data-route]'),function(button){
 button.onclick=function(){openPage(button.getAttribute('data-route'));};
});
for(var i=0;i<buttons.length;i++){
 var button=buttons[i];
 button.insertAdjacentHTML('afterbegin',icon(button.getAttribute('data-page')));
 button.onclick=function(){
   navigate(this.dataset.page==='routine'?'studio':this.dataset.page);
 };
}
var lastUpcoming='';
function upcoming(date,minute){
 var key=iso(date)+'-'+minute;
 if(key===lastUpcoming)return;
 lastUpcoming=key;
 var rows=[];
 function add(at,name,symbol){
   if(at<=minute && offset===0)return;
   rows.push('<div class="line"><i class="tile '+symbol+'">'+icon(symbol)+'</i><span><strong>'+name+'</strong>'+(offset?'<small>'+tr('Demain')+'</small>':'')+'</span><time>'+hours(at)+'</time></div>');
 }
 for(var offset=0;offset<2;offset++){
   var day=shifted(date,offset);
   var items=reminders(day);
   if(school(day)){
     var range=courses[day.getDay()];
     items.push([range[0],'Début des cours'],[range[1],'Fin des cours']);
   }
   items.sort(function(a,b){return a[0]-b[0];}).forEach(function(event){
     var mode=event[1];
     var symbols={'Météo':'sun','Lecture':'book','Nuit':'moon','Coucher':'moon'};
     add(event[0],escaped(modeName(mode)),symbols[mode]||'calendar');
   });
 }
 el('next').innerHTML=rows.slice(0,2).join('') || '<p class="note">'+tr("Rien de prévu")+'</p>';
}

// Permissions belong to the controller, independent of the selected panel.
// Checking status never opens a system dialog.
function systemGrants(){
 return JSON.parse(Planning.systemAccess());
}
function updateAccess(){
 var state=systemGrants(),alarm=state.nearby;
 var hint=tr('Autorise les appareils à proximité pour rechercher et connecter un panneau.');
 el('accessScanHelp').textContent=state.nearby?hint:tr('Android exige la localisation pour la recherche Bluetooth.');
 if(state.nearby)el('searchTips').textContent=state.scan?tr('Ferme les autres applications du bandeau.'):hint;
 el('preciseRow').hidden=!alarm;
 el('accessScan').textContent=state.scan?tr('Autorisé'):tr('Désactivé');
 el('accessExact').textContent=state.exact?tr('Autorisé'):tr('Désactivé');
 el('accessNotify').textContent=state.notifications?tr('Autorisé'):tr('Désactivé');
 el('accessSummary').textContent=(!state.connect&&fleet.length||alarm&&!state.exact&&!window.direct)?tr('Accès requis'):'';
 el('restoreAccess').hidden=state.connect||!fleet.length;
 el('peerPermission').hidden=state.connect;
 if(state.iphone)el('appleAccess').hidden=true;
 if(state.scan&&state.notifications)el('accessDetails').hidden=true;
 if(route==='androidRemote')androidForm();
}
function accessDenied(action){
 if(action==='iphone')el('appleAccess').hidden=false;
 if(action==='connect'){
   var button=el(route==='androidRemote'?'peerPermission':'restoreAccess');
   button.textContent=tr('Ouvrir les permissions');
   button.onclick=function(){Panel.permissions();};
 }
 if(action==='scan'||action==='notify')el('accessDetails').hidden=false;
}
el('permitScan').onclick=function(){Planning.requestAccess('scan');};
el('permitNotify').onclick=function(){Planning.requestAccess('notify');};
el('permitExact').onclick=function(){Planning.requestAccess('alarms');};
el('peerPermission').onclick=el('restoreAccess').onclick=function(){Planning.requestAccess('connect');};
el('appleAccess').onclick=el('accessDetails').onclick=function(){Panel.permissions();};
