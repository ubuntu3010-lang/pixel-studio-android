var storedOrder=Planning.priorityOrder();
if(storedOrder)setOrder(storedOrder.split(','));
// Upgrade existing compiled schedules once, preserving custom times and order.
if(saved && localStorage.getItem('scheduleRules')!=='28'){
 try{
   if(Planning.saveOrder(order.join(','),JSON.stringify(compilePlan().events)))localStorage.setItem('scheduleRules','28');
 }catch(error){el('rankStatus').textContent=tr(error.message);}
}
function rankRows(){
 var box=el('rankRows');
 box.textContent='';
 order.forEach(function(key,i){
   var line=document.createElement('div'),number=document.createElement('small'),name=document.createElement('span');
   line.className='rankRow';
   number.textContent=i+2;
   name.textContent=tr(key==='Horloge'?'Horloge de vacances':key);
   line.appendChild(number);
   line.appendChild(name);
   [-1,1].forEach(function(delta){
     var button=document.createElement('button');
     button.textContent=delta<0?'↑':'↓';
     button.setAttribute('aria-label',(delta<0?'↑ ':'↓ ')+name.textContent);
     button.disabled=i+delta<0||i+delta>=order.length;
     button.onclick=function(){
       var next=order.slice();
       next.splice(i,1);
       next.splice(i+delta,0,key);
       saveOrder(next);
     };
     line.appendChild(button);
   });
   box.appendChild(line);
 });
}
function saveOrder(next){
 var backup=order;
 try{
   if(!setOrder(next))throw Error(tr('Ordre incorrect.'));
   var plan=compilePlan();
   if(!Planning.saveOrder(order.join(','),JSON.stringify(plan.events)))throw Error(tr('Enregistrement impossible.'));
 }catch(error){
   order=backup;
   el('rankStatus').textContent=tr(error.message);
   return;
 }
 rankRows();
 shownWeek=lastUpcoming='';
 render();
 el('rankStatus').textContent=tr('Ordre enregistré');
}
el('defaultRanks').onclick=function(){saveOrder(defaultOrder);};
rankRows();
