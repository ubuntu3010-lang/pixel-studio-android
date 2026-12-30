// Only explicit creations enter the local library. Never copy a live alert or LED frame.
function savedList(key){
 try{var rows=JSON.parse(panelStorage.getItem(key)||'[]');return Array.isArray(rows)?rows:[];}
 catch(error){return [];}
}
function storeList(key,rows){
 try{panelStorage.setItem(key,JSON.stringify(rows));return true;}
 catch(error){return false;}
}
var library=savedList('library22'),libraryKind='message',creation=null;
function saveCreation(kind){
 var data=kind==='art'?draftValue():el('quickText').value.trim();
 if(!data||(kind==='art'&&!validDraft(data))){el('quickText').focus();return;}
 creation={type:kind,data:data};
 el('itemName').value=kind==='message'?data.slice(0,40):tr('Dessin')+' '+(library.length+1);
 el('itemSample').textContent=kind==='art'?el('artSize').textContent:data;
 el('storeFeedback').textContent='';
 openPage('saveItem');
}
el('saveArt').onclick=function(){saveCreation('art');};
el('saveMessage').onclick=function(){saveCreation('message');};
el('storeItem').onclick=function(){
 var name=el('itemName').value.trim();
 if(!creation||!name){el('itemName').focus();return;}
 creation.name=name;
 var next=[creation].concat(library);
 if(!storeList('library22',next)){el('storeFeedback').textContent=tr('Enregistrement impossible');return;}
 library=next;creation=null;goBack();
 el('saved').textContent=tr('Choix enregistré');
};
function libraryForm(kind){
 libraryKind=kind;
 setSelected(el('libArt'),kind==='art');setSelected(el('libMessages'),kind==='message');
 var box=el('items');
 box.textContent=el('libraryFeedback').textContent='';
 library.forEach(function(entry,index){
   if(!entry||entry.type!==kind||typeof entry.data!=='string')return;
   var art=entry.type==='art';
   if(art&&!validDraft(entry.data))return;
   var row=document.createElement('div'),load=document.createElement('button');
   row.className='line';load.className='loadItem';
   var label=document.createElement('strong');label.textContent=entry.name;
   load.appendChild(label);
   if(art){
     var preview=document.createElement('canvas'),s=entry.data.split(':'),dims=s.length===2?s[0].split('x'):[64,16],bits=s.pop();
     preview.width=Number(dims[0]);preview.height=Number(dims[1]);
     var ctx=preview.getContext('2d');ctx.fillStyle=display.color;
     for(var i=0;i<bits.length;i++)if(bits[i]==='1')ctx.fillRect(i%preview.width,Math.floor(i/preview.width),1,1);
     load.appendChild(preview);
   }else if(entry.data!==entry.name){
     var text=document.createElement('small');text.textContent=entry.data;load.appendChild(text);
   }
   load.onclick=function(){
     if(art&&!openDrawing(entry.data)){el('libraryFeedback').textContent=tr('Commande indisponible');return;}
     if(!art)el('quickText').value=entry.data;
     selectTool(kind);goBack();
   };
   var remove=document.createElement('button'),cancel=document.createElement('button');
   remove.className='danger';remove.textContent=tr('Supprimer');cancel.textContent=tr('Annuler');cancel.hidden=true;
   cancel.onclick=function(){cancel.hidden=true;load.hidden=false;};
   remove.onclick=function(){
     if(cancel.hidden){cancel.hidden=false;load.hidden=true;return;}
     var next=library.slice();next.splice(index,1);
     if(!storeList('library22',next)){el('libraryFeedback').textContent=tr('Enregistrement impossible');return;}
     library=next;libraryForm(kind);
   };
   row.appendChild(load);row.appendChild(cancel);row.appendChild(remove);box.appendChild(row);
 });
 box.hidden=!box.children.length;el('libraryEmpty').hidden=!box.hidden;
}
el('libMessages').onclick=function(){libraryForm('message');};
el('libArt').onclick=function(){libraryForm('art');};
el('libraryOpen').onclick=function(){
 libraryForm(tool==='art'||tool==='message'?tool:libraryKind);
 openPage('library');
};
var favorites=savedList('favorites22').filter(function(k,i,a){
 return Object.prototype.hasOwnProperty.call(toolNames,k)&&a.indexOf(k)===i;
}),editingFavorites=false;
function favoriteLayout(){
 var buttons=el('tools'),keys=Object.keys(toolNames);
 favorites.concat(keys.filter(function(k){return favorites.indexOf(k)<0;})).forEach(function(key){
   var b=buttons.querySelector('[data-tool="'+key+'"]'),pinned=favorites.indexOf(key)>=0;
   b.classList.toggle('pinned',pinned);
   b.setAttribute('aria-pressed',String(editingFavorites?pinned:tool===key));
   b.setAttribute('aria-label',toolNames[key]+(pinned?' · '+tr('Favoris'):''));
   buttons.appendChild(b);
 });
 el('favoriteHelp').hidden=!editingFavorites;
 el('libraryOpen').disabled=editingFavorites;
 el('favoriteEdit').textContent=tr(editingFavorites?'Terminé':'Favoris');
 el('favoriteEdit').setAttribute('aria-pressed',String(editingFavorites));
}
function toggleFavorite(name){
 var next=favorites.slice(),i=next.indexOf(name);
 if(i<0)next.push(name);else next.splice(i,1);
 if(storeList('favorites22',next))favorites=next;
 else el('favoriteHelp').textContent=tr('Enregistrement impossible');
 favoriteLayout();
}
el('favoriteEdit').onclick=function(){
 editingFavorites=!editingFavorites;favoriteLayout();render();
};
favoriteLayout();

function signalForm(){
 var value=Planning.timerSignal?Planning.timerSignal():'00:00';
 el('signalValue').textContent=value;
 el('signalText').value=value;el('signalError').textContent='';
}
signalForm();
el('signalChoice').onclick=function(){signalForm();openPage('signal');};
el('zeroSignal').onclick=function(){el('signalText').value='00:00';};
el('endSignal').onclick=function(){el('signalText').value=tr('Terminé');};
el('saveSignal').onclick=function(){
 var value=el('signalText').value.trim();
 if(!value||!Planning.timerSignalSet(value)){el('signalError').textContent=tr('Enregistrement impossible');return;}
 signalForm();goBack();
};

function clockForm(){
 Array.prototype.forEach.call(el('hourChoices').children,function(b,i){setSelected(b,i===clockOptions[1]);});
 Array.prototype.forEach.call(el('fontChoices').children,function(b,i){setSelected(b,i===clockOptions[0]);});
 el('inheritTint').checked=!clockOptions[2];
 el('clockColors').hidden=!clockOptions[2];
 eachLive('#clockColors button',function(b){b.setAttribute('aria-pressed',String(Number(b.value)===clockOptions[2]));});
 var date=new Date(),time=clockText(date.getHours()*60+date.getMinutes(),date.getSeconds());
 el('clockSample').setAttribute('aria-label',time);
 paint(el('clockSample').getContext('2d'),time,ledColor(false,true),0,false,true);
}
function saveClockStyle(next){
 var ok=Panel.setClockOptions(next[0],next[1],next[2]);
 if(ok)clockOptions=next;
 el('styleError').textContent=ok?'':tr('Enregistrement impossible');
 clockForm();
}
function updateStyle(index,value){
 var next=clockOptions.slice();next[index]=value;saveClockStyle(next);
}
['fontChoices','hourChoices'].forEach(function(id,index){
 Array.prototype.forEach.call(el(id).children,function(b,i){b.onclick=function(){updateStyle(index,i);};});
});
Object.keys(palette).forEach(function(name){
 var b=document.createElement('button');
 b.setAttribute('aria-label',tr(name));b.style.setProperty('--swatch',palette[name]);
 b.value=parseInt(palette[name].slice(1),16);
 b.onclick=function(){updateStyle(2,Number(b.value));};
 el('clockColors').appendChild(b);
});
el('inheritTint').onchange=function(){updateStyle(2,this.checked?0:parseInt(display.color.slice(1),16));};

// Step one survives the language change, which recreates the WebView.
function welcomeStep(step){
 el('welcome').hidden=!step;
 document.querySelector('main').hidden=document.querySelector('nav').hidden=!!step;
 if(!step){localStorage.removeItem('firstSteps');render();return;}
 clearTimeout(secondsTimer);syncAnimation();
 localStorage.setItem('firstSteps',String(step));
 el('welcomeIndex').textContent=step+' / 3';
 el('welcomeTitle').textContent=tr(['','Langue','Mode actif','Panneau LED'][step]);
 el('firstBack').hidden=step===1;
 ['welcomeLanguage','welcomeMode','welcomePanel'].forEach(function(k,i){el(k).hidden=step!==i+1;});
 el('welcome').scrollTop=0;
}
function startGuide(){
 Object.keys(languages).forEach(function(code){
   var b=document.createElement('button');b.className='push';b.textContent=languages[code];b.lang=code==='auto'?lang:code;
   b.onclick=function(){
     welcomeStep(2);
     if(code!==languageConfig[1]&&!Planning.languageSet(code))welcomeStep(1);
   };
   el('firstLanguages').appendChild(b);
 });
 el('firstDirect').onclick=el('firstRoutine').onclick=function(){
   var next=this.id==='firstDirect';
   if(direct!==next)Planning.directSet(next);
   direct=Planning.direct();modeLayout();navigate(direct?'direct':'studio');welcomeStep(3);
 };
 el('firstScan').onclick=function(){welcomeStep(0);navigate('panels');el('addPanel').click();};
 el('firstPreview').onclick=function(){welcomeStep(0);navigate(direct?'direct':'studio');};
 el('firstBack').onclick=function(){welcomeStep(Number(localStorage.getItem('firstSteps'))-1);};
 welcomeStep(Number(localStorage.getItem('firstSteps')));
}
if(/^[123]$/.test(localStorage.getItem('firstSteps')||''))startGuide();
