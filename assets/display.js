var defaults={color:'#82dfff',day:15,night:1,speed:0.8};
var display=JSON.parse(localStorage.getItem('display')||'null')||Object.assign({},defaults);
// The native routine already runs before this WebView is opened after an update.
display.night=Panel.nightLevel();
display.speed=Panel.speed()/50;
var rates=[0.4,0.5,0.8,1,1.2,1.5,1.6,2];
var sampleNight=false;
var sampleOffset=0;
var palette={'Bleu ciel':'#82dfff','Menthe':'#7affbd','Lilas':'#baa5ff','Rose':'#ff89ba','Ambre':'#ffbf57','Blanc':'#ffffff'};
function ledColor(night){
 var intensity=display[night?'night':'day']/100;
 var channels=display.color.slice(1).match(/../g).map(function(hex){
   return Math.round(parseInt(hex,16)*(0.23+0.77*intensity));
 });
 return 'rgb('+channels.join(',')+')';
}
function previewDisplay(){
 var sample=el('sample').getContext('2d');
 paint(sample,'Pixel Studio  •  '+tr('Ciel dégagé'),ledColor(sampleNight),sampleOffset);
}
function showSettings(){
 ['day','night'].forEach(function(key){
   el(key+'Level').value=display[key];
   el(key+'Value').textContent=display[key]+' %';
 });
 el('speed').textContent=display.speed.toLocaleString(lang)+' ×';
 el('slower').disabled=display.speed<=rates[0];
 el('faster').disabled=display.speed>=rates[rates.length-1];
 el('daySummary').textContent=display.day+' %';
 el('sampleMode').textContent=sampleNight?tr('Aperçu de nuit'):tr('Aperçu de jour');
 Array.prototype.forEach.call(el('colors').children,function(button){
   button.setAttribute('aria-pressed',String(button.value===display.color));
 });
 previewDisplay();
}
function syncPanel(){
 Panel.display(display.color,display.day,display.night,display.speed);
}
syncPanel();
function saveDisplay(){
 syncPanel();
 localStorage.setItem('display',JSON.stringify(display));
 showSettings();
}
Object.keys(palette).forEach(function(name){
 var button=document.createElement('button');
 button.setAttribute('aria-label',tr(name));
 button.value=palette[name];
 button.style.setProperty('--swatch',button.value);
 button.onclick=function(){display.color=button.value;saveDisplay();};
 el('colors').appendChild(button);
});
['day','night'].forEach(function(key){
 el(key+'Level').oninput=function(){
   display[key]=Number(this.value);
   sampleNight=key==='night';
   saveDisplay();
 };
});

el('slower').onclick=function(){display.speed=rates.filter(function(v){return v<display.speed;}).pop()||rates[0];saveDisplay();};
el('faster').onclick=function(){display.speed=rates.find(function(v){return v>display.speed;})||rates[rates.length-1];saveDisplay();};
el('resetDisplay').onclick=function(){
 display=Object.assign({},defaults);
 sampleNight=false;
 saveDisplay();
};
