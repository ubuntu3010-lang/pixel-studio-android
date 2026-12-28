var languageConfig=JSON.parse(Planning.language()),lang=languageConfig[0],words=languageConfig[2];
var languages={auto:tr('Automatique'),en:'English',zh:'简体中文',fr:'Français',de:'Deutsch',es:'Español',it:'Italiano',ja:'日本語',ko:'한국어',pt:'Português',ru:'Русский'};
function tr(key){return Object.prototype.hasOwnProperty.call(words,key)?words[key]:key;}
function translateUI(root){
 var nodes=document.createTreeWalker(root,NodeFilter.SHOW_TEXT),node;
 while((node=nodes.nextNode())){
   if(node.parentNode.tagName==='SCRIPT')continue;
   var key=node.nodeValue.trim();
   if(key)node.nodeValue=node.nodeValue.replace(key,function(){return tr(key);});
 }
 ['data-title','placeholder','aria-label'].forEach(function(attr){
   Array.prototype.forEach.call(root.querySelectorAll('['+attr+']'),function(item){
     item.setAttribute(attr,tr(item.getAttribute(attr)));
   });
 });
}
function weekday(i,style){
 return new Date(2023,0,1+i,12).toLocaleDateString(lang,{weekday:style});
}
function statusLabel(s){
 if(!s)return '';
 if(lang==='fr'||words[s])return tr(s);
 if(/^Recherche (terminée|arrêtée)/.test(s))return tr('Recherche terminée')+' · '+(s.match(/[0-9]+/)||['0'])[0];
 if(s.indexOf('Connecté · ')===0)return tr('Connecté')+' · '+s.slice('Connecté · '.length).replace(' · expérimental',' ⚠');
 if(/^(Reconnexion|Recherche du service|Préparation|Identification)/.test(s))return tr('Connexion…');
 if(/^(Visible|Bluetooth désactivé)/.test(s))return s.indexOf('Visible')===0?'Pixel Studio · 90 s':tr('Bluetooth désactivé');
 return tr('Connexion impossible')+(s.match(/[0-9]+/) ? ' · '+s.match(/[0-9]+/)[0] : '');
}
document.documentElement.lang=lang;
translateUI(document.body);
days=days.map(function(_,i){return weekday(i,'long');});
Object.keys(languages).forEach(function(code){
 var b=document.createElement('button');
 b.className='row';
 b.lang=code==='auto'?lang:code;
 b.setAttribute('aria-pressed',String(code===languageConfig[1]));
 b.textContent=languages[code]+(code===languageConfig[1]?'  ✓':'');
 b.onclick=function(){Planning.languageSet(code);};
 el('languageRows').appendChild(b);
});
el('languageValue').textContent=languages[lang];
var place=JSON.parse(Planning.location());
el('cityValue').textContent=el('city').value=place[0];
el('lat').value=place[1];el('lon').value=place[2];
el('saveCity').onclick=function(){
 function coordinate(id){
   var s=el(id).value.trim().replace(',','.');
   return s?Number(s):NaN;
 }
 var lat=coordinate('lat'),lon=coordinate('lon'),name=el('city').value.trim();
 if(!name||!(Math.abs(lat)<=90&&Math.abs(lon)<=180)||!Planning.locationSet(name,lat,lon))
   el('regionError').textContent=tr('Vérifie les coordonnées.');
};
