var remembered='',scanning=false,fleet=[],lastList='';
function defaultPanelName(d){return d[2]+' '+(d[9]||fleet.indexOf(d)+1);}
function panelLabel(d){return d[1]||defaultPanelName(d);}
function panelState(d){
 if(d[7]==='Accès requis')return tr(d[7]);
 if(!d[4])return d[7].indexOf('Panneau incompatible')===0?tr('Connexion impossible'):tr('En pause');
 if(!d[5])return d[7]==='Bluetooth désactivé'?tr('Bluetooth désactivé'):tr('Connexion…');
 return d[6]?tr('Éteint'):tr('Connecté');
}
function panelList(){
 var list=el('panelList');
 list.textContent='';
 list.hidden=!fleet.length;
 el('emptyPanels').hidden=!!fleet.length;
 el('groupNote').hidden=fleet.length<2;
 var all=fleet.length>1;
 var selected=fleet.filter(function(d){return d[0]===remembered;})[0];
 var name=selected?panelLabel(selected):'';
 el('modeLabel').textContent=tr('Mode actif')+(name?' · '+name:'');
 el('backupPanel').textContent=name;
 el('backupPanel').hidden=!name;
 el('powerTitle').textContent=name||tr('Aperçu');
 el('power').setAttribute('aria-label',el('powerTitle').textContent);
 fleet.forEach(function(d){
   var row=document.createElement('button');
   row.className='push panelRow'+(d[5]&&!d[6]?' linked':'');
   row.innerHTML='<i class="matrixBadge" aria-hidden="true"></i><span><strong></strong><small></small></span><i class="selectedPanel" aria-hidden="true"></i>';
   row.querySelector('strong').textContent=panelLabel(d);
   row.querySelector('small').textContent=tr(d[8]?'Direct':'Programme')+' · '+panelState(d)+(d[3]?' · '+d[3]:'');
   if(remembered===d[0]){
     row.querySelector('.selectedPanel').textContent=all?'✓':'';
     row.setAttribute('aria-current','true');
   }
   row.onclick=function(){
     if(remembered!==d[0]){
       Panel.selectPanel(d[0]);
       return;
     }
     openPage('bluetooth');
     showDevice(d,true);
   };
   list.appendChild(row);
 });
}
function showDevice(d,reset){
 el('model').textContent=d[2]+(d[3]?' · '+d[3]:'');
 el('radioDetail').textContent=d[5]?tr('Connecté')+(d[7].indexOf('expérimental')>=0?' ⚠':''):statusLabel(d[7]);
 el('remembered').textContent=tr('Mode actif')+' · '+tr(d[8]?'Direct':'Programme');
 el('panelDevice').classList.toggle('linked',d[5]&&!d[6]);
 el('relink').hidden=d[4];
 el('drop').hidden=!d[4];


 el('panelEnabled').checked=!d[6];
 el('panelEnabled').disabled=!d[4];
 if(reset){
   el('panelName').value=d[1];
   el('panelName').placeholder=defaultPanelName(d);
   el('saveName').hidden=true;
 }
 if(route==='bluetooth')el('title').textContent=panelLabel(d);
}
function panelEvent(event,a,b,c,service,key,label){
 if(event==='health'){showHealth(JSON.parse(a));return;}
 if(event==='fleet'){
   var reset=remembered!==b;
   remembered=b;
   fleet=JSON.parse(a);
   if(route==='panels'||route==='preferences')updateAccess();
   if(lastList!==a+'|'+b){lastList=a+'|'+b;panelList();}
   var item=fleet.filter(function(d){return d[0]===remembered;})[0];
   window.liveConnection=item?panelState(item):tr('Déconnecté');
   if(item)showDevice(item,reset);
   el('report').textContent=c;
   el('gatt').hidden=!item||!item[5]||!c;
   if(page==='direct')el('powerState').textContent=window.liveConnection;
   if(page==='studio'&&!sim)showPowerState();
   if(typeof resizePreview==='function'){
     var oldWidth=screenCols,oldHeight=screenRows;
     resizePreview();
     if(oldWidth!==screenCols||oldHeight!==screenRows){render();previewDisplay();}
   }
   return;
 }
 if(event==='added'){
   navigate('panels');return;
 }
 if(event==='device'){
   var button=el('device-'+a);
   if(!button){button=document.createElement('button');button.id='device-'+a;
     button.dataset.index=String(el('candidates').childElementCount+el('others').childElementCount+1);
   }
   var driver=Number(key);
   button.disabled=!(driver>=0);
   button.onclick=function(){
     if(button.disabled)return;
     if(!driver){Panel.connect(a,0);return;}
     el('driverLabel').textContent=label;
     el('deviceLabel').textContent=b+' · #'+button.dataset.index;
     el('confirmDriver').onclick=function(){Panel.connect(a,driver);};
     el('cancelDriver').onclick=goBack;
     openPage('confirmPanel');
   };
   button.textContent=b+' · '+c+' dBm\n'+(label||'')+' #'+button.dataset.index;
   var destination=el(button.disabled?'others':'candidates');
   if(button.parentNode!==destination)destination.appendChild(button);
   el('nearby').hidden=!el('others').childElementCount;
   return;
 }
 scanning=event==='search';
 el('scan').textContent=scanning?tr('Arrêter la recherche'):tr('Rechercher un bandeau');
 el('scanState').textContent=scanning?tr('Recherche…'):statusLabel(a);
 el('radioSettings').hidden=event!=='location'&&event!=='denied';
 el('radioSettings').textContent=event==='location'?tr('Activer la localisation'):tr('Ouvrir les permissions');
 el('radioSettings').onclick=function(){
   if(event==='location')Panel.location();else Panel.permissions();
 };
 if(scanning){
   el('candidates').textContent='';el('others').textContent='';el('nearby').hidden=true;
 }
}
el('addPanel').onclick=function(){
 el('candidates').textContent='';el('others').textContent='';el('nearby').hidden=true;
 openPage('pairPanel');Panel.search();
};
el('scan').onclick=function(){if(scanning)Panel.cancel();else Panel.search();};
el('panelName').oninput=function(){el('saveName').hidden=false;};
el('saveName').onclick=function(){
 Panel.renamePanel(remembered,el('panelName').value.trim());
 this.hidden=true;el('panelName').blur();
};
el('panelName').onkeydown=function(e){if(e.key==='Enter')el('saveName').click();};
el('panelEnabled').onchange=function(){Panel.mutePanel(remembered,!this.checked);};
el('drop').onclick=function(){Panel.setConnection(remembered,false);};
el('relink').onclick=function(){Panel.setConnection(remembered,true);};
el('forget').onclick=function(){el('confirmForget').hidden=false;this.hidden=true;};
el('cancelForget').onclick=function(){el('confirmForget').hidden=true;el('forget').hidden=false;};
el('removePanel').onclick=function(){Panel.forget(remembered);navigate('panels');};

Panel.status();
setInterval(function(){
 if(document.hidden)return;
 if(route==='healthLog')return;
 if(route==='health'){
   Panel.diagnostics(false);Panel.poll();return;
 }
 if(!(remembered||page==='panels'))return;
 if(page==='preferences'&&route!=='display')return;
 if(Panel.poll)Panel.poll();else Panel.status();
},1600);

// Examples use the native renderer with a separate canvas, even when connected.
var formatTimer;
function showFormats(){
 var rows=el('formatRows'),canvas=el('formatSample'),tabs=el('formatContent').children;
 var current,mode=0;
 function preview(){
   clearInterval(formatTimer);
   var f=current,w=f[2],h=f[3];
   var msg=[clockSeconds?'12:34:56':'12:34',tr('Au lit'),'12 - 8'][mode];
   var mask=decodeMask(Panel.example(f[0],msg),h),offset=0;
   canvas.width=w*8;canvas.height=h*8;
   canvas.style.maxWidth=h===w?'31vh':'100%';
   canvas.setAttribute('aria-label',f[1]+' · '+w+' × '+h+' · '+msg);
   Array.prototype.forEach.call(tabs,function(b,i){setSelected(b,mode===i);});
   function paintSample(){
     if(document.hidden)return;
     paintGrid(canvas,w,h);
     paintMask(canvas.getContext('2d'),mask,display.color,offset,w,h);
     offset+=display.speed;
   }
   paintSample();
   if(mask.length>w)formatTimer=setInterval(paintSample,90);
 }
 rows.textContent='';
 Array.prototype.forEach.call(tabs,function(b,i){b.onclick=function(){mode=i;preview();};});
 var initial;
 [[0x83,'iPixel',64,16],[0x85,'iPixel',64,20],[0x86,'iPixel',128,32],
  [0x100,'iDotMatrix',32,32],[0x260,'CoolLEDX',96,16],[0x82,'iPixel',32,16],
  [0x8a,'iPixel',64,32],[0x8b,'iPixel',96,32],[0x8f,'iPixel',192,32],
  [0x93,'iPixel',448,32]].forEach(function(f){
   var button=document.createElement('button');
   button.className='row';
   button.textContent=f[1]+' · '+f[2]+' × '+f[3];
   button.onclick=function(){
     Array.prototype.forEach.call(rows.children,function(b){setSelected(b,b===button);});
     current=f;preview();
     document.querySelector('main').scrollTop=0;
   };
   rows.appendChild(button);
   if(f[2]===screenCols&&f[3]===screenRows)initial=button;
 });
 (initial||rows.firstElementChild).click();
}
