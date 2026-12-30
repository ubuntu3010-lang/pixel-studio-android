// The website illustration is drawn on a virtual 128 x 32 matrix.
function pixelScene(ctx, mode, value, phase=0){
  const W=128,H=32,p=ctx.canvas.width/W;
  const set=(x,y,c)=>{if(x>=0&&x<W&&y>=0&&y<H)grid[y*W+x]=c};
  const grid=Array(W*H).fill('#192128');
  let seed=46;
  const rand=()=>((seed=seed*16807%2147483647)/2147483647);
  const grad=(stops,x)=>{
    x=Math.min(0.99999,Math.max(0,x))*(stops.length-1);
    const n=x|0, channels=h=>[1,3,5].map(i=>parseInt(h.slice(i,i+2),16)),a=channels(stops[n]),b=channels(stops[n+1]);
    return '#'+a.map((v,i)=>Math.round(v+(b[i]-v)*(x-n)).toString(16).padStart(2,'0')).join('');
  };
  function sunset(){
    const sky=['#19225c','#404ba8','#8076e2','#f279ae','#ff956e','#ffdb84','#fff2c3'];
    const sea=['#855eae','#6955a8','#493f96','#202a66'];
    for(let y=0;y<H;y++)for(let x=0;x<W;x++){
      const d=Math.hypot((x-89)*.34,(y-19)*1.28);
      let c=grad(sky,1-d/33);
      if(y>=21){
        c=grad(sea,(y-21)/12+rand()*.16);
        if(Math.abs(x-89)<(12+(y-21)*.7)*rand())c=grad(['#ffbd73','#f68e8c','#dc679e','#7659a3'],(y-21)/14+rand()*.27);
        if(Math.abs(x-89)<rand()*5)c=y<25?'#fff5b0':'#ffb27b';
      }else if(Math.hypot(x-89,y-16)<=7.55)c=y===18?'#ffbf68':'#fff4af';
      else if(y<12&&rand()>.976)c='#ffe8ec';
      set(x,y,c)
    }
    for(const [x,y,w] of [[58,9,10],[69,10,7],[95,6,8],[100,7,10],[106,13,13],[71,14,9],[80,15,4],[114,5,11]]){
      for(let j=0;j<w;j++)set(x+j,y, y<9?'#f899c0':'#ffbf97')
    }
    function ridge(points,base,light){
      for(let i=1;i<points.length;i++){
        let [a,b]=points[i-1],[x,y]=points[i];
        for(let j=a;j<x;j++){
          let h=Math.round(b+(y-b)*(j-a)/(x-a)+rand()*1.1-.55);
          for(let k=h;k<21;k++)set(j,k,k<h+1.5&&y<b?light:base)
        }
      }
    }
    ridge([[0,15],[22,9],[29,14],[45,7],[65,16],[70,13],[80,18],[88,21],[100,17],[108,11],[113,14],[122,8],[128,12]],'#674092','#ae5b9b');
    ridge([[0,11],[7,14],[21,10],[28,14],[39,13],[55,17],[60,14],[81,21],[101,21],[113,16],[119,12],[128,16]],'#343375','#54438f');
    for(let x=0;x<W;x++){
      const y= x<57?18+Math.floor(x/11):x<75?23+(x-57)*.32: x>95?22+(122-x)*.28:34;
      if(x<75||x>95)for(let k=Math.floor(y+rand());k<H;k++)set(x,k,'#172055')
    }
    function pine(x,y,h){
      for(let j=0;j<h;j++){const w=Math.floor(j*.21*(j%4===0?.45:1));for(let k=-w;k<=w;k++)set(x+k,y-h+j,'#10173c')}
    }
    for(let x=0;x<128;x++)if(x<65||x>103)pine(x,33,Math.round((Math.abs(x-84)/3+1)*(.35+rand()*.55)));
    [[2,31,26],[8,32,19],[60,31,12],[65,32,8],[112,32,11],[119,32,19],[126,32,26]].forEach(a=>pine(...a));
    if(mode==='clock')for(let y=0;y<H;y++)for(let x=0;x<70;x++){
      let i=y*W+x;
      grid[i]=grad([grid[i],'#10143d'],Math.min(.88,Math.max(0,(70-x)/16))*.83)
    }
    if(mode==='art'){
      for(const [x,y] of [[47,6],[52,4],[56,7]])for(let k=-2;k<=2;k++)set(x+k,y+(k===0?1:0),'#1c2051');
    }
  }
  const numbers=['0e1b11111111111b0e','040c1404040404041f','0e1b110103060c181f','1e0301060e03011b0e','02060e0a1a121f0202','1f10101e0301011b0e','070c18101e13111b0e','1f0101030206040c08','0e1b111b0e1b111b0e','0e1b11191f0103061c'];
  function digitText(str,c,center=64,s=2){
    let x=center-Math.floor((Array.from(str).reduce((a,ch)=>a+(':-°'.includes(ch)?4:7),0)-2)*s/2);
    for(let ch of str){
      const shape=ch===':'?[0,0,3,0,0,0,3,0,0]:ch==='-'?[0,0,0,0,3,0,0,0,0]:ch==='°'?[3,3,0,0,0,0,0,0,0]:ch==='C'?[14,17,16,16,16,16,16,17,14]:numbers[+ch].match(/../g).map(h=>parseInt(h,16));
      let w=':-°'.includes(ch)?2:5;
      for(let r=0;r<9*s;r++)for(let k=0;k<w*s;k++)if(shape[Math.floor(r/s)]&(1<<(w-1-Math.floor(k/s))))set(x+k,Math.floor((H-9*s)/2)+r,c);
      x+=s*(w+2)
    }
  }
  if(mode==='clock'||mode==='art')sunset();
  if(mode==='clock')digitText(value,'#fffae7',34);
  if(mode==='app')digitText('10:20','#67efda',64,3);
  if(mode==='timer')digitText(value,phase?'#ff9b7c':'#ff413b');
  if(mode==='score'){digitText(value[0],'#63f8dc',32);digitText('-','#ffffff');digitText(value[1],'#ffcf6a',96)}
  if(mode==='weather'){
    for(let x=9;x<52;x++)for(let y=1;y<31;y++){
      const d=Math.hypot(x-26,y-13),a=Math.atan2(y-13,x-26);
      if(d<7||d>8&&d<12&&Math.cos(a*8)>.72)set(x,y,'#ffce4d');
      if(y<26&&[[27,21,6],[35,18,8],[44,21,6]].some(([i,j,k])=>Math.hypot(x-i,y-j)<k))set(x,y,y>22?'#8ed9ff':'#e0faff')
    }
    digitText('21°C','#ffffff',87)
  }
  ctx.fillStyle='#07090f';ctx.fillRect(0,0,W*p,H*p);
  for(let i=0;i<grid.length;i++){
    const x=i%W,y=i/W|0;
    ctx.fillStyle=grid[i];ctx.beginPath();if(ctx.roundRect)ctx.roundRect((x+.07)*p,(y+.07)*p,.86*p,.86*p,.22*p);else ctx.rect((x+.07)*p,(y+.07)*p,.86*p,.86*p);ctx.fill()
  }
}
if(typeof module!=='undefined')module.exports=pixelScene;
