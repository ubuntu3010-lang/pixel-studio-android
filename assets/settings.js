function applyPlan(data){
 categories=data.categories||{};
 custom=data.custom||[];
 courses=data.courses;
 lessons=data.lessons;
 breaks=data.breaks;
 wakes=data.wakes;
 holidayWake=data.holidayWake;
}
function currentPlan(){
 return {custom:custom,categories:categories,courses:courses,lessons:lessons,breaks:breaks,wakes:wakes,holidayWake:holidayWake};
}
var saved=Planning.load();
if(saved)applyPlan(JSON.parse(saved));
else lessons=lessons.map(function(rows){return rows.map(function(row){
 return row.replace(/Atelier|Projet|Design|Langues|Sciences|Dessin|Musique/g,tr).replace('9h00','09:00').replace('13h00','13:00');
});});

function minutes(field){
 if(!field.value)throw Error(tr('Complète les horaires.'));
 var parts=field.value.split(':');
 return Number(parts[0])*60+Number(parts[1]);
}
function timeField(group,label,value){
 var holder=document.createElement('label');
 holder.textContent=tr(label);
 var input=document.createElement('input');
 input.type='time';
 input.value=hours(value);
 holder.appendChild(input);
 group.appendChild(holder);
 return input;
}
function addPeriod(period){
 var row=document.createElement('fieldset');
 row.innerHTML='<label>Nom<input maxlength="60"></label><label>Premier jour de vacances<input type="date"></label><label>Reprise des cours<input type="date"></label><button>Retirer cette période</button>';
 row.querySelector('button').onclick=function(){row.remove();};
 translateUI(row);
 var inputs=row.querySelectorAll('input');
 inputs[0].value=period[2];
 inputs[1].value=period[0];
 inputs[2].value=period[1];
 el('periods').appendChild(row);
}
var editIndex=-1;
function editDay(i){
 var row=el('dayContent');
 row.innerHTML='<label class="filterRow"><span>Jour de cours</span><input type="checkbox" role="switch"></label>';
 translateUI(row);
 var enabled=row.querySelector('input');
 enabled.checked=!!courses[i];
 var wakeTime=timeField(row,'Météo du jour',wakes[i]);
 var group=document.createElement('div');
 group.className='timePair';
 row.appendChild(group);
 var range=courses[i]||[540,1020];
 var start=timeField(group,'Début des cours',range[0]);
 var end=timeField(group,'Fin des cours',range[1]);
 var subjects=document.createElement('textarea');
 subjects.rows=6;
 subjects.placeholder='09:00 '+tr('Design');
 subjects.value=lessons[i].join('\n');
 var label=document.createElement('label');
 label.textContent=tr('Matières');
 label.appendChild(subjects);
 row.appendChild(label);
 enabled.onchange=function(){group.hidden=label.hidden=!enabled.checked;};
 enabled.onchange();
 openPage('dayEditor',days[i],function(data){
   var wake=minutes(wakeTime);
   if(wake>=1200)throw Error(tr('Choisis une heure de bulletin avant 20 h.'));
   data.wakes[i]=wake;
   data.courses[i]=null;
   if(enabled.checked){
     var first=minutes(start),last=minutes(end);
     if(first<wake+2 || last<=first)throw Error(tr('Laisse deux minutes pour le bulletin et vérifie la fin des cours.'));
     data.courses[i]=[first,last];
   }
   data.lessons[i]=subjects.value.split('\n').map(function(line){return line.trim();}).filter(Boolean);
 });
}
function listButton(box,name,value,action){
 var button=document.createElement('button'),title=document.createElement('span'),detail=document.createElement('small');
 button.className='push';
 title.textContent=name;detail.textContent=value;
 button.appendChild(title);button.appendChild(detail);
 button.onclick=action;box.appendChild(button);
}
function weekForm(){
 var box=el('weekdays');
 box.textContent='';
 [1,2,3,4,5,6,0].forEach(function(i){
   var range=courses[i];
   listButton(box,days[i],range?hours(range[0])+' – '+hours(range[1]):tr('Libre'),function(){editDay(i);});
 });
}
el('add').onclick=function(){addPeriod(['','','']);};
function holidaysForm(){
 el('periods').textContent='';
 var option=categories.weather;
 var holidayHour=option&&option.holiday!=null?option.holiday:fixed('weather')?option.time:holidayWake;
 el('holidayTime').value=hours(holidayHour);
 el('holidayStatus').textContent=enabled('weather')?tr('Météo')+' · 2 min':tr('Météo')+' · '+tr('Désactivé');
 weatherChanged();
 breaks.forEach(addPeriod);
 return function(data){
   data.holidayWake=minutes(el('holidayTime'));
   if(data.categories.weather&&fixed('weather'))data.categories.weather.holiday=data.holidayWake;
   data.breaks=[];
   if(data.holidayWake>=1200)throw Error(tr('Choisis une heure de vacances avant 20 h.'));
   Array.prototype.forEach.call(el('periods').children,function(row){
     var fields=row.querySelectorAll('input');
     var name=fields[0].value.trim(),start=fields[1].value,end=fields[2].value;
     if(!name || !start || !end || start>=end)throw Error(tr('Vérifie le nom, le début et la reprise de chaque période.'));
     if(new Date(end)-new Date(start)>366*86400000)throw Error(tr('Limite chaque période à un an.'));
     data.breaks.push([start,end,name]);
   });
   data.breaks.sort(function(a,b){return a[0].localeCompare(b[0]);});
   for(var i=1;i<data.breaks.length;i++){
     if(data.breaks[i][0]<data.breaks[i-1][1])throw Error(tr('Deux périodes de vacances se chevauchent.'));
   }
 };
}
var saveForm=null;
function saveChanges(edit){
 var backup=currentPlan();
 try{
   var data=JSON.parse(JSON.stringify(backup));
   edit(data);
   applyPlan(data);
   var plan=compilePlan();
   if(!Planning.save(JSON.stringify(data),JSON.stringify(plan.events),JSON.stringify(plan.subjects)))throw Error(tr('Enregistrement impossible.'));
 }catch(error){
   applyPlan(backup);
   el('error').textContent=tr(error.message);
   el('error').scrollIntoView();
   return;
 }
 lastUpcoming=shownWeek='';
 goBack();
 el('saved').textContent=tr('Modifications enregistrées');
}
el('save').onclick=function(){if(saveForm)saveChanges(saveForm);};
