'use strict';
const byId=id=>document.getElementById(id);
const select=byId('lang');
let lang,tr,screens;
function showPhones(){
 if(!screens)return;
 document.querySelectorAll('.phone iframe').forEach((el,i)=>{
  el.title=tr[31]+' · '+tr[14+2*i];
  el.srcdoc='<!doctype html><html lang="'+lang+'"><meta charset="utf-8"><link rel="stylesheet" href="site/app.css">'+screens[lang][i]+'</html>';
 });
}
// Keep older ?lang= links working and preserve the running demo when switching languages.
function localize(choice){
 const url=new URL(location.href);
 const page=url.pathname.split('/').pop().split('.')[0];
 const requested=(choice||url.searchParams.get('lang')||page||'en').split('-')[0].toLowerCase();
 const oldLanguage=lang;
 lang=Object.prototype.hasOwnProperty.call(copy,requested)?requested:'en';
 tr=copy[lang];
 if(oldLanguage!==lang){
  const current=lang==='fr'?'':lang==='zh'?'zh-Hans':lang;
  const subtitles=byId('film').textTracks;
  for(let i=0;i<subtitles.length;i++){
   subtitles[i].mode=subtitles[i].language===current?'showing':'disabled';
  }
 }
 const address=new URL(lang==='en'?'./':lang+'.html',url);
 url.pathname=address.pathname;
 url.searchParams.delete('lang');
 if(url.href!==location.href)history.replaceState(null,'',url);
 document.documentElement.lang=lang==='zh'?'zh-Hans':lang;
 document.title=tr[34];
 document.querySelector('meta[name=description]').content=tr[35];
 document.querySelector('link[rel=canonical]').href=address.href;
 document.querySelector('meta[property="og:url"]').content=address.href;
 document.querySelector('meta[property="og:title"]').content=tr[34];
 document.querySelector('meta[property="og:description"]').content=tr[35];
 const structured=document.querySelector('script[type="application/ld+json"]');
 const app=JSON.parse(structured.textContent);
 app.url=address.href;
 app.description=tr[35];
 structured.textContent=JSON.stringify(app);
 document.querySelectorAll('.languages a').forEach(a=>{
  if(a.lang===document.documentElement.lang)a.setAttribute('aria-current','page');
  else a.removeAttribute('aria-current');
 });
 document.querySelectorAll('[data-t]').forEach(n=>n.textContent=tr[n.dataset.t]);
 const compare=lang==='en'?'compare.html':'compare-'+lang+'.html';
 document.querySelectorAll('.compare-link').forEach(a=>a.href=compare);
 for(const id of ['form-link','open-form']){
  const formUrl=new URL(byId(id).href);
  formUrl.searchParams.set('hl',lang==='zh'?'zh-CN':lang);
  byId(id).href=formUrl;
 }
 // Keep an open form alive during locale changes so unsent text survives.
 byId('response').title=tr[26];
 select.value=lang;
 byId('code').textContent=lang.toUpperCase();
 previous='';
 showPhones();
 update();
}
byId('open-form').onclick=e=>{
 if(e.ctrlKey||e.shiftKey||e.metaKey||e.altKey||e.button!==0)return;
 e.preventDefault();
 const frame=byId('response'),url=new URL(e.currentTarget.href);
 url.searchParams.set('embedded','true');
 frame.src=url.href;
 byId('response-box').hidden=false;
 e.currentTarget.setAttribute('aria-expanded','true');
 e.currentTarget.hidden=true;
 byId('tips').scrollIntoView({block:'start'});
 frame.focus({preventScroll:true});
};
select.onchange=()=>localize(select.value);
document.querySelectorAll('.languages a').forEach(a=>a.onclick=e=>{
 if(e.ctrlKey||e.shiftKey||e.metaKey||e.altKey||e.button!==0)return;
 e.preventDefault();
 localize(a.lang);
});
window.addEventListener('popstate',()=>localize());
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
