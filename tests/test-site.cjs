const {JSDOM}=require('jsdom'),assert=require('node:assert/strict'),fs=require('fs');
const read=f=>fs.readFileSync('docs/'+f,'utf8');
const base='https://ubuntu3010-lang.github.io/pixel-studio-android/';
const langs='en fr zh es de it pt ja ko ru'.split(' ');
const code=l=>l==='zh'?'zh-Hans':l;
const path=l=>l==='en'?'':l+'.html';
const sitemap=new JSDOM(read('sitemap.xml'),{contentType:'text/xml'}).window.document;
assert.deepEqual([...sitemap.querySelectorAll('loc')].map(e=>e.textContent),langs.flatMap(l=>[base+path(l),base+(l==='en'?'compare.html':'compare-'+l+'.html')]));
const titles=new Set(),descs=new Set();
(async()=>{
for (const l of langs){
 const html=read(path(l)||'index.html');
 const url=base+path(l);
 const {window:w}=new JSDOM(html,{url,runScripts:'outside-only',pretendToBeVisual:true});
 const doc=w.document,q=s=>doc.querySelector(s),all=s=>[...doc.querySelectorAll(s)];
 assert.equal(doc.documentElement.lang,code(l));assert(doc.title.includes('iPixel Color'));titles.add(doc.title);
 assert(q('meta[name=description]').content.includes('ACT1033'));descs.add(q('meta[name=description]').content);
 assert.equal(q('[rel=canonical]').href,url);
 assert.equal(q('meta[property="og:url"]').content,url);
 assert.equal(all('[rel=alternate]').length,11);
 assert.equal(all('h1').length,1);assert.equal(all('details').length,3);
 assert.equal(all('[data-t]').filter(e=>!e.textContent.trim()).length,0);
 assert.equal(q('#lang').value,l);
 assert.equal(all("#gifs a[download]").length,4);assert(q("#gifs .gif-steps").textContent.includes("→"));
 assert.equal(q('.languages [aria-current]').href,url);
 for(const other of langs){
  assert.equal(q('link[hreflang="'+code(other)+'"]').href,base+path(other));
  assert.equal(q('a[hreflang="'+code(other)+'"]').href,base+path(other));
 }
 assert.equal(q('link[hreflang=x-default]').href,base);
 const ld=JSON.parse(q('[type="application/ld+json"]').textContent);
 assert.equal(ld.url,url);assert.equal(ld.offers.price,'0');
 assert.equal(ld.downloadUrl,q('.hero a.cta').href);
 assert(ld.downloadUrl.endsWith('PixelStudio-1.0-alpha.25.apk'));
 assert(q('a[href$="bug.yml"]')&&q('a[href$="idea.yml"]'));
 for (const e of all('[src],link[href],a[href]')){
  let link=e.src||e.href;if(!link||!link.startsWith(base))continue;
  const u=new URL(link);
  assert(fs.existsSync('docs/'+u.pathname.slice(new URL(base).pathname.length)),link);
  if(u.hash)assert(q(u.hash),u.hash);
 }
 const cmp=base+(l==='en'?'compare.html':'compare-'+l+'.html');
 const otherDoc=new JSDOM(read(cmp.slice(base.length)),{url:cmp}).window.document;
 assert.equal(otherDoc.querySelector('link[rel=canonical]').href,cmp);
 assert.equal(otherDoc.querySelectorAll('.pair').length,4);
 assert.equal(otherDoc.querySelectorAll('link[hreflang]').length,11);
 assert.equal(otherDoc.querySelector('h1').textContent,q('.compare-feature span').textContent);
 assert.equal(q('#response').getAttribute('src'),null);
 for(const a of otherDoc.querySelectorAll('a[href]')){
    if(a.href.startsWith(base)){
     const u=new URL(a.href);
     assert(fs.existsSync('docs/'+u.pathname.slice(new URL(base).pathname.length)));
     if(u.hash)assert(otherDoc.querySelector(u.hash)||q(u.hash),u.hash);
    }
 }
 const film=q('#film');
 assert(film&&!film.autoplay&&!film.muted&&film.getAttribute('preload')==='none');
 assert.equal(q('.watch').hash,'#video');
 assert(q('#video').contains(film));
 assert(film.poster.endsWith('/site/film.jpg'));
 assert(film.querySelector('source').src.endsWith('/site/pixel-studio.mp4'));
 const tracks=all('#film track');
 assert.equal(tracks.length,10);
 assert.deepEqual(tracks.map(el=>el.srclang),langs.map(code));
 assert.deepEqual(tracks.filter(el=>el.hasAttribute('default')).map(el=>el.srclang),l==='fr'?[]:[code(l)]);
 for(const tag of tracks){
   let file=read(tag.getAttribute('src')),cues=file.trim().split(/\n\n/);
   assert.equal(cues.shift(),'WEBVTT');assert.equal(cues.length,8);
   let time='00:00.000';
   for(const cue of cues){
     let [when,...words]=cue.split('\n'),[a,b]=when.split(' --> ');
     assert.equal(a,time);assert(b>a);assert(words.join('').trim());time=b;
   }
   assert.equal(time,'00:30.000');
 }
 const list=tracks.map(t=>({language:t.srclang,mode:'disabled'}));
 Object.defineProperty(film,'textTracks',{value:list});
 const errors=[];w.addEventListener('error',e=>errors.push(e.message));
 w.matchMedia=()=>({matches:false});
 w.fetch=async()=>({json:async()=>JSON.parse(read('site/screens.json'))});
 w.HTMLCanvasElement.prototype.getContext=function(){return {canvas:this,fillRect(){},roundRect(){},beginPath(){},fill(){}}};
 w.HTMLElement.prototype.scrollIntoView=()=>{};
 const title=doc.title;
 w.eval(['copy','pixels','demo'].map(k=>read('site/'+k+'.js')).join('\n'));
 assert.equal(doc.title,title);assert.equal(w.location.href,url);
 q('[data-mode=timer]').click();q('#add').click();
 assert.equal(q('#screen').getAttribute('aria-label'),'01:00');
 q('#open-form').click();
 const form=q('#response').src;
 assert(form.includes('/viewform?hl='+(l==='zh'?'zh-CN':l)+'&embedded=true'));
 assert(!q('#response-box').hidden);
 for (let other of langs){
  q('#lang').value=other;q('#lang').onchange();
  assert.equal(q('[rel=canonical]').href,base+path(other));
  assert.equal(w.location.href,base+path(other)+'?mode=timer');
  assert.equal(q('#screen').getAttribute('aria-label'),'01:00');
  assert.equal(doc.documentElement.lang,code(other));
  assert.equal(q('#response').src,form);
  assert.deepEqual(list.filter(t=>t.mode==='showing').map(t=>t.language),other==='fr'?[]:[code(other)]);
  assert.equal(q('#form-link').href.split('hl=')[1],other==='zh'?'zh-CN':other);
  assert.equal(q('.compare-feature').href,base+(other==='en'?'compare.html':'compare-'+other+'.html'));
 }
 w.history.replaceState(null,'',base+'?lang='+l+'&mode=timer');
 w.dispatchEvent(new w.PopStateEvent('popstate'));
 assert.equal(w.location.href,url+'?mode=timer');
 assert.equal(doc.title,title);
 await new Promise(resolve=>setImmediate(resolve));
 assert.deepEqual(errors,[]);w.close();
 console.log(l,title);
}
assert.equal(titles.size,10);assert.equal(descs.size,10);
console.log('PASS sitemap, ten static pages, locale links, JSON-LD, downloads, feedback, 100 live switches, timer and old URLs');
})().catch(err=>{console.error(err);process.exit(1)})
