function validDraft(data){
 if(/^[01]{1024}$/.test(data))return true;
 var match=/^([1-9][0-9]{1,2})x(16|32):([01]+)$/.exec(data);
 return !!match&&match[1]>=32&&match[1]<=448&&match[1]%8===0&&match[3].length===match[1]*match[2];
}
// Local draft, one undo step per stroke. Send only on explicit request.
(function(){
 var canvas=el('drawing'),ctx=canvas.getContext('2d'),history=[],last=null;
 var w=0,h=0,bits='',blank='',zoom=2;
 function encode(){
   return (w===64&&h===16?'':w+'x'+h+':')+bits;
 }
 function resetZoom(){
   canvas.style.width='100%';
   el('zoom').textContent=zoom+'×';
   el('pan').hidden=true;
   el('pan').value=0;el('paper').scrollLeft=0;
 }
 window.resizeDraft=function(width,height){
   if(width===w&&height===h)return;
   if(last)save();
   w=width;h=height;
   var saved=panelStorage.getItem('draft64')||'';
   blank=new Array(w*h+1).join('0');
   bits=validDraft(saved)?Panel.fitArt(saved):blank;
   if(bits.length!==w*h)bits=blank;
   history=[];last=null;
   canvas.width=w*8;canvas.height=h*8;
   el('artSize').textContent=w+' × '+h;
   zoom=Math.max(2,Math.ceil(w/40));
   resetZoom();paintDraft();
   if(window.refreshFrames)refreshFrames();
 };
 function cell(i,color){
   ctx.fillStyle=color==='1'?display.color:'#293550';
   ctx.fillRect(i%w*8+1,Math.floor(i/w)*8+1,6,6);
 }
 function paintDraft(){
   ctx.fillStyle='#0c1527';ctx.fillRect(0,0,canvas.width,canvas.height);
   for(var i=0;i<bits.length;i++)cell(i,bits[i]);
   actions();
 }
 function actions(){
   el('undo').disabled=!history.length;
   el('clearArt').disabled=bits===blank;
   el('saveArt').disabled=bits===blank;
   el('sendArt').disabled=!direct||bits===blank;
 }
 function remember(){if(history.length>=30)history.shift();history.push(bits);}
 function save(){panelStorage.setItem('draft64',encode());last=null;paintDraft();}
 function stroke(event){
   var r=canvas.getBoundingClientRect();
   var x=Math.max(0,Math.min(w-1,Math.floor((event.clientX-r.left)*w/r.width)));
   var y=Math.max(0,Math.min(h-1,Math.floor((event.clientY-r.top)*h/r.height)));
   if(!last){last=[x,y];remember();}
   var dx=x-last[0],dy=y-last[1],n=Math.max(1,Math.abs(dx),Math.abs(dy));
   var color=el('erase').getAttribute('aria-pressed')==='true'?'0':'1';
   var row=bits.split('');
   for(var k=0;k<=n;k++){
     var i=Math.round(last[1]+dy*k/n)*w+Math.round(last[0]+dx*k/n);
     if(row[i]!==color){row[i]=color;cell(i,color);}
   }
   bits=row.join('');last=[x,y];actions();
 }
 if(window.PointerEvent){
   canvas.onpointerdown=function(e){if(e.isPrimary){canvas.setPointerCapture(e.pointerId);stroke(e);}};
   canvas.onpointermove=function(e){if(last&&e.isPrimary)stroke(e);};
   canvas.onlostpointercapture=function(){if(last)save();};
 }else{
   canvas.ontouchstart=canvas.ontouchmove=function(e){e.preventDefault();stroke(e.touches[0]);};
   canvas.ontouchend=canvas.ontouchcancel=save;
   canvas.onmousedown=stroke;canvas.onmousemove=function(e){if(last&&e.buttons)stroke(e);};
   canvas.onmouseup=canvas.onmouseleave=function(){if(last)save();};
 }
 el('zoom').onclick=function(){
   if(!el('pan').hidden){resetZoom();return;}
   canvas.style.width=zoom*100+'%';
   this.textContent='1×';el('pan').hidden=false;
 };
 el('pan').oninput=function(){
   var paper=el('paper');
   paper.scrollLeft=Number(this.value)*(paper.scrollWidth-paper.clientWidth)/100;
 };
 el('erase').onclick=function(){this.setAttribute('aria-pressed',String(this.getAttribute('aria-pressed')!=='true'));};
 el('undo').onclick=function(){if(history.length){bits=history.pop();save();}};
 el('clearArt').onclick=function(){remember();bits=blank;save();};
 el('sendArt').onclick=function(){sendLive('art',encode());};
 window.draftValue=encode;
 window.openDrawing=function(data){
   var next=Panel.fitArt(data);
   if(next.length!==w*h)return false;
   remember();bits=next;resetZoom();save();return true;
 };
 window.redrawDraft=paintDraft;
})();
