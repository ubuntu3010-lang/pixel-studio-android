var days = ['Dimanche','Lundi','Mardi','Mercredi','Jeudi','Vendredi','Samedi'];
// Fictional example. Change the timetable in the Planning tab.
var courses=[null,[540,960],[540,960],[540,960],[540,960],[540,960],null];
var lessons=[
  [],
  ['9h00 Atelier', '13h00 Projet'],
  ['9h00 Design', '13h00 Atelier'],
  ['9h00 Projet', '13h00 Langues'],
  ['9h00 Sciences', '13h00 Projet'],
  ['9h00 Dessin (A) / Musique (B)', '13h00 Atelier'],
  []
];
function hours(m){return ('0'+Math.floor(m/60)).slice(-2)+':'+('0'+m%60).slice(-2);}
var wakes=[540,450,450,450,450,450,540];
var holidayWake=540;
var breaks=[];
function iso(date){
 return date.getFullYear()+'-'+('0'+(date.getMonth()+1)).slice(-2)+'-'+('0'+date.getDate()).slice(-2);
}
function shifted(date,days){
 return new Date(date.getFullYear(),date.getMonth(),date.getDate()+days,12);
}
function vacation(date){
 var key=iso(date);
 return breaks.find(function(period){return key>=period[0] && key<period[1];});
}
function school(date){return !!courses[date.getDay()] && !vacation(date);}
var categories={},custom=[];
function customEntry(mode){
 return mode.indexOf('Perso#')===0?custom[Number(mode.slice(6))]:null;
}
function modeName(mode){
 var entry=customEntry(mode);
 return entry?entry.name:typeof tr==='function'?tr(mode):mode;
}
function customToday(item,date){return item.on && item.days.indexOf(date.getDay())>=0;}
function escaped(text){
 return String(text).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;');
}
function enabled(key){return !categories[key] || categories[key].on;}
function fixed(key,date){
 var setting=categories[key];
 return !!setting&&(setting.time!=null||!!(date&&setting.byDay&&setting.byDay[date.getDay()]!=null));
}
function atTime(key,automatic,date){
 var setting=categories[key];
 if(!setting)return automatic;
 if(date&&setting.byDay&&setting.byDay[date.getDay()]!=null)return setting.byDay[date.getDay()];
 return setting.time==null?automatic:setting.time;
}
function morning(date){
 var wake=vacation(date)?holidayWake:wakes[date.getDay()];
 if(!enabled('weather'))return wake;
 if(vacation(date)){
   var cfg=categories.weather;
   return cfg&&cfg.holiday!=null?cfg.holiday:atTime('weather',wake);
 }
 return atTime('weather',wake,date);
}
function evening(date){
 var tomorrow=shifted(date,1);
 return school(tomorrow)?atTime('bed',Math.min(1425,morning(tomorrow)+885),date):null;
}
function slots(date){
 var start=morning(date), bed=evening(date), holiday=!!vacation(date);
 var weather=enabled('weather')?start:null;
 var after=start+(weather!==null?2:0);
 var classes=school(date)&&enabled('classes')?atTime('classes',after,date):null;
 var read=enabled('read')?atTime('read',bed===null?1350:Math.max(0,bed-15),date):null;
 var night=atTime('night',bed!==null?bed:holiday?1365:1440,date)||1440;
 return {weather:weather,classes:classes,read:read,bed:enabled('bed')?bed:null,night:night,
   clock:holiday && enabled('clock')?atTime('clock',after,date):null};
}
var defaultOrder=['Coucher','Météo','Emploi du temps','Lecture','Personnalisé','Rappels Apple','Notifications','Horloge'];
var order=defaultOrder.slice();
function setOrder(next){
 if(next.length!==defaultOrder.length || !defaultOrder.every(function(k){return next.indexOf(k)>=0;}))return false;
 order=next.slice();
 return true;
}
function alertWins(mode,key){
 if(customEntry(mode))mode='Personnalisé';
 return mode==='Maison'||(order.indexOf(mode)>=0&&order.indexOf(key)>=0&&order.indexOf(key)<order.indexOf(mode));
}
function dailyMode(date,minute,returned){
 var t=slots(date), range=courses[date.getDay()];
 if(school(date) && minute>=range[0] && minute<range[1] && !returned)return 'Cours';
 var night=minute>=t.night || minute<morning(date);
 // The bedtime prompt occupies one minute at the start of the automatic night.
 if(minute===t.bed && minute===t.night && !fixed('night',date))return 'Coucher';
 if(night)return enabled('night')?'Nuit':'Éteint';
 var candidates=[];
 if(minute===t.bed)candidates.push('Coucher');
 if(t.weather!==null && minute>=t.weather && minute<t.weather+2)candidates.push('Météo');
 if(t.classes!==null && minute>=t.classes && minute<t.classes+13 && minute<range[0])candidates.push('Emploi du temps');
 if(t.read!==null && minute>=t.read && minute<t.read+15 && (t.bed===null || minute<t.bed))candidates.push('Lecture');
 if(t.clock!==null && minute>=t.clock)candidates.push('Horloge');
 var customIndex=custom.findIndex(function(item){
   return customToday(item,date)&&minute>=item.start&&minute<item.start+item.duration;
 });
 if(customIndex>=0)candidates.push('Personnalisé');
 if(candidates.length){
   var active=order.find(function(k){return candidates.indexOf(k)>=0;});
   return active==='Personnalisé'?'Perso#'+customIndex:active;
 }
 return 'Maison';
}
function transitions(date){
 var t=slots(date),points=[0,morning(date),t.night];
 function interval(start,length){
   if(start!==null)points.push(start,start+length);
 }
 custom.forEach(function(item){if(customToday(item,date))interval(item.start,item.duration);});
 interval(t.weather,2);
 interval(t.classes,13);
 interval(t.read,15);
 interval(t.bed,1);
 if(t.clock!==null)points.push(t.clock);
 if(school(date))points=points.concat(courses[date.getDay()]);
 var changes=[],last='';
 points.sort(function(a,b){return a-b;}).forEach(function(minute){
   if(minute>=1440)return;
   var mode=dailyMode(date,minute,false);
   if(mode!==last)changes.push([minute,mode]);
   last=mode;
 });
 return changes;
}
function reminders(date){
 var modes=['Météo','Emploi du temps','Lecture','Coucher','Horloge','Nuit'];
 return transitions(date).filter(function(event){return event[0]>0 && (modes.indexOf(event[1])>=0||customEntry(event[1]));});
}
function compilePlan(){
 function label(s){return typeof tr==='function'?tr(s):s;}
 var events={};
 function checked(date){
   var rows=transitions(date),t=slots(date);
   var checks={weather:'Météo',read:'Lecture',bed:'Coucher',classes:'Emploi du temps'};
   if(t.clock!==null && t.clock>=t.night)throw Error('Choisis une heure de vacances avant le passage en mode nuit.');
   if(t.classes!==null && t.classes>=courses[date.getDay()][0])throw Error(days[date.getDay()]+' · '+label('Programme l’emploi du temps avant le début des cours.'));
   if(t.read!==null && t.bed!==null && t.read>=t.bed)throw Error(days[date.getDay()]+' · '+label('Programme la lecture avant le coucher.'));
   Object.keys(checks).forEach(function(key){
     if(t[key]===null)return;
     if(dailyMode(date,t[key],false)==='Cours')throw Error(days[date.getDay()]+' · '+label('Conflit horaire')+' · '+hours(t[key])+' · '+label(checks[key]));
   });
   return rows;
 }
 var periods=breaks;
 breaks=[];
 try{
   for(var i=0;i<7;i++)events[i]=checked(new Date(2026,8,6+i));
 }finally{breaks=periods;}
 periods.forEach(function(period){
   var date=shifted(new Date(period[0]+'T12:00:00'),-1);
   while(iso(date)<period[1]){
     events[iso(date)]=checked(date);
     date=shifted(date,1);
   }
 });
 var subjects=lessons.map(function(rows,i){return courses[i]?rows.slice():[];});
 return {events:events,subjects:subjects};
}
