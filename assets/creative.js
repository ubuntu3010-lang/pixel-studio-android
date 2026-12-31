// Creation drafts are per panel. Only the two explicit send actions affect the display.
(function(){
 var periods=[500,1000,2000],speed=periods.indexOf(Number(panelStorage.getItem('framePeriod')));
 if(speed<0)speed=0;
 var frames=savedList('film24').filter(function(x){return typeof x==='string'&&validDraft(x);}).slice(0,16);
 var selectedFrame=frames.length-1,playing=null,incoming=[],undo=null;
 function tabs(id,index,change){
   var buttons=el(id).children;
   function select(i){
     for(var j=0;j<buttons.length;j++)setSelected(buttons[j],j===i);
     change(i);
   }
   Array.prototype.forEach.call(buttons,function(b,i){b.onclick=function(){select(i);};});
   select(index);
 }
 function focusView(focus){
   el('pomodoro').hidden=!focus;
   el('simpleTimer').hidden=!!focus;
 }
 tabs('focusTabs',lastFrame&&lastFrame[12]?1:0,focusView);
 el('startFocus').onclick=function(){sendLive('focus');};
 tabs('styles24',0,function(i){el('styles24').dataset.style=i;});
 window.updateCreative=function(state){
   var rainbow=el('styles24').children[1];
   rainbow.disabled=Panel.blockColors&&!Panel.blockColors();
   if(rainbow.disabled&&rainbow.classList.contains('active'))el('styles24').children[0].click();
   el('startFocus').disabled=!direct||!!state[12];
   el('chooseImage').disabled=!direct||el('chooseImage').dataset.pending==='1';
   el('startFocus').textContent=state[12]?tr('Pomodoro')+' · '+Math.ceil(state[12]/2)+'/4':tr('Démarrer');
 };
 window.widgetTool=function(name){
   if(!el('welcome').hidden)return;
   if(!direct){navigate('preferences');return;}
   if(['art','message','timer'].indexOf(name)<0)return;
   navigate('direct');selectTool(name);render();
 };
 function rows(){return screenRows===20?16:screenRows;}
 function encode(bits){return screenCols+'x'+rows()+':'+bits;}
 function mini(canvas,data){
   var bits=Panel.fitArt(data),ctx=canvas.getContext('2d');
   canvas.width=screenCols;canvas.height=rows();
   ctx.fillStyle='#0a1525';ctx.fillRect(0,0,screenCols,rows());
   ctx.fillStyle=display.color;
   for(var i=0;i<bits.length;i++)if(bits[i]==='1')ctx.fillRect(i%screenCols,Math.floor(i/screenCols),1,1);
 }
 window.stopCreative=function(){
   if(playing!==null)clearInterval(playing);
   playing=null;el('animPreview').hidden=true;
   el('localPlay').textContent=tr('Aperçu');
 };
 document.addEventListener('visibilitychange',function(){if(document.hidden)stopCreative();});
 el('localPlay').onclick=function(){
   if(playing!==null){stopCreative();return;}
   var index=0;
   function next(){
     if(document.hidden||route!=='direct'||tool!=='art'){stopCreative();return;}
     mini(el('animPreview'),frames[index]);index=(index+1)%frames.length;
   }
   el('localPlay').textContent=tr('Arrêter');el('animPreview').hidden=false;
   playing=setInterval(next,periods[speed]);next();
 };
 tabs('interval24',speed,function(i){
   stopCreative();speed=i;
   try{panelStorage.setItem('framePeriod',periods[i]);}catch(ignore){}
 });
 function hint(key){el('imageHint').textContent=key?tr(key):'';}
 function replace(next,i){
   if(next.length>16||!storeList('film24',next)){hint('Enregistrement impossible');return false;}
   undo=[frames,selectedFrame];frames=next;selectedFrame=i;refreshFrames();return true;
 }
 window.refreshFrames=function(){
   stopCreative();
   var strip=el('filmstrip');strip.textContent='';
   frames.forEach(function(data,i){
     var b=document.createElement('button'),c=document.createElement('canvas');
     mini(c,data);b.appendChild(c);b.appendChild(document.createTextNode(String(i+1)));
     setSelected(b,selectedFrame===i);
     b.onclick=function(){
       if(!openDrawing(data))return;
       stopCreative();selectedFrame=i;
       Array.prototype.forEach.call(strip.children,function(child,n){setSelected(child,n===i);});
     };
     strip.appendChild(b);
   });
   el('frameCount').textContent=frames.length+' / 16';
   el('appendFrame').disabled=frames.length>=16;
   el('removeFrame').disabled=el('updateFrame').disabled=!frames.length;
   el('undoFrames').hidden=!undo;
   el('playback').hidden=frames.length<2;
   el('sendFrames').disabled=!direct||!frames.some(function(x){return x.split(':').pop().includes('1');});
   el('motifs').hidden=true;el('patterns').setAttribute('aria-expanded','false');
   incoming=[];el('importBox').hidden=true;
   if(selectedFrame>=0)strip.scrollLeft=Math.max(0,strip.children[selectedFrame].offsetLeft-strip.offsetLeft-strip.clientWidth/2);
 };
 el('undoFrames').onclick=function(){
   if(!undo)return;
   if(replace(undo[0],undo[1])){undo=null;this.hidden=true;}
 };
 el('appendFrame').onclick=function(){replace(frames.concat(draftValue()),frames.length);};
 el('updateFrame').onclick=function(){
   var next=frames.slice();next[selectedFrame]=draftValue();replace(next,selectedFrame);
 };
 el('removeFrame').onclick=function(){
   var next=frames.slice();next.splice(selectedFrame,1);replace(next,Math.min(selectedFrame,next.length-1));
 };
 el('sendFrames').onclick=function(){
   stopCreative();sendLive('animation',[periods[speed]].concat(frames).join('|'));
 };
 var shapes=[
   ['Cœur',[54,127,127,127,62,28,8]],
   ['Étoile',[8,8,127,62,28,54,34]],
   ['Sourire',[62,65,85,65,99,93,62]],
   ['Éclair',[12,24,48,126,12,24,48]],
   ['Note',[15,9,9,9,57,59,3]],
   ['Flèche',[8,12,6,127,6,12,8]]
 ];
 function pattern(shape){
   var cells=new Array(screenCols*rows()).fill('0'),unit=Math.floor(rows()/8);
   var x0=Math.floor((screenCols-7*unit)/2),y0=Math.floor((rows()-7*unit)/2);
   for(var y=0;y<7*unit;y++)for(var x=0;x<7*unit;x++){
     if(shape[Math.floor(y/unit)]&(64>>Math.floor(x/unit)))cells[(y+y0)*screenCols+x0+x]='1';
   }
   return encode(cells.join(''));
 }
 el('patterns').onclick=function(){
   var box=el('motifs');box.hidden=!box.hidden;
   this.setAttribute('aria-expanded',String(!box.hidden));
   if(box.hidden)return;
   box.textContent='';
   shapes.forEach(function(s){
     var b=document.createElement('button'),c=document.createElement('canvas'),data=pattern(s[1]);
     mini(c,data);b.appendChild(c);b.appendChild(document.createTextNode(tr(s[0])));
     b.onclick=function(){openDrawing(data);el('patterns').click();};
     box.appendChild(b);
   });
 };
 function threshold(data){
   var cut=Number(el('threshold').value),flip=el('invert24').getAttribute('aria-pressed')==='true';
   var bits='';
   for(var i=0;i<data.length;i++)bits+=data[i]!=='_'&&((parseInt(data[i],16)>=cut)!==flip)?'1':'0';
   return encode(bits);
 }
 function preview(){
   if(incoming.length)mini(el('sampleImport'),threshold(incoming[0]));
 }
 el('threshold').oninput=preview;
 el('invert24').onclick=function(){setSelected(this,this.getAttribute('aria-pressed')!=='true');preview();};
 el('chooseImage').onclick=function(){
   stopCreative();hint('Importation…');this.disabled=true;this.dataset.pending='1';
   Planning.chooseImage(screenCols,rows());
 };
 window.imageResult=function(data,width,height){
   el('chooseImage').dataset.pending='0';el('chooseImage').disabled=!direct;
   if(!data||width!==screenCols||height!==rows()||data.length>16||
      data.some(function(s){return s.length!==width*height||!/^[0-9a-f_]+$/.test(s);})){
     hint('Image incompatible ou trop grande');return;
   }
   incoming=data;el('importBox').hidden=!incoming.length;
   hint(data.length>1?'Ces images remplaceront l’animation.':'');
   el('threshold').value=8;setSelected(el('invert24'),false);preview();
 };
 el('cancelImport').onclick=function(){incoming=[];el('importBox').hidden=true;hint('');};
 el('useImport').onclick=function(){
   var next=incoming.map(threshold);
   if(!next.some(function(x){return x.split(':')[1].includes('1');})){hint('Aucun pixel allumé');return;}
   if(next.length>1&&!replace(next,0))return;
   openDrawing(next[0]);el('cancelImport').click();
 };
 refreshFrames();
 if(lastFrame)updateCreative(lastFrame);
})();
