const assert=require('assert').strict,fs=require('fs'),vm=require('vm');
const source=fs.readFileSync('assets/filters.js','utf8');
let stored=1;
const controls={},el=k=>controls[k]||(controls[k]={});
const scope={tr:s=>s,el,Planning:{notificationFields:()=>stored,notificationFieldsSet:v=>!!(stored=v)}};
vm.runInNewContext(source.slice(source.indexOf('var fields=')),scope);
scope.notificationForm();
assert.equal(el('noticeSample').textContent,'Messages');
for(let value=1;value<=7;value++){
 scope.fields.forEach((key,i)=>{el(key).checked=!!(value&(1<<i));});
 el('showBody').onchange();
 assert.equal(stored,value);
 const sample=el('noticeSample').textContent;
 ['Messages','Camille','On se retrouve'].forEach((piece,i)=>assert.equal(sample.includes(piece),!!(value&(1<<i))));
}
scope.fields.forEach(key=>{el(key).checked=false;});
el('showApp').onchange();
assert.equal(stored,7);
assert(el('noticeInfo').textContent.length>0);
console.log('OK: 7 notification previews, disabled-all validation');
