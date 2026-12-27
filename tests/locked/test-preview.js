const fs=require('fs'),vm=require('vm'),assert=require('assert').strict;
const src=fs.readFileSync('assets/studio.js','utf8');
const sandbox={Panel:{preview(label){
 let raw=Buffer.alloc(189);raw[15]=8;
 let rows=label.split('/');
 for(let y=0;y<16;y++)for(let x=0;x<64;x++)if(rows[y][x]==='#')raw[33+20*(x>>3)+y]|=1<<(x%8);
 return raw.toString('base64');
}},atob,grid:{},screenCols:64,screenRows:16};
vm.runInNewContext(src.slice(src.indexOf('function columns('),src.indexOf('function draw('))+src.slice(src.indexOf('function paint('),src.indexOf('function panelLit')),sandbox);
for(let s of fs.readFileSync('tests/locked/clock-masks.txt','utf8').trim().split('\n')){
 let label=s.split('bitmap=')[1].split(' ')[0], rows=label.split('/');
 let mask=Array.from({length:16},()=>Array(64).fill('.'));
 let target={drawImage(){},fillRect(x,y){mask[(y-1)/8][(x-1)/8]='#';}};
 sandbox.paint(target,label,'#fff',0);
 for(let y=0;y<16;y++)assert.equal(mask[y].join(''),rows[y]);
 console.log('OK: LED data and studio preview align, 1024 pixels');
}
for(const [width,height] of [[32,16],[64,20],[96,16],[144,16],[192,16],[32,32],[96,32],[448,32]]){
 const rows=height===20?16:height,chunk=rows/2,count=width/chunk;
 const stride=4+rows*chunk/8,raw=Buffer.alloc(29+count*stride);
 raw[15]=count;
 for(let b=0;b<count;b++)raw[29+b*stride]=rows===32?2:0;
 raw[33]=1;
 raw[raw.length-1]=128;
 sandbox.Panel.preview=()=>raw.toString('base64');
 sandbox.screenCols=width;sandbox.screenRows=height;
 let dots=[];
 sandbox.paint({drawImage(){},fillRect(x,y){dots.push([(x-1)/8,(y-1)/8]);}},'ok','#fff',0);
 assert.deepEqual(dots,[[0,(height-rows)/2],[width-1,(height+rows)/2-1]]);
}
console.log('OK: physical preview boundaries for narrow, wide, 20 and 32 line panels');
