'use strict';
const byId=id=>document.getElementById(id);
const select=byId('lang');
let lang,tr,screens;
function showPhones(){
 if(!screens)return;
 document.querySelectorAll('iframe').forEach((el,i)=>{
  el.title=tr[31]+' · '+tr[14+2*i];
  el.srcdoc='<!doctype html><html lang="'+lang+'"><meta charset="utf-8"><link rel="stylesheet" href="site/app.css">'+screens[lang][i]+'</html>';
 });
}
function localize(){
 const query=new URL(location.href);
 const preferred=(query.searchParams.get('lang')||navigator.language||'en').split('-')[0].toLowerCase();
 lang=Object.prototype.hasOwnProperty.call(copy,preferred)?preferred:'en';
 tr=copy[lang];
 document.documentElement.lang=lang==='zh'?'zh-Hans':lang;
 document.title='Pixel Studio · '+tr[1];
 document.querySelectorAll('[data-t]').forEach(n=>n.textContent=tr[n.dataset.t]);
 select.value=lang;
 byId('code').textContent=lang.toUpperCase();
 previous='';
 showPhones();
 update();
}
select.onchange=()=>{
 const link=new URL(location.href);
 link.searchParams.set('lang',select.value);
 history.replaceState(null,'',link);
 localize();
};
window.addEventListener('popstate',localize);
const screenPanel=byId('screen'),ctx=screenPanel.getContext('2d');
const modes=[...document.querySelectorAll('[data-mode]')];
const pad=n=>String(n).padStart(2,'0');
let mode='clock', remaining=30000, end=0, scores=[0,0],previous='';
const reduced=matchMedia('(prefers-reduced-motion: reduce)');
function update(){
 if(document.hidden)return;
 const now=Date.now(),date=new Date(now);
 if(end){
   remaining=Math.max(0,end-now);
   if(!remaining)end=0;
 }
 const s=Math.ceil(remaining/1000);
 const value=mode==='clock'?pad(date.getHours())+':'+pad(date.getMinutes()):
   mode==='timer'?pad(Math.floor(s/60))+':'+pad(s%60):mode==='score'?scores.map(pad):
   mode==='weather'?'21°C':tr[9];
 const phase=mode==='timer'&&end&&s<=30&&!reduced.matches?Math.floor(now/(s>10?800:500))%2:0;
 const key=[mode,value,phase,!!end].join();
 if(previous===key)return;
 previous=key;
 byId('run').textContent=tr[end?11:10];
 byId('add').disabled=s>5969;
 screenPanel.setAttribute('aria-label',Array.isArray(value)?value.join(' – '):value);
 pixelScene(ctx,mode,value,phase);
}
modes.forEach(button=>button.onclick=()=>{
 mode=button.dataset.mode;
 const url=new URL(location.href);
 url.searchParams.set('mode',mode);
 history.replaceState(null,'',url);
 modes.forEach(b=>b.setAttribute('aria-pressed',String(b===button)));
 for(const task of ['timer','score'])byId(task).hidden=task!==mode;
 update()
});
byId('run').onclick=()=>{
 if(end){remaining=Math.max(0,end-Date.now());end=0}
 else end=Date.now()+(remaining||30000);
 update()
};
byId('add').onclick=()=>{if(end)end+=30000;else remaining+=30000;update()};
byId('zero').onclick=()=>{end=0;remaining=30000;update()};
['a','b'].forEach((id,i)=>byId(id).onclick=()=>{scores[i]=(scores[i]+1)%100;update()});
byId('clear').onclick=()=>{scores=[0,0];update()};
document.addEventListener('visibilitychange',update);
localize();
const requested=new URL(location.href).searchParams.get('mode');
const initial=modes.find(b=>b.dataset.mode===requested);
if(initial)initial.click();
setInterval(update,250);
fetch('site/screens.json').then(res=>res.json()).then(data=>{
 screens=data;
 showPhones();
}).catch(()=>document.querySelectorAll('.phone').forEach(el=>el.hidden=true));
