// The Android service owns the clock and the timers. This view only reads their state.
var direct=Planning.direct(),tool='clock',lastFrame=null,pendingLive=null;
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
 tool=name;
 el('liveError').textContent='';
 pendingLive=null;
 var dialog=el('replaceLive');
 if(dialog.open)dialog.close();
 dialog.hidden=true;
 eachLive('[data-tool]',function(b){b.setAttribute('aria-pressed',String(b.dataset.tool===name));});
 eachLive('[data-view]',function(box){box.hidden=box.dataset.view!==name;});
}
eachLive('[data-tool]',function(b){
 var name=b.dataset.tool;
 toolNames[name]=b.textContent;
 b.insertAdjacentHTML('afterbegin','<svg aria-hidden="true" viewBox="0 0 24 24"><path d="'+toolIcons[name]+'"/></svg>');
 b.onclick=function(){selectTool(name);render();};
});
function modeLayout(){
 document.body.classList.toggle('direct',direct);
 var tab=el('modeTab');
 tab.dataset.page=direct?'direct':'routine';
 tab.innerHTML=icon(tab.dataset.page);
 tab.appendChild(document.createTextNode(direct?tr('Direct'):tr('Programme')));
 setSelected(el('chooseDirect'),direct);
 setSelected(el('chooseRoutine'),!direct);
 el('directNote').hidden=!direct;
 if(direct)sampleNight=false;
 el('phoneSettings').hidden=el('contentHeading').hidden=el('routineSettings').hidden=el('nightSettings').hidden=direct;
 eachLive('#showClock,#count,#measure,#lengths button,#teams button,#resetScore,#flash',function(b){
   b.disabled=!direct;
 });
 if(window.redrawDraft)redrawDraft();
}
function replaceLive(next){
 lastFrame=JSON.parse(Planning.live());
 if(lastFrame&&(lastFrame[6]==='timer'||lastFrame[6]==='stopwatch')&&(lastFrame[6]!=='timer'||lastFrame[1]!=='00:00')){
   pendingLive=next;
   var dialog=el('replaceLive');
   dialog.hidden=false;
   if(dialog.showModal)dialog.showModal();
   el('keepLive').focus();
 }else next();
}
el('keepLive').onclick=function(){selectTool(tool);render();};
el('endLive').onclick=function(){var action=pendingLive;selectTool(tool);if(action)action();};
el('replaceLive').oncancel=function(e){e.preventDefault();el('keepLive').click();};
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
 if(page!=='direct'||document.hidden)return;
 var state=JSON.parse(Planning.live()),name=state[0],value=state[1],running=state[2],overlay=name==='message';
 lastFrame=state;
 powerOn=Planning.powered();
 el('power').setAttribute('aria-checked',String(powerOn));
 el('power').querySelector('span').textContent=powerOn?tr('Éteindre'):tr('Allumer');
 el('powerState').textContent=window.liveConnection||tr('Déconnecté');
 el('status').textContent=toolNames[name];
 el('status').dataset.mode=name;
 var timed=name==='timer'||name==='stopwatch',done=name==='timer'&&value==='00:00';
 el('clock').textContent=direct&&!powerOn?tr('Éteint'):done?tr('Terminé'):timed&&!running?tr('Pause'):screenCols+' × '+screenRows;
 el('caption').textContent=overlay?value:'';
 el('runBar').hidden=!timed&&!overlay;
 el('pauseLive').hidden=overlay||done;
 el('pauseLive').textContent=running?tr('Pause'):tr('Reprendre');
 el('finishLive').textContent=overlay?tr('Retour'):tr('Arrêter');
 el('showClock').hidden=name==='clock';
 el('measure').hidden=state[6]==='stopwatch';
 el('inspector').hidden=!pendingLive&&((tool==='stopwatch'&&state[6]==='stopwatch')||(tool==='clock'&&name==='clock'));
 el('team0').textContent=state[4];el('team1').textContent=state[5];
 draw(!direct||powerOn?value:'',ledColor(false),name==='art'&&powerOn);
 syncAnimation();
 // A paused timer, score or drawing needs no polling. The service supplies
 // the monotonic delay until the next visible change, including overlay expiry.
 if(state[7]>0)secondsTimer=setTimeout(render,state[7]+10);
}
el('pauseLive').onclick=function(){sendLive('toggle');};
el('finishLive').onclick=function(){
 selectTool(tool);
 sendLive(lastFrame[0]==='message'?'dismiss':'clock');
};
el('showClock').onclick=function(){replaceLive(function(){sendLive('clock');});};
el('measure').onclick=function(){replaceLive(function(){sendLive('stopwatch');});};
function startTimer(){
 var mm=el('mm'),ss=el('ss'),total=Number(mm.value)*60+Number(ss.value);
 if(!mm.checkValidity()||!ss.checkValidity()||!Number.isInteger(total)||total<1||total>86399){
   el('liveError').textContent=tr('Durée invalide');return;
 }
 replaceLive(function(){sendLive('timer',total);});
}
el('count').onclick=startTimer;
eachLive('#lengths button',function(b){
 var n=b.textContent;
 b.textContent=n+' min';
 b.onclick=function(){el('mm').value=n;el('ss').value='0';startTimer();};
});
el('flash').onclick=function(){
 if(!el('quickText').value.trim()){el('quickText').focus();return;}
 if(sendLive('message',el('quickText').value))el('quickText').value='';
};
function score(team,delta){
 var pair=lastFrame.slice(4,6);
 if(team===-1)pair=[0,0];else pair[team]=Math.min(99,Math.max(0,pair[team]+delta));
 replaceLive(function(){sendLive('score',pair.join(','));});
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
el('resetScore').onclick=function(){score(-1,0);};
modeLayout();
selectTool(JSON.parse(Planning.live())[0]);
