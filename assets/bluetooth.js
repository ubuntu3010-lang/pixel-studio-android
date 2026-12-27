var remembered='', scanning=false, connected=false;
function panelEvent(event,a,b,c,service){
 if((event==='connected'||event==='saved') && typeof resizePreview==='function'){
   var oldWidth=screenCols,oldHeight=screenRows;
   resizePreview();
   if(oldWidth!==screenCols||oldHeight!==screenRows){render();previewDisplay();}
 }
 if(event==='saved'){
   if(a===remembered)return;
   remembered=a;
   el('searchTips').hidden=!!a;
   el('remembered').textContent=a?tr('Bandeau mémorisé')+' · '+a.slice(-5):'';
   el('forget').hidden=!a;
   return;
 }
 if(event==='device'){
   var item=el('device-'+a);
   if(!item){
     item=document.createElement('button');
     item.id='device-'+a;
     item.onclick=function(){
       if(!connected)Panel.connect(a);
     };
   }
   item.textContent=b+' · '+c+' dBm\n'+a;
   var likely=a===remembered || /LED_BLE|ipixel|ACT1033/i.test(b) || service==='true';
   var destination=el(likely?'candidates':'others');
   if(item.parentNode!==destination)destination.appendChild(item);
   el('nearby').hidden=!el('others').childElementCount;
   return;
 }
 scanning=event==='search';
 connected=event==='connected'||event==='busy';
 el('relink').hidden=connected||!remembered||scanning;
 el('tryLed').hidden=event!=='connected';
 el('gatt').hidden=event!=='connected';
 el('scan').hidden=connected||!!remembered;
 el('drop').hidden=!connected;
 el('scan').textContent=scanning?tr('Arrêter la recherche'):tr('Rechercher un bandeau');
 el('radioDetail').textContent=scanning?tr('Recherche…'):statusLabel(a);
 el('radio').textContent=event==='connected'?a.replace('Connecté · ',''):scanning?tr('Recherche…'):connected?tr('Connexion…'):remembered?tr('En pause'):tr('Déconnecté');
 el('radioSettings').hidden=event!=='location' && event!=='denied';
 el('radioSettings').textContent=event==='location'?tr('Activer la localisation'):tr('Ouvrir les permissions');
 el('radioSettings').onclick=function(){
   if(event==='location')Panel.location();else Panel.permissions();
 };
 if(scanning){
   el('candidates').textContent='';
   el('others').textContent='';

   el('gatt').hidden=true;
 }
 el('candidates').hidden=connected||!!remembered;
 el('nearby').hidden=connected||!!remembered||!el('others').childElementCount;
 if(event==='connected'){
   el('report').textContent=b+'\n'+c;
   el('gatt').hidden=false;
 }
}
el('scan').onclick=function(){if(scanning)Panel.cancel();else Panel.search();};
el('drop').onclick=function(){Panel.disconnect();};
el('forget').onclick=function(){Panel.forget();};
Panel.status();

el('relink').onclick=function(){Panel.resume();};
el('tryLed').onclick=function(){Panel.test();};
setInterval(function(){
 if(!document.hidden && page==='preferences' && !scanning && (remembered||connected))Panel.status();
},1600);
