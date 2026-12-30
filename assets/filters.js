var lastFilters='',localFilters=!JSON.parse(Planning.appleState())[4];
var pairingAndroid=false,selectedPeer='',lastPeers=null;
function relay(){return JSON.parse(Planning.relayState());}
function peerChoices(){
 var raw=Planning.pairedPhones();
 if(raw===lastPeers)return;
 lastPeers=raw;
 var list=JSON.parse(raw),box=el('pairedPhones');
 box.textContent='';
 if(selectedPeer&&(!list||!list.some(function(row){return row[0]===selectedPeer;})))clearPeer();
 el('emptyPeers').hidden=!!(list&&list.length);
 el('emptyPeers').textContent=list?tr('Aucun Android jumelé.'):systemGrants().connect?tr('Bluetooth désactivé'):tr('Accès requis');
 (list||[]).forEach(function(row){
   var b=document.createElement('button');
   var duplicate=list.some(function(other){return row[1]===other[1]&&row[0]!==other[0];});
   b.textContent=row[1]+(duplicate?' · '+row[0].slice(-5):'');
   b.setAttribute('aria-pressed',String(selectedPeer===row[0]));
   b.onclick=function(){
     if(selectedPeer!==row[0])clearPeer();
     selectedPeer=row[0];
     Array.prototype.forEach.call(box.children,function(item){item.setAttribute('aria-pressed',String(item===b));});
     el('relayError').textContent='';
     androidForm();
   };
   box.appendChild(b);
 });
}
function relayFlags(){return (el('relayNotices').checked?1:0)|(el('relayReminders').checked?2:0);}
function androidForm(){
 var options=Planning.androidSources(),remote=relay(),active=remote[0],access=options?Planning.androidAccess():0;
 var local=options?tr(['Accès requis','Connexion…','Connecté'][access]):tr('Désactivé');
 var paused=remote[4],allowed=systemGrants().connect;
 var state=!active?tr('Déconnecté'):paused?tr('Reconnexion suspendue'):
   !allowed||(active===2&&!Planning.androidAccess())?tr('Accès requis'):remote[2]?tr('Connecté'):tr('Connexion…');
 el('localNotices').checked=!!(options&1);
 el('localReminders').checked=!!(options&2);
 el('localState').textContent=local;
 el('remoteState').textContent=state;
 el('androidStatus').textContent=active?state:local;
 el('accessState').textContent=!options?'':!access?tr('Autorise Pixel Studio dans Android.'):local;
 el('localNotices').disabled=el('localReminders').disabled=!!active;
 el('localControls').hidden=!!active;
 el('localConflict').hidden=!active;
 el('localConflict').textContent=tr('Arrête d’abord la liaison dans Autre téléphone.');
 el('accessSettings').hidden=!!active;
 if(route!=='androidRemote')return;
 el('remoteConflict').hidden=!options;
 el('remoteConflict').textContent=tr('Désactive d’abord les alertes dans Ce téléphone.');
 el('peerPermission').hidden=allowed||!!options;
 el('androidConnection').hidden=pairingAndroid;
 el('linkSetup').hidden=!!active||!!options||pairingAndroid||!allowed;
 el('androidPair').hidden=!pairingAndroid||!!options||!!active;
 el('linkActive').hidden=!active;
 el('peerName').textContent=active?remote[1]:'Android';
 el('linkStatus').textContent=state;
 if(active){
   var kinds=[];
   if(remote[3]&1)kinds.push(tr('Notifications'));
   if(remote[3]&2)kinds.push(tr('Rappels'));
   // Older versions could also share local alerts. Keep that visible and stoppable.
   if(active===2)kinds.unshift(tr('Partage actif'));
   if(!paused)kinds.push(tr('Reconnexion automatique activée'));
   el('linkDetails').textContent=kinds.join(' · ');
   el('linkHint').hidden=active!==1||paused||remote[2]||!allowed;
   el('relayPause').hidden=active!==1;
   el('relayPause').disabled=!!paused&&!allowed;
   el('relayPause').textContent=paused?tr('Reprendre la connexion'):tr('Arrêter');
 }else if(pairingAndroid&&!options){
   peerChoices();
   el('transferChoices').hidden=!selectedPeer;
   el('relayStart').disabled=!allowed||!selectedPeer||!relayFlags();
 }
}
function clearPeer(){
 selectedPeer='';
 el('relayNotices').checked=el('relayReminders').checked=false;
}
function resetRelay(){
 pairingAndroid=false;lastPeers=null;clearPeer();
 el('relayError').textContent='';
 el('pairedPhones').textContent='';
}
el('linkAndroid').onclick=function(){
 resetRelay();pairingAndroid=true;androidForm();
};
el('relayCancel').onclick=function(){resetRelay();androidForm();};
el('bluetoothSettings').onclick=function(){Planning.bluetoothSettings();};
el('relayNotices').onchange=el('relayReminders').onchange=androidForm;
el('relayStart').onclick=function(){
 if(!pairingAndroid||!selectedPeer||!relayFlags())return;
 if(Planning.linkAndroid(selectedPeer,relayFlags()))resetRelay();
 else el('relayError').textContent=tr('Connexion impossible');
 androidForm();
};
el('relayPause').onclick=function(){
 var next=!relay()[4];
 el('relayError').textContent=Planning.pauseAndroid(next)?'':tr('Enregistrement impossible.');
 androidForm();
};
el('relayStop').onclick=function(){
 if(Planning.forgetAndroid())resetRelay();
 else el('relayError').textContent=tr('Enregistrement impossible.');
 androidForm();
};
function saveAndroid(){
 var options=(el('localNotices').checked?1:0)|(el('localReminders').checked?2:0);
 var ok=Planning.androidSourcesSet(options);
 androidForm();
 if(!ok)el('accessState').textContent=tr('Enregistrement impossible.');
 else if(options)localFilters=true;
}
el('localNotices').onchange=el('localReminders').onchange=saveAndroid;
el('accessSettings').onclick=function(){Planning.androidSettings();};
function selectSource(local){
 localFilters=local;lastFilters='';el('findApp').value='';refreshFilters();
}
el('filterAndroid').onclick=function(){selectSource(true);};
el('filterApple').onclick=function(){selectSource(false);};
document.addEventListener('visibilitychange',function(){if(!document.hidden)androidForm();});
setInterval(function(){if(!document.hidden&&(route==='preferences'||route==='androidLink'||route==='androidLocal'||route==='androidRemote'))androidForm();},1500);
function filterSearch(){
 var q=el('findApp').value.trim().toLowerCase();
 var visible=0;
 Array.prototype.forEach.call(el('filterRows').children,function(row){
   row.hidden=row.textContent.toLowerCase().indexOf(q)<0;
   if(!row.hidden)visible++;
 });
 el('filterFeedback').textContent=visible||!q?'':tr('Aucune app correspondante');
}
function setFilter(key,allow){
 var saved=Planning.filterApp(localFilters&&(key==='@all'||key==='@future')?'android:'+key:key,allow);
 lastFilters='';
 refreshFilters();
 if(!saved)el('filterFeedback').textContent=tr('Enregistrement impossible. Réessaie.');
}
function refreshFilters(){
 var paired=JSON.parse(Planning.appleState())[4],local=Planning.androidSources()!==0||relay()[0]!==0;
 if(!paired)localFilters=true;
 else if(!local)localFilters=false;
 el('filterSources').hidden=!paired||!local;
 ['filterAndroid','filterApple'].forEach(function(id){
   var active=localFilters===(id==='filterAndroid');
   el(id).classList.toggle('active',active);
   el(id).setAttribute('aria-pressed',String(active));
 });
 var raw=Planning.appFilters(localFilters);
 if(raw===lastFilters)return;
 lastFilters=raw;
 var state=JSON.parse(raw),rows=state[1],box=el('filterRows');
 el('allowFuture').checked=state[0];
 var count=rows.filter(function(row){return row[2];}).length;
 el('appCount').textContent=count+' / '+rows.length;
 var names=Object.create(null);
 rows.forEach(function(row){names[row[1]]=(names[row[1]]||0)+1;});
 rows.sort(function(a,b){
   if(a[0]==='@unknown')return 1;
   if(b[0]==='@unknown')return -1;
   return a[1].localeCompare(b[1],lang);
 });
 box.textContent='';
 rows.forEach(function(row){
   var line=document.createElement('label'),name=document.createElement('span'),toggle=document.createElement('input');
   line.className='filterRow';
   name.textContent=row[0]==='com.apple.reminders'?tr('Rappels'):row[0]==='@unknown'?tr('Autres apps'):row[1];
   if(names[row[1]]>1){
     var sub=document.createElement('small');sub.textContent=row[0];name.appendChild(sub);
   }
   toggle.type='checkbox';
   toggle.checked=row[2];
   toggle.value=row[0];
   toggle.onchange=function(){setFilter(row[0],toggle.checked);};
   line.appendChild(name);line.appendChild(toggle);box.appendChild(line);
 });
 filterSearch();
}
el('findApp').oninput=filterSearch;
el('allowAll').onclick=function(){setFilter('@all',true);};
el('blockAll').onclick=function(){setFilter('@all',false);};
el('allowFuture').onchange=function(){setFilter('@future',this.checked);};

refreshFilters();
el('deferMorning').checked=Planning.deferMorning();
el('deferMorning').onchange=function(){
 var saved=Planning.setDeferMorning(this.checked);
 this.checked=Planning.deferMorning();
 el('deferFeedback').textContent=saved?tr('Choix enregistré'):tr('Enregistrement impossible');
};
var fields=['showApp','showTitle','showBody'];
function notificationForm(){
 var value=Planning.notificationFields(),labels=[],sample=[];
 fields.forEach(function(id,i){
   el(id).checked=!!(value&(1<<i));
   if(el(id).checked){
     labels.push(tr(['App','Titre','Message'][i]));
     sample.push(tr(['Messages','Camille','On se retrouve à 18 h ?'][i]));
   }
 });
 el('notifValue').textContent=labels.length===3?tr('Tout'):labels.join(' + ');
 el('noticeSample').textContent=sample.join(' · ');
 el('noticeInfo').textContent='';
}
fields.forEach(function(id){
 el(id).onchange=function(){
   var next=0;
   fields.forEach(function(key,i){if(el(key).checked)next|=1<<i;});
   var saved=next && Planning.notificationFieldsSet(next);
   notificationForm();
   if(!next)el('noticeInfo').textContent=tr('Garde au moins un champ ou désactive les apps dans Apps autorisées.');
   else if(!saved)el('noticeInfo').textContent=tr('Enregistrement impossible.');
   else {phoneLabel='';previousApple='';}
 };
});
