const assert=require('assert').strict,fs=require('fs'),vm=require('vm');
const p={};
vm.runInNewContext(fs.readFileSync(__dirname+'/assets/planning.js','utf8'),p);
const date=s=>new Date(s+'T12:00:00');
assert.equal(p.breaks.length,0);
p.breaks=[['2026-12-20','2027-01-04','Test']];
const plan=p.compilePlan();
for(let i=0;i<365;i++){
 const d=p.shifted(date('2026-09-01'),i);
 const rows=plan.events[p.iso(d)]||plan.events[d.getDay()];
 const slot=p.slots(d);
 assert.equal(slot.bed!==null,p.school(p.shifted(d,1)));
 if(slot.bed!==null)assert(1440-slot.bed+p.morning(p.shifted(d,1))>=540);
 assert.equal(rows[0][0],0);
 let j=0;
 for(let m=0;m<1440;m++){
  if(j+1<rows.length&&m>=rows[j+1][0])j++;
  assert.equal(rows[j][1],p.dailyMode(d,m,false),p.iso(d)+' '+m);
 }
}
for(const [d,m,want] of [
 ['2026-12-24',540,'Météo'],['2026-12-24',541,'Météo'],['2026-12-24',542,'Horloge'],
 ['2027-01-03',1335,'Coucher'],['2027-01-03',1336,'Nuit'],
 ['2027-01-04',450,'Météo'],['2027-01-05',450,'Météo'],['2027-01-05',452,'Emploi du temps'],
 ['2027-01-05',540,'Cours'],['2027-01-08',1335,'Maison'],['2027-01-09',540,'Météo']]){
 assert.equal(p.dailyMode(date(d),m,false),want,d);
}
assert.equal(p.dailyMode(date('2027-01-05'),540,true),'Maison');
for(const [k,name] of Object.entries({bed:'Coucher',read:'Lecture',clock:'Horloge',night:'Nuit',weather:'Météo',classes:'Emploi du temps'})){
 p.categories={[k]:{on:false,time:null}};
 assert(!JSON.stringify(p.compilePlan().events).includes(name));
}
p.categories={news:{on:true,time:1100}};
assert.equal(p.dailyMode(date('2027-01-05'),1100,false),'Maison');
assert(!JSON.stringify(p.compilePlan()).includes('Actualité'));
assert.equal(p.defaultOrder.length,8);
assert(!plan.subjects.flat().some(row=>row.startsWith('Fin ')));
p.categories={read:{on:true,time:1400}};
assert.throws(()=>p.compilePlan(),/lecture/);
console.log('OK: 525600 minutes, calendar, wake, return, 6 toggles, legacy category ignored, conflict');

// Exercise personal overrides independently of the default year.
p.categories={weather:{on:true,time:430},read:{on:true,time:1185},bed:{on:true,time:1290}};
const custom=p.compilePlan().events;
for(const [d,m,want] of [
 ['2027-01-05',429,'Nuit'],['2027-01-05',430,'Météo'],['2027-01-05',431,'Météo'],
 ['2027-01-05',432,'Emploi du temps'],['2027-01-05',1185,'Lecture'],
 ['2027-01-05',1290,'Coucher'],['2027-01-05',1291,'Nuit'],
 ['2027-01-08',1290,'Maison'],['2027-01-10',1290,'Coucher'],
 ['2026-12-24',432,'Horloge'],['2026-12-24',1290,'Horloge']
]){
 const day=date(d),rows=custom[d]||custom[day.getDay()];
 assert.equal(rows.filter(row=>row[0]<=m).pop()[1],want,d+' '+m);
}
p.categories={weather:{on:false,time:null},news:{on:false,time:null}};
assert.equal(p.dailyMode(date('2026-12-24'),540,false),'Horloge');
p.categories={night:{on:false,time:null}};
assert.equal(p.dailyMode(date('2027-01-03'),1336,false),'Éteint');
p.categories={};
p.breaks.push(['2027-01-05','2027-01-07','Essai']);
const modified=p.compilePlan().events;
assert(!modified['2027-01-04'].some(row=>row[1]==='Coucher'));
assert(modified['2027-01-06'].some(row=>row[1]==='Coucher'));
assert.equal(p.morning(date('2027-01-05')),540);
p.breaks.pop();
assert.equal(JSON.stringify(p.compilePlan().events),JSON.stringify(plan.events));
console.log('OK: custom times, overrides, return from vacation and restoration');
const defaultRanks=Array.from(p.defaultOrder);
assert(!p.setOrder(['Notifications','Notifications']));
assert(!p.alertWins('Météo','Notifications'));
const first=key=>[key,...defaultRanks.filter(k=>k!==key)];
p.categories={classes:{on:true,time:450}};
assert.equal(p.dailyMode(date('2027-01-05'),450,false),'Météo');
assert(p.setOrder(first('Emploi du temps')));
assert.equal(p.dailyMode(date('2027-01-05'),450,false),'Emploi du temps');
assert.equal(p.compilePlan().events[2].find(r=>r[0]===450)[1],'Emploi du temps');
p.setOrder(first('Rappels Apple'));
assert(p.alertWins('Météo','Rappels Apple'));
assert(!p.alertWins('Météo','Notifications'));
p.categories={night:{on:true,time:1200},news:{on:true,time:1210},read:{on:true,time:1230},clock:{on:true,time:300}};
for(const key of defaultRanks){
 const holiday=date('2026-12-24');
 p.setOrder(first(key));
 for(const minute of [0,300,539,1200,1210,1230,1439])assert.equal(p.dailyMode(holiday,minute,false),'Nuit');
 assert.equal(p.dailyMode(holiday,1199,false),'Horloge');
 assert.equal(p.dailyMode(date('2027-01-03'),1335,false),'Nuit');
 for(const mode of ['Nuit','Cours','Éteint','Arrêt manuel','Heure seule'])assert(!p.alertWins(mode,key));
}
p.categories={};
p.setOrder(defaultRanks);
assert.equal(JSON.stringify(p.compilePlan().events),JSON.stringify(plan.events));
console.log('OK: ranking, overlaps, reset and silent modes');
const monday=date('2027-01-04');
p.custom=[{name:'Sport',text:'Gourde',on:true,start:1100,duration:7,days:[1]}];
assert.equal(p.dailyMode(monday,1100,false),'Perso#0');
assert.equal(p.dailyMode(monday,1107,false),'Maison');
assert.equal(p.modeName('Perso#0'),'Sport');
assert.equal(p.dailyMode(date('2027-01-05'),1100,false),'Maison');
assert(p.compilePlan().events[1].some(row=>row[0]===1100&&row[1]==='Perso#0'));
assert.equal(p.dailyMode(date('2026-12-28'),1101,false),'Perso#0');
p.custom[0].start=900;
assert.equal(p.dailyMode(monday,900,false),'Cours');
p.custom[0].start=450;
assert.equal(p.dailyMode(monday,450,false),'Météo');
p.custom[0].start=60;
assert.equal(p.dailyMode(monday,60,false),'Nuit');
p.custom[0].on=false;
assert.equal(JSON.stringify(p.compilePlan().events),JSON.stringify(plan.events));
console.log('OK: custom timing, vacation, overlaps, classes, night and disable');
p.categories={
 weather:{on:true,time:null,byDay:[null,null,410,null,null,null,null]},
 read:{on:true,time:null,byDay:[null,null,1245,null,null,null,null]},
 night:{on:true,time:null,byDay:[null,null,1395,null,null,null,null]}
};
const tuesday=date('2027-01-05');
assert.equal(p.slots(tuesday).weather,410);
assert.equal(p.slots(tuesday).classes,412);
assert.equal(p.slots(tuesday).read,1245);
assert.equal(p.slots(tuesday).night,1395);
assert.equal(p.slots(monday).weather,450);
assert.equal(p.slots(monday).bed,410+885);
assert.equal(p.slots(date('2026-12-29')).weather,p.holidayWake);
assert(p.compilePlan().events[2].some(r=>r[0]===410&&r[1]==='Météo'));
p.categories.weather.time=425;
p.categories.weather.holiday=614;
assert.equal(p.slots(date('2026-12-29')).weather,614);
assert.equal(p.slots(date('2026-12-29')).clock,616);
assert.equal(p.slots(monday).weather,425);
console.log('OK: weekday exceptions, holiday hours, dependent timetable and bedtime');
