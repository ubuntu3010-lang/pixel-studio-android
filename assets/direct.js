// The Android service owns the clock and the timers. This view only reads their state.
var direct=Planning.direct(),tool='clock',lastFrame=null;
function alertLayout(){
 el('directAlerts').checked=Planning.directNotifications();
 el('directNote').hidden=!direct||el('directAlerts').checked;
}
el('directAlerts').onchange=function(){
 var saved=Planning.setDirectNotifications(this.checked);
 alertLayout();
 el('directAlertsError').textContent=saved?'':tr('Enregistrement impossible');
};
var toolIcons={
 clock:'M12 2a10 10 0 1 0 .01 0M12 6v6l4 2',
 timer:'M12 2a10 10 0 1 1-7.1 3M5 2v4H1M12 6v6l-4 3',
 stopwatch:'M12 5a8.5 8.5 0 1 0 .01 0M10 2h4M12 2v3M18 7l2-2M12 9v5',
 message:'M6 4h12q4 0 4 4v7q0 4-4 4h-8l-6 3v-4q-2-1-2-4V8q0-4 4-4M7 10h10M7 14h6',
 art:'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 17h7m-3.5-3v7',
 score:'M3 5h18v15H3zM12 5v15M7 3v4M17 3v4M6 11l1-1v5M15 10h3v2h-3v3h3'
};
var toolNames={};
function eachLive(selector,fn){Array.prototype.forEach.call(document.querySelectorAll(selector),fn);}
function selectTool(name){
 if(name!==tool&&window.stopCreative)stopCreative();
 tool=name;
 el('liveError').textContent='';
 eachLive('[data-tool]',function(b){b.setAttribute('aria-pressed',String(b.dataset.tool===name));});
 eachLive('[data-view]',function(box){box.hidden=box.dataset.view!==name;});
}
eachLive('[data-tool]',function(b){
 var name=b.dataset.tool;
 toolNames[name]=b.textContent;
 b.insertAdjacentHTML('afterbegin','<svg aria-hidden="true" viewBox="0 0 24 24"><path d="'+toolIcons[name]+'"/></svg>');
 b.onclick=function(){if(window.editingFavorites){toggleFavorite(name);return;}selectTool(name);
   if(name==='score'){
     var state=JSON.parse(Planning.live());
     if(state[6]!=='timer'&&state[6]!=='stopwatch'&&state[6]!=='score'){score(-1,0);return;}
   }
   render();};
});
function modeLayout(){
 document.body.classList.toggle('direct',direct);
 var tab=el('modeTab');
 tab.dataset.page=direct?'direct':'routine';
 tab.innerHTML=icon(tab.dataset.page);
 tab.appendChild(document.createTextNode(direct?tr('Direct'):tr('Programme')));
 setSelected(el('chooseDirect'),direct);
 setSelected(el('chooseRoutine'),!direct);
 alertLayout();
 el('directAlertsError').textContent='';
 eachLive('#showClock,#count,#measure,#lengths button,#teams button,#startScore,#resetScore,#flash',function(b){
   b.disabled=!direct;
 });
 if(window.redrawDraft)redrawDraft();
}
function switchStudio(value){
 if(route!=='preferences'||direct===value)return;
 stop();sim=false;phoneLabel=previousApple='';lastFrame=null;
 Planning.directSet(value);
 direct=Planning.direct();
 modeLayout();refreshApple();navigate('preferences');Panel.status();
}
el('chooseDirect').onclick=function(){switchStudio(true);};
el('chooseRoutine').onclick=function(){switchStudio(false);};
function sendLive(action,arg){
 if(!direct||page!=='direct')return false;
 var ok=Planning.command(action,String(arg||''));
 el('liveError').textContent=ok?'':tr('Commande indisponible');
 render();
 return ok;
}
function renderLive(){
 if(route!=='direct'||document.hidden){syncAnimation();return;}
 var state=JSON.parse(Planning.live()),name=state[0],value=state[1],running=state[2],overlay=name==='message';
 lastFrame=state;
 powerOn=Planning.powered();
 el('power').setAttribute('aria-checked',String(powerOn));
 el('power').querySelector('span').textContent=powerOn?tr('Éteindre'):tr('Allumer');
 el('powerState').textContent=window.liveConnection||tr('Déconnecté');
 el('status').textContent=state[8]||toolNames[name];
 el('status').dataset.mode=name;
 var focus=name==='timer'&&state[12]>0;
 if(focus)el('status').textContent=(state[12]%2?tr('Concentration'):tr('Pause'))+' · '+Math.ceil(state[12]/2)+'/4';
 if(name==='art'&&state[14])el('status').textContent=tr('Animation');
 el('led').getContext('2d').effect=name==='message'?(state[13]||0):0;
 if(window.updateCreative)updateCreative(state);
 var timed=name==='timer'||name==='stopwatch',done=name==='timer'&&(state[9]===undefined?value==='00:00':state[9]===0);
 el('extend').hidden=name!=='timer'||done;
 el('extend').disabled=state[10]>86369000;
 el('clock').textContent=direct&&!powerOn?tr('Éteint'):done?tr('Terminé'):timed&&!running?tr('Pause'):screenCols+' × '+screenRows;
 el('caption').textContent=overlay?value:'';
 el('runBar').hidden=!timed&&!overlay;
 el('pauseLive').hidden=overlay||done;
 el('pauseLive').textContent=running?tr('Pause'):tr('Reprendre');
 el('finishLive').textContent=overlay?tr('Retour'):tr('Arrêter');
 el('showClock').hidden=name==='clock';
 el('measure').hidden=state[6]==='stopwatch';
 el('inspector').hidden=!!window.editingFavorites||((tool==='stopwatch'&&state[6]==='stopwatch')||(tool==='clock'&&name==='clock'));
 var scoring=state[6]==='score';
 el('startScore').hidden=scoring;
 el('resetScore').hidden=el('teams').hidden=!scoring;
 el('team0').textContent=state[4];el('team1').textContent=state[5];
 draw(!direct||powerOn?value:'',ledColor(false,name==='clock',name==='timer'?state[11]:-1),name==='art'&&powerOn,name==='clock',name==='timer');
 syncAnimation();
 // A paused timer, score or drawing needs no polling. The service supplies
 // the monotonic delay until the next visible change, including overlay expiry.
 if(state[7]>0)secondsTimer=setTimeout(render,state[7]+10);
}
el('extend').onclick=function(){sendLive('extend');};
el('pauseLive').onclick=function(){sendLive('toggle');};
el('finishLive').onclick=function(){
 selectTool(tool);
 sendLive(lastFrame[0]==='message'?'dismiss':'clock');
};
el('showClock').onclick=function(){sendLive('clock');};
el('measure').onclick=function(){sendLive('stopwatch');};
function startTimer(){
 var mm=el('mm'),ss=el('ss'),total=Number(mm.value)*60+Number(ss.value);
 if(!mm.checkValidity()||!ss.checkValidity()||!Number.isInteger(total)||total<1||total>86399){
   el('liveError').textContent=tr('Durée invalide');return;
 }
 sendLive('timer',total);
}
el('count').onclick=startTimer;
function markDuration(){
 eachLive('#lengths button',function(b){
   setSelected(b,Number(el('ss').value)===0&&Number(el('mm').value)===parseInt(b.textContent,10));
 });
}
el('mm').oninput=el('ss').oninput=markDuration;
eachLive('#lengths button',function(b){
 var n=b.textContent;
 b.textContent=n+' min';
 b.onclick=function(){el('mm').value=n;el('ss').value='0';markDuration();};
});
markDuration();
el('flash').onclick=function(){
 if(!el('quickText').value.trim()){el('quickText').focus();return;}
 var style=Number(el('styles24').dataset.style||0);
 if(sendLive(style?'styled':'message',(style?String(style):'')+el('quickText').value))el('quickText').value='';
};
function score(team,delta){
 var pair=lastFrame.slice(4,6);
 if(team===-1)pair=[0,0];else pair[team]=Math.min(99,Math.max(0,pair[team]+delta));
 sendLive('score',pair.join(','));
}
[0,1].forEach(function(i){
 var team=document.createElement('div'),id=i?'B':'A';
 team.innerHTML='<strong>'+id+'</strong><output id="team'+i+'">0</output>';
 [-1,1].forEach(function(d){
   var b=document.createElement('button');b.textContent=d===1?'+':'−';
   b.setAttribute('aria-label',id+' '+b.textContent+' 1');
   b.onclick=function(){score(i,d);};team.appendChild(b);
 });
 el('teams').appendChild(team);
});
el('startScore').onclick=el('resetScore').onclick=function(){score(-1,0);};
modeLayout();
(function(state){selectTool(state[8]?state[6]:state[0]);})(JSON.parse(Planning.live()));
