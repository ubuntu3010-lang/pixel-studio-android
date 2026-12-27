const fs=require('fs'),assert=require('node:assert/strict');
const read=f=>fs.readFileSync('assets/'+f,'utf8');
const rows=read('languages.txt').trim().split('\n').map(l=>l.split('|'));
const keys=new Set(rows.map(r=>r[0]));
assert.equal(keys.size,rows.length);
for(const row of rows){
 assert.equal(row.length,10,row[0]);
 assert(row.every(s=>s.trim()),row[0]);
}
const html=read('index.html').split('<script')[0];
for(const m of html.matchAll(/>([^<>]+)<|(?:data-title|placeholder|aria-label)="([^"]+)"/g)){
 const s=(m[1]||m[2]).trim();
 if(/[a-z]/i.test(s)&&!s.startsWith('Pixel Studio')&&s!=='iPhone')assert(keys.has(s),s);
}
for(const f of fs.readdirSync('assets').filter(f=>f.endsWith('.js'))){
 for(const m of read(f).matchAll(/\btr\('([^']+)'\)/g))assert(keys.has(m[1]),m[1]);
}
console.log('OK: '+keys.size+' keys, 10 languages, HTML labels and JS literals');
