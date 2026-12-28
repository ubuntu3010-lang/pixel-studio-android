var storedOrder=Planning.priorityOrder();
if(storedOrder)setOrder(storedOrder.split(','));
// Upgrade existing compiled schedules once, preserving custom times and order.
if(saved && panelStorage.getItem('scheduleRules')!=='28'){
 try{
   if(Planning.saveOrder(order.join(','),JSON.stringify(compilePlan().events)))panelStorage.setItem('scheduleRules','28');
 }catch(error){el('rankStatus').textContent=tr(error.message);}
}
var rankDrag=null;
var rankIcons={'Coucher':'bed','Météo':'weather','Emploi du temps':'calendar','Lecture':'book',
 'Personnalisé':'apps','Rappels Apple':'reminders','Notifications':'bell','Horloge':'clock'};
function rankRows(){
 var box=el('rankRows');
 box.textContent='';
 order.forEach(function(key,i){
   var line=document.createElement('div'),name=document.createElement('span'),handle=document.createElement('button');
   line.className='rankRow';
   name.textContent=tr(key==='Horloge'?'Horloge de vacances':key==='Rappels Apple'?'Rappels':key);
   var tile=document.createElement('i');
   tile.className='tile '+rankIcons[key];
   tile.innerHTML=icon(rankIcons[key]);
   line.appendChild(tile);
   line.appendChild(name);
   handle.className='rankHandle';
   handle.type='button';
   handle.setAttribute('role','slider');
   handle.setAttribute('aria-orientation','vertical');
   handle.setAttribute('aria-label',tr('Déplacer')+' · '+name.textContent);
   handle.setAttribute('aria-valuemin','2');
   handle.setAttribute('aria-valuemax',order.length+1);
   handle.setAttribute('aria-valuenow',i+2);
   handle.onkeydown=function(e){
     if(rankDrag)return;
     var target={ArrowUp:i-1,ArrowDown:i+1,Home:0,End:order.length-1}[e.key];
     if(typeof target!=='number')return;
     e.preventDefault();
     if(moveRank(i,target))box.children[target].lastChild.focus();
   };
   handle.onmousedown=function(e){if(e.button===0){e.preventDefault();startRank(i,e.clientY,false);}};
   handle.addEventListener('touchstart',function(e){
     if(e.touches.length!==1)return;
     e.preventDefault();
     startRank(i,e.touches[0].clientY,true);
   },{passive:false});
   line.appendChild(handle);
   box.appendChild(line);
 });
}
function moveRank(from,to){
 if(from===to||to<0||to>=order.length)return false;
 var next=order.slice();
 next.splice(to,0,next.splice(from,1)[0]);
 return saveOrder(next);
}
function startRank(i,y,touch){
 if(rankDrag||route!=='priority')return;
 var list=el('rankRows'),rows=Array.prototype.slice.call(list.children);
 var metrics=rows.map(function(r){var b=r.getBoundingClientRect();return {mid:b.top+b.height/2,h:b.height};});
 var main=document.querySelector('main');
 rankDrag={from:i,to:i,start:y,y:y,rows:rows,metrics:metrics,touch:touch,main:main,scroll:main.scrollTop};
 el('rankStatus').textContent='';
 rows[i].classList.add('lifted');
 rankDrag.frame=requestAnimationFrame(dragFrame);
}
function positionRank(){
 var d=rankDrag,mid=d.metrics[d.from].mid;
 var center=Math.max(d.metrics[0].mid,Math.min(d.metrics[d.rows.length-1].mid,
     mid+d.y-d.start+d.main.scrollTop-d.scroll));
 var to=d.from;
 while(to<d.rows.length-1&&center>(d.metrics[to].mid+d.metrics[to+1].mid)/2)to++;
 while(to>0&&center<(d.metrics[to-1].mid+d.metrics[to].mid)/2)to--;
 d.rows[d.from].style.transform='translateY('+(center-mid)+'px)';
 if(d.to===to)return;
 d.to=to;
 d.rows.forEach(function(row,i){
   if(i===d.from)return;
   var dir=i>d.from&&i<=to?-1:i<d.from&&i>=to?1:0;
   row.style.transform=dir?'translateY('+(dir*d.metrics[d.from].h)+'px)':'';
 });
}
function dragFrame(){
 var d=rankDrag;
 if(!d)return;
 var top=document.querySelector('header').getBoundingClientRect().bottom+24;
 var bottom=d.main.getBoundingClientRect().bottom-28;
 if(d.y<top)d.main.scrollTop-=Math.min(9,(top-d.y)/4);
 else if(d.y>bottom)d.main.scrollTop+=Math.min(9,(d.y-bottom)/4);
 positionRank();
 d.frame=requestAnimationFrame(dragFrame);
}
function finishRank(commit){
 var d=rankDrag;
 if(!d)return;
 cancelAnimationFrame(d.frame);
 if(commit)positionRank();
 rankDrag=null;
 d.rows.forEach(function(row){row.classList.remove('lifted');row.style.transform='';});
 if(commit&&route==='priority')moveRank(d.from,d.to);
}
document.addEventListener('touchmove',function(e){
 if(!rankDrag||!rankDrag.touch)return;
 if(e.touches.length!==1){finishRank(false);return;}
 if(e.cancelable)e.preventDefault();
 rankDrag.y=e.touches[0].clientY;
},{passive:false});
document.addEventListener('touchend',function(){if(rankDrag&&rankDrag.touch)finishRank(true);});
document.addEventListener('touchcancel',function(){finishRank(false);});
document.addEventListener('mousemove',function(e){if(rankDrag&&!rankDrag.touch)rankDrag.y=e.clientY;});
document.addEventListener('mouseup',function(){if(rankDrag&&!rankDrag.touch)finishRank(true);});
document.addEventListener('keydown',function(e){if(e.key==='Escape')finishRank(false);});
window.addEventListener('blur',function(){finishRank(false);});
window.addEventListener('resize',function(){finishRank(false);});
document.addEventListener('visibilitychange',function(){if(document.hidden)finishRank(false);});
function saveOrder(next){
 var backup=order;
 try{
   if(!setOrder(next))throw Error(tr('Ordre incorrect.'));
   var plan=compilePlan();
   if(!Planning.saveOrder(order.join(','),JSON.stringify(plan.events)))throw Error(tr('Enregistrement impossible.'));
 }catch(error){
   order=backup;
   el('rankStatus').textContent=tr(error.message);
   return false;
 }
 rankRows();
 shownWeek=lastUpcoming='';
 render();
 el('rankStatus').textContent=tr('Ordre enregistré');
 return true;
}
el('defaultRanks').onclick=function(){saveOrder(defaultOrder);};
rankRows();
