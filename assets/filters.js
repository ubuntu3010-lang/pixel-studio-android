var lastFilters='';
function filterSearch(){
 var q=el('findApp').value.trim().toLowerCase();
 var visible=0;
 Array.prototype.forEach.call(el('filterRows').children,function(row){
   row.hidden=row.textContent.toLowerCase().indexOf(q)<0;
   if(!row.hidden)visible++;
 });
 el('filterFeedback').textContent=visible?'':tr('Aucune app correspondante');
}
function setFilter(key,allow){
 var saved=Planning.filterApp(key,allow);
 lastFilters='';
 refreshFilters();
 if(!saved)el('filterFeedback').textContent=tr('Enregistrement impossible. Réessaie.');
}
function refreshFilters(){
 var raw=Planning.appFilters();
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
