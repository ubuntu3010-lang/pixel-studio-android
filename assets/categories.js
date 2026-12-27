var categoryFields=[
 ['weather','Météo','Selon le jour et les vacances',480],
 ['classes','Emploi du temps','Après le bulletin les jours de cours',482],
 ['read','Lecture','15 min avant le coucher ou 22 h 30',1350],
 ['bed','Coucher','Veilles de cours, selon le réveil',1365],
 ['clock','Horloge de vacances','Après le bulletin des vacances',602],
 ['night','Horloge de nuit','Au coucher ou à 22 h 45 en vacances',1365]
];
function categoryForm(){
 var box=el('choices'),personal=el('personal');
 box.textContent=personal.textContent='';
 categoryFields.forEach(function(field){
   var key=field[0];
   listButton(box,tr(field[1]),!enabled(key)?tr('Désactivé'):fixed(key)?hours(categories[key].time):tr('Auto'),function(){
     el('catEnabled').checked=enabled(key);
     el('useFixed').checked=!!fixed(key);
     el('catTime').value=hours(atTime(key,field[3]));
     function update(){
       el('catWhen').hidden=!el('useFixed').checked;
       el('catHint').textContent=el('useFixed').checked?tr('Cette heure remplace l’horaire automatique pour les jours concernés.'):tr(field[2]);
     }
     el('useFixed').onchange=update;
     update();
     openPage('category',tr(field[1]),function(data){
       data.categories[key]={on:el('catEnabled').checked,time:el('useFixed').checked?minutes(el('catTime')):null};
     });
   });
 });
 custom.forEach(function(item,i){
   listButton(personal,item.name,item.on?hours(item.start):tr('Désactivé'),function(){customForm(i);});
 });
 personal.hidden=custom.length===0;
 el('catCount').textContent=categoryFields.filter(function(f){return enabled(f[0]);}).length+custom.filter(function(c){return c.on;}).length;
}
function customForm(index){
 editIndex=index;
 var item=custom[index]||{on:true,name:'',text:'',days:[1,2,3,4,5,6,0],start:1080,duration:2};
 el('customOn').checked=item.on;
 el('customName').value=item.name;
 el('customText').value=item.text;
 el('customTime').value=hours(item.start);
 el('customDuration').value=item.duration;
 el('deleteCustom').hidden=index<0;
 el('confirmDelete').hidden=true;
 var box=el('customDays');
 box.textContent='';
 [1,2,3,4,5,6,0].forEach(function(i){
   var button=document.createElement('button');
   button.textContent=weekday(i,'short').replace('.','').slice(0,3);
   button.value=i;
   button.setAttribute('aria-label',days[i]);
   button.setAttribute('aria-pressed',String(item.days.indexOf(i)>=0));
   button.onclick=function(){button.setAttribute('aria-pressed',String(button.getAttribute('aria-pressed')!=='true'));};
   box.appendChild(button);
 });
 openPage('customEditor',index<0?tr('Nouvelle catégorie'):tr('Ma catégorie'),function(data){
   var next={name:el('customName').value.trim(),text:el('customText').value.trim(),on:el('customOn').checked,
     start:minutes(el('customTime')),duration:Number(el('customDuration').value),days:[]};
   Array.prototype.forEach.call(box.querySelectorAll('[aria-pressed=true]'),function(button){next.days.push(Number(button.value));});
   if(!next.name||!next.text||!next.days.length)throw Error(tr('Indique un nom, un texte et au moins un jour.'));
   if(!Number.isInteger(next.duration)||next.duration<1||next.duration>180||next.start+next.duration>1440)
     throw Error(tr('Choisis une durée de 1 à 180 minutes, sans dépasser minuit.'));
   data.custom.forEach(function(other,i){
     if(index===i)return;
     if(other.name.toLowerCase()===next.name.toLowerCase())throw Error(tr('Ce nom est déjà utilisé.'));
     if(other.on && next.on && next.days.some(function(d){return other.days.indexOf(d)>=0;}) &&
         next.start<other.start+other.duration && other.start<next.start+next.duration)
       throw Error(tr('Conflit horaire')+' · '+other.name);
   });
   if(index<0)data.custom.push(next);else data.custom[index]=next;
 });
}
el('newCategory').onclick=function(){customForm(-1);};
el('deleteCustom').onclick=function(){el('confirmDelete').hidden=false;this.hidden=true;};
el('keepCustom').onclick=function(){el('deleteCustom').hidden=false;el('confirmDelete').hidden=true;};
el('removeCustom').onclick=function(){
 if(editIndex>=0)saveChanges(function(data){data.custom.splice(editIndex,1);});
};
categoryForm();
