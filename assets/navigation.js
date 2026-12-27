var paths={
 globe:'M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0M2 12h20M12 2q-9 10 0 20q9-10 0-20',
 bell:'M4 17h16l-2-3V9a6 6 0 0 0-12 0v5z M10 20q2 3 4 0M12 2v1',
 phone:'M7 2h10q2 0 2 2v16q0 2-2 2H7q-2 0-2-2V4q0-2 2-2M10 19h4',
 rank:'M4 5h16M4 12h12M4 19h8',
 apps:'M4 4h6v6H4z M14 4h6v6h-6z M4 14h6v6H4z M14 14h6v6h-6z',
 ble:'M5 6l14 11-7 5V2l7 5L5 18',
 led:'M12 2v2m0 16v2M2 12h2m16 0h2M5 5l1 1m12 12 1 1M5 19l1-1M18 6l1-1M7 12a5 5 0 1 0 10 0a5 5 0 1 0-10 0',
 studio:'M3 5h18v13H3z M8 21h8 M7 10h1m3 0h1m3 0h1M7 14h1m3 0h1m3 0h1',
 calendar:'M5 5h14q2 0 2 2v12q0 2-2 2H5q-2 0-2-2V7q0-2 2-2z M7 3v4m10-4v4M3 10h18M7 14h2m4 0h3m-9 3h2',
 preferences:'M3 6h5m5 0h8M3 12h11m5 0h2M3 18h3m5 0h10M8 6a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0M14 12a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0M6 18a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0-5 0',
 moon:'M20 15A9 9 0 0 1 9 4a9 9 0 1 0 11 11Z',
 sun:'M7 12a5 5 0 1 0 10 0a5 5 0 1 0-10 0M12 2v2m0 16v2M2 12h2m16 0h2M5 5l1 1m12 12 1 1M5 19l1-1M18 6l1-1',
 book:'M12 6Q7 3 2 5v14q5-2 10 1 5-3 10-1V5q-5-2-10 1v14'
};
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
var buttons=document.querySelectorAll('nav button');
var page='studio',route='',stack=[];
function showPage(target,title,save,scroll){
 route=target;
 stop();
 el('saved').textContent=el('error').textContent='';
 saveForm=save||null;
 el('formActions').hidden=!saveForm;
 el('studio').hidden=target!=='studio';
 Array.prototype.forEach.call(document.querySelectorAll('.screen'),function(screen){screen.hidden=screen.id!==target;});
 el('back').hidden=!stack.length;
 document.querySelector('header').classList.toggle('sub',!!stack.length);
 el('subtitle').hidden=!!stack.length||page==='preferences';
 el('title').textContent=title||el(target).getAttribute('data-title')||'Pixel Studio';
 if(target==='editor')weekForm();
 if(target==='catalog'||target==='preferences')categoryForm();
 if(target==='preferences'||target==='appFilters'||target==='notifications')refreshFilters();
 if(target==='notifications'||target==='preferences')notificationForm();
 if(target==='bluetooth')Panel.status();
 if(target==='display')showSettings();
 render();
 document.querySelector('main').scrollTop=scroll||0;
 if(target==='display')checkSample();
}
function navigate(target){
 page=target;stack=[];
 for(var i=0;i<buttons.length;i++){
   var active=buttons[i].getAttribute('data-page')===target;
   buttons[i].className=active?'active':'';
   buttons[i].setAttribute('aria-pressed',String(active));
 }
 showPage(target);
}
function openPage(target,title,save){
 stack.push([route,el('title').textContent,saveForm,document.querySelector('main').scrollTop]);
 showPage(target,title,target==='holidays'?holidaysForm():save);
}
function goBack(){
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
 button.onclick=function(){navigate(this.getAttribute('data-page'));};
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
