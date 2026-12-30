// Portable settings only. Never copy a raw preferences file or trust compiled events.
function portableSettings(){
 return {format:'PixelStudio',version:1,created:new Date().toISOString(),
   plan:currentPlan(),order:order.slice(),display:display,language:languageConfig[1],
   weather:JSON.parse(Planning.location()),dark:el('theme').checked,
   seconds:Planning.clockSeconds(),draft:panelStorage.getItem('draft64')||'',
   fields:Planning.notificationFields(),defer:Planning.deferMorning(),
   appleApps:JSON.parse(Planning.appFilters(false)),androidApps:JSON.parse(Planning.appFilters(true))};
}
function checkedBackup(raw){
 function check(ok){if(!ok)throw Error('Invalid settings');}
 function record(o,names){
   check(o&&typeof o==='object'&&!Array.isArray(o));
   check(Object.keys(o).sort().join(' ' )===names.split(' ').sort().join(' '));
 }
 function list(a,n){check(Array.isArray(a)&&a.length===n);}
 function number(n,min,max){check(Number.isInteger(n)&&n>=min&&n<=max);}
 function flag(v){check(typeof v==='boolean');}
 function text(s,max){check(typeof s==='string'&&s.trim()&&s.length<=max&&!/[\x00-\x1f]/.test(s));}
 function date(s){
   check(typeof s==='string'&&/^[1-9]\d{3}-\d\d-\d\d$/.test(s));
   var day=new Date(s+'T12:00:00');check(iso(day)===s);return Date.parse(s);
 }
 function apps(data,android){
   list(data,2);flag(data[0]);check(Array.isArray(data[1])&&data[1].length<=2000);
   var known=Object.create(null);
   data[1].forEach(function(row){
     list(row,3);text(row[0],300);text(row[1],512);flag(row[2]);
     check((row[0].indexOf('android:')===0)===android&&!known[row[0]]&&row[0]===row[0].toLowerCase());
     check(row[0]==='@unknown'||!/@/.test(row[0]));
     known[row[0]]=true;
   });
 }
 check(typeof raw==='string'&&raw.length<=524288);
 var b=JSON.parse(raw);
 record(b,'format version created plan order display language weather dark seconds draft fields defer appleApps androidApps');
 check(b.format==='PixelStudio'&&b.version===1&&typeof b.created==='string'&&new Date(b.created).toISOString()===b.created);
 check(typeof b.language==='string'&&Object.prototype.hasOwnProperty.call(languages,b.language));
 flag(b.dark);flag(b.seconds);flag(b.defer);number(b.fields,1,7);
 check(typeof b.draft==='string'&&(!b.draft||validDraft(b.draft)));
 list(b.weather,3);text(b.weather[0],40);
 [90,180].forEach(function(bound,i){
   var v=b.weather[i+1];
   check((typeof v==='number'||typeof v==='string'&&/^-?\d+(\.\d+)?([eE][+-]?\d+)?$/.test(v))&&Math.abs(Number(v))<=bound);
 });
 apps(b.appleApps,false);apps(b.androidApps,true);
 var d=b.display;
 record(d,'color day night speed');
 check(typeof d.color==='string'&&/^#[a-f0-9]{6}$/i.test(d.color));
 number(d.day,1,100);
 // Older backups may contain experimental brightness levels below the minimum.
 if(d.night===1/48||d.night===1/64)d.night=nightSteps[0];
 check(nightSteps.indexOf(d.night)>=0);
 check(typeof d.speed==='number'&&d.speed>=0.02&&d.speed<=2);
 var p=b.plan;
 record(p,'wakes courses lessons holidayWake categories custom breaks');
 list(p.wakes,7);list(p.courses,7);list(p.lessons,7);
 number(p.holidayWake,0,1199);
 p.wakes.forEach(function(w,i){
   number(w,0,1199);
   var range=p.courses[i],rows=p.lessons[i];
   if(range!==null){list(range,2);number(range[0],w+2,1438);number(range[1],range[0]+1,1439);}
   check(Array.isArray(rows));rows.forEach(function(row){text(row,4096);});
 });
 var until='',daysTotal=0;
 check(Array.isArray(p.breaks));
 p.breaks.forEach(function(period){
   list(period,3);text(period[2],60);
   var duration=(date(period[1])-date(period[0]))/86400000;
   check(period[0]>=until&&duration>0&&duration<=366);
   daysTotal+=duration;check(daysTotal<=3660);until=period[1];
 });
 check(p.categories&&typeof p.categories==='object'&&!Array.isArray(p.categories));
 Object.keys(p.categories).forEach(function(key){
   check(categoryFields.some(function(f){return f[0]===key;}));
   var val=p.categories[key];
   record(val,'on time'+('byDay' in val?' byDay':'')+(key==='weather'&&'holiday' in val?' holiday':''));
   flag(val.on);
   if('holiday' in val)number(val.holiday,0,1199);
   if('byDay' in val){
     list(val.byDay,7);val.byDay.forEach(function(t){if(t!==null)number(t,0,1439);});
   }
   if(val.time!==null)number(val.time,0,1439);
 });
 check(Array.isArray(p.custom)&&p.custom.length<=100);
 p.custom.forEach(function(item,i){
   record(item,'name text on days start duration');
   flag(item.on);text(item.name,36);text(item.text,160);number(item.start,0,1439);
   number(item.duration,1,Math.min(180,1440-item.start));
   check(Array.isArray(item.days)&&item.days.length>=1&&item.days.length<=7);
   item.days.forEach(function(day,j){number(day,0,6);check(item.days.indexOf(day)===j);});
   p.custom.slice(0,i).forEach(function(other){
     check(other.name.toLowerCase()!==item.name.toLowerCase());
     if(item.on&&other.on&&item.days.some(function(day){return other.days.indexOf(day)>=0;}))
       check(item.start>=other.start+other.duration||other.start>=item.start+item.duration);
   });
 });
 list(b.order,defaultOrder.length);
 var previous=currentPlan(),previousOrder=order;
 try{
   check(setOrder(b.order));applyPlan(p);
   var compiled=compilePlan();
   return {data:b,events:JSON.stringify(compiled.events),subjects:JSON.stringify(compiled.subjects)};
 }finally{applyPlan(previous);order=previousOrder;}
}
var pendingBackup=null;
function resetBackup(){
 pendingBackup=null;
 el('restorePreview').hidden=true;
 el('backupActions').hidden=false;
 el('backupStatus').textContent='';
}
function backupResult(state){
 resetBackup();
 if(state==='cancel')return;
 if(state==='saved'){el('backupStatus').textContent=tr('Sauvegarde vérifiée');return;}
 if(state==='loaded'){
   try{
     var candidate=checkedBackup(Backups.take()),b=candidate.data;
     if(route!=='backup')return;
     el('restoreDate').textContent=new Date(b.created).toLocaleString(lang);
     el('restoreCity').textContent=b.weather[0];
     el('restoreLanguage').textContent=languages[b.language];
     el('restoreDays').textContent=b.plan.courses.filter(Boolean).length+' / 7';
     el('restoreBreaks').textContent=b.plan.breaks.length;
     el('restoreCustom').textContent=b.plan.custom.length;
     el('restoreFields').textContent=['App','Titre','Message'].filter(function(k,i){return b.fields&(1<<i);}).map(tr).join(' + ');
     pendingBackup=candidate;
     el('restorePreview').hidden=false;
     el('backupActions').hidden=true;
     document.querySelector('main').scrollTop=0;
     return;
   }catch(error){el('backupStatus').textContent=tr('Fichier invalide ou incompatible.');return;}
 }
 el('backupStatus').textContent=tr('Échec de la sauvegarde ou de la restauration.');
}
el('exportFile').onclick=function(){
 resetBackup();
 try{
   var raw=JSON.stringify(portableSettings(),null,2);
   checkedBackup(raw);
   Backups.exportFile(raw);
 }catch(e){backupResult('error');}
};
el('importFile').onclick=function(){resetBackup();Backups.importFile();};
el('cancelRestore').onclick=resetBackup;
el('confirmRestore').onclick=function(){
 if(!pendingBackup||route!=='backup')return;
 var candidate=pendingBackup,b=candidate.data;
 var next={appearance:b.dark?'dark':'light',display:JSON.stringify(b.display),draft64:b.draft,scheduleRules:'28'};
 var old={};
 try{
   Object.keys(next).forEach(function(k){old[k]=panelStorage.getItem(k);panelStorage.setItem(k,next[k]);});
   if(!Backups.restore(JSON.stringify(b),candidate.events,candidate.subjects))throw Error();
 }catch(e){
   Object.keys(old).forEach(function(k){if(old[k]===null)panelStorage.removeItem(k);else panelStorage.setItem(k,old[k]);});
   backupResult('error');return;
 }
 resetBackup();
 Backups.reload();
};
