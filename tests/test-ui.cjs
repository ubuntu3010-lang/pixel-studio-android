const {JSDOM}=require('jsdom'),assert=require('node:assert/strict'),fs=require('fs');
const read=f=>fs.readFileSync('assets/'+f,'utf8');
let languages='fr en zh ja ko es de it pt ru'.split(' ');
let reference;
for(let [n,lang] of languages.entries()){
 let words=Object.fromEntries(read('languages.txt').trim().split('\n').map(line=>line.split('|')).map(row=>[row[0],row[n]]));
 let w=new JSDOM(read('index.html'),{url:'https://example.invalid/',runScripts:'outside-only',pretendToBeVisual:true}).window;
 let errors=[],save,location;
 w.addEventListener('error',e=>errors.push(e.message));
 w.HTMLCanvasElement.prototype.getContext=function(){return this.ctx||(this.ctx={fillRect(){},drawImage(){}})};
 w.Panel={dimensions:()=>'64x16',preview:()=>'',nightLevel:()=>1,speed:()=>40,display(){},status(){}};
 w.Planning={language:()=>JSON.stringify([lang,'auto',words]),languageSet:x=>save=x,location:()=>'["Paris",48.86,2.35]',locationSet:(...a)=>location=a,load:()=>'',notificationFields:()=>1,priorityOrder:()=>'',appFilters:()=>'[true,[]]',deferMorning:()=>true,effective:m=>m,week:()=>'B',names:x=>x,appleState:()=>'[false,false,"Déconnecté","",false,0,"Notifications"]'};
 for(let s of w.document.scripts)w.eval(s.src?read(s.getAttribute('src')):s.textContent);
 const el=w.el;
 assert.equal(w.document.documentElement.lang,lang);
 assert.equal(el('languageRows').children.length,11);
 assert.equal(el('real').textContent,words['Heure réelle']);
 w.navigate('preferences');
 for(let s of w.document.querySelectorAll('[data-route]')){
   s.click();assert.equal(w.route,s.dataset.route);w.goBack();
 }
 w.openPage('languages');el('languageRows').children[2].click();assert.equal(save,'zh');w.goBack();
 w.openPage('location');el('city').value='北京';el('lat').value='39,9';el('lon').value='116.4';el('saveCity').click();assert.deepEqual(location,['北京',39.9,116.4]);w.goBack();
 w.openPage('catalog');el('choices').children[0].click();assert.equal(el('title').textContent,words['Météo']);w.goBack();
 w.customForm(-1);
 assert.equal(new Set([...el('customDays').children].map(b=>b.textContent)).size,7);
 w.navigate('calendar');w.editDay(1);assert(el('dayContent').textContent.includes(words.Matières));
 w.navigate('studio');el('demo').click();el('day').value='2027-01-04';el('day').onchange();
 for(let [m,label] of [[450,'Météo'],[451,'Météo'],[452,'Emploi du temps'],[540,'Cours'],[1320,'Lecture'],[1335,'Coucher'],[1336,'Nuit']]){
   el('slider').value=m;el('slider').oninput();assert.equal(el('status').textContent,words[label]);
 }
 let events=JSON.stringify(w.compilePlan().events);if(!reference)reference=events;assert.equal(events,reference);
 assert.deepEqual(errors,[]);console.log('OK',lang,words.Réglages,words.Météo);
 w.close();
}
