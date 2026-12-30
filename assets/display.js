var defaults={color:'#82dfff',day:15,night:0.125,speed:0.8};
var display=JSON.parse(panelStorage.getItem('display')||'null')||Object.assign({},defaults);
// The native routine already runs before this WebView is opened after an update.
display.night=Panel.nightLevel();
display.speed=Panel.speed()/50;
var rates=[0.4,0.5,0.8,1,1.2,1.5,1.6,2];
// Lower steps change RGB only. Old backups still use whole percentages.
var nightSteps=[1/32,1/16,1/8,1/4,1/2];
for(var nLevel=1;nLevel<=100;nLevel++)nightSteps.push(nLevel);
el('nightLevel').max=nightSteps.length-1;
var sampleNight=false;
var sampleOffset=0;
var palette={'Bleu ciel':'#82dfff','Menthe':'#7affbd','Lilas':'#baa5ff','Rose':'#ff89ba','Ambre':'#ffbf57','Blanc':'#ffffff'};
var clockOptions=Panel.clockOptions?JSON.parse(Panel.clockOptions()):[0,0,0];
function ledColor(night,clock,override){
 var level=display[night?'night':'day'];
 // Keep the simulated digits readable against the phone's LED grid.
 var intensity=(0.23+0.77*Math.max(level,1)/100)*Math.pow(Math.min(level,1),0.17);
 var tint=override>=0?override:clock&&clockOptions[2]?clockOptions[2]:null;
 var channels=(tint===null?display.color.slice(1):('000000'+tint.toString(16)).slice(-6)).match(/../g).map(function(hex){
   return Math.round(parseInt(hex,16)*intensity);
 });
 return 'rgb('+channels.join(',')+')';
}
var clockSeconds=Planning.clockSeconds(),sampleClock=false;
function clockText(minute,seconds){
 if(clockOptions[1])minute=(Math.floor(minute/60)%12||12)*60+minute%60;
 return hours(minute)+(clockSeconds?':'+('0'+seconds).slice(-2):'');
}
el('withSeconds').onchange=function(){
 var ok=Planning.setClockSeconds(this.checked);
 clockSeconds=Planning.clockSeconds();
 this.checked=clockSeconds;
 el('secondsError').textContent=ok?'':tr('Enregistrement impossible.');
 sampleClock=true;
 updateNightButton();
 previewDisplay();syncAnimation();
};
function previewDisplay(){
 var sample=el('sample').getContext('2d');
 var time=new Date();
 var clock=clockText(time.getHours()*60+time.getMinutes(),time.getSeconds());
 paint(sample,sampleNight||sampleClock?clock:'Pixel Studio  •  '+tr('Ciel dégagé'),ledColor(sampleNight,sampleNight||sampleClock),sampleNight||sampleClock?0:sampleOffset,false,sampleNight||sampleClock);
}
function showSettings(){
 el('faceSummary').textContent=el('fontChoices').children[clockOptions[0]].textContent+' · '+(clockOptions[1]?12:24)+' h';
 el('withSeconds').checked=clockSeconds;
 el('dayLevel').value=display.day;
 el('dayValue').textContent=display.day+' %';
 var index=nightSteps.indexOf(display.night);
 el('nightLevel').value=index;
 el('nightDown').disabled=index<=0;
 el('nightUp').disabled=index>=nightSteps.length-1;
 el('nightValue').textContent=display.night<1?'1 % ÷ '+(1/display.night):display.night+' %';
 el('nightLevel').setAttribute('aria-valuetext',el('nightValue').textContent);
 el('nightHint').hidden=display.night>=1;
 updateNightButton();
 el('speed').textContent=display.speed.toLocaleString(lang)+' ×';
 el('slower').disabled=display.speed<=rates[0];
 el('faster').disabled=display.speed>=rates[rates.length-1];
 el('daySummary').textContent=display.day+' %';
 el('sampleMode').textContent=sampleNight?tr('Aperçu de nuit'):tr('Aperçu de jour');
 Array.prototype.forEach.call(el('colors').children,function(button){
   button.setAttribute('aria-pressed',String(button.value===display.color));
 });
 previewDisplay();syncAnimation();
}
function syncPanel(){
 Panel.display(display.color,display.day,display.night,display.speed);
}
syncPanel();
function saveDisplay(){
 if(window.redrawDraft)redrawDraft();
 syncPanel();
 panelStorage.setItem('display',JSON.stringify(display));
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
   display[key]=key==='night'?nightSteps[Number(this.value)]:Number(this.value);
   sampleNight=key==='night';
   saveDisplay();
 };
});

el('slower').onclick=function(){sampleClock=sampleNight=false;display.speed=rates.filter(function(v){return v<display.speed;}).pop()||rates[0];saveDisplay();};
el('faster').onclick=function(){sampleClock=sampleNight=false;display.speed=rates.find(function(v){return v>display.speed;})||rates[rates.length-1];saveDisplay();};
el('resetDisplay').onclick=function(){
 display=Object.assign({},defaults);
 saveClockStyle([0,0,0]);
 sampleClock=sampleNight=false;
 if(!clockSeconds){el('withSeconds').checked=true;el('withSeconds').onchange();sampleClock=false;}
 saveDisplay();
};

function nightStep(delta){
 var input=el('nightLevel');
 input.value=Number(input.value)+delta;
 input.oninput();
}
el('nightDown').onclick=function(){nightStep(-1);};
el('nightUp').onclick=function(){nightStep(1);};
var nightButtonTimer=null;
function updateNightButton(){
 clearTimeout(nightButtonTimer);
 var seconds=Panel.nightTestSeconds();
 var compare=el('compareNight');
 el('compareNightRow').hidden=!clockSeconds;
 compare.disabled=!!seconds;
 if(!clockSeconds)compare.checked=false;
 el('compareNightHint').hidden=!compare.checked;
 el('nightTest').textContent=seconds?tr('Arrêter')+' · '+seconds+' s':
   compare.checked?tr('Tester la nuit · 45 s'):tr('Tester la nuit · 30 s');
 if(seconds&&route==='health')nightButtonTimer=setTimeout(updateNightButton,500);
}
el('compareNight').onchange=updateNightButton;
el('nightTest').onclick=function(){
 var start=Panel.nightTestSeconds()===0;
 el('nightFeedback').textContent='';

 Panel.nightTest(start,el('compareNight').checked);
 Panel.diagnostics(false);
 setTimeout(function(){
   updateNightButton();
   if(start&&!Panel.nightTestSeconds())el('nightFeedback').textContent=tr('Test disponible quand le bandeau connecté affiche l’heure de jour.');
 },350);
};
