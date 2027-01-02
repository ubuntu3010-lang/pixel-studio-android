const {JSDOM}=require('jsdom'),assert=require('node:assert/strict'),fs=require('fs');
const read=f=>fs.readFileSync('assets/'+f,'utf8');
let languages='fr en zh ja ko es de it pt ru'.split(' ');
let reference;
for(let [n,lang] of languages.entries()){
 let words=Object.fromEntries(read('languages.txt').trim().split('\n').map(line=>line.split('|')).map(row=>[row[0],row[n]]));
 let w=new JSDOM(read('index.html'),{url:'https://example.invalid/',runScripts:'outside-only',pretendToBeVisual:true}).window;
 let errors=[],save,location,direct=true,commands=[],modeChanges=[];
 let enabledLive=false,notice=null;
 let android=0,access=0,opened=false,paired=false,filtered;
 let seconds=true,rankSaved='',failRank=false;
 let remote=[0,'',false,0],peers=[],sets=0;
 let finish='00:00',style=[0,0,0];
 let frame=['clock','10:20:30',false,true,0,0,'clock'];
 w.addEventListener('error',e=>errors.push(e.message));
 w.HTMLCanvasElement.prototype.getContext=function(){return this.ctx||(this.ctx={fillRect(){},drawImage(){}})};
 w.Panel={diagnostics(){},poll(){this.status();},cancel(){},search(){},fitArt:encoded=>encoded.split(':').pop(),example:()=>'',dimensions:()=>'64x16',preview:()=>'',nightLevel:()=>0.125,nightTestSeconds:()=>0,nightTest(){},speed:()=>40,display(){},status(){}};
 let grants={nearby:true,connect:false,scan:false,notifications:false,exact:false,iphone:false},requests=[];
 w.Panel.clockOptions=()=>JSON.stringify(style);
 w.Panel.setClockOptions=(...next)=>{style=next;return true;};
 w.Panel.styledPreview=(...args)=>w.Panel.preview(...args);
 w.Planning={
 timerSignal:()=>finish,timerSignalSet:value=>{finish=value;return true;},
 systemAccess:()=>JSON.stringify(grants),requestAccess:key=>requests.push(key),
 clockSeconds:()=>seconds,setClockSeconds:flag=>{seconds=flag;return true;},
 saveOrder:(next,events)=>{if(failRank)return false;assert(JSON.parse(events)['1']);rankSaved=next;return true;},
 relayState:()=>JSON.stringify(remote),pairedPhones:()=>JSON.stringify(peers),
 linkAndroid:(id,flags)=>{sets++;remote=[1,'Test',false,flags,false];return true;},
 pauseAndroid:value=>{remote[4]=value;return true;},
 forgetAndroid:()=>{remote=[0,'',false,0,false];return true;},bluetoothSettings:()=>{},
 androidSources:()=>android,androidSourcesSet:v=>{android=v;return true;},androidAccess:()=>access,androidSettings:()=>opened=true,
 canRecoverIphone:()=>true,directNotifications:()=>enabledLive,setDirectNotifications:value=>{enabledLive=value;return true;},
 direct:()=>direct,directSet:v=>{
  modeChanges.push(v);direct=v;
  if(!v)frame[2]=false;
 },powered:()=>true,live:()=>JSON.stringify(notice||frame),
 command:(action,arg)=>{
  commands.push([action,arg]);
  if(action==='score')frame=['score','0 - 0',false,true,0,0,'score'];
  if(action==='stopwatch')frame=['stopwatch','00:00',true,true,0,0,'stopwatch'];
  if(action==='timer')frame=['timer','05:00',true,true,0,0,'timer'];
  if(action==='clock')frame=['clock','10:20:30',false,true,0,0,'clock'];
  return true;
 },language:()=>JSON.stringify([lang,'auto',words]),languageSet:x=>save=x,location:()=>'["Paris",48.86,2.35]',locationSet:(...a)=>location=a,load:()=>'',notificationFields:()=>1,priorityOrder:()=>'',appFilters:local=>JSON.stringify([true,[[local?'android:chat':'ioschat','Chat',true]]]),filterApp:key=>{filtered=key;return true;},deferMorning:()=>true,effective:m=>m,week:()=>'B',names:x=>x,appleState:()=>JSON.stringify([false,false,'Déconnecté','',paired,0,'Notifications'])};
 let pollRadio,statusChecks=0;
 const interval=w.setInterval.bind(w);
 w.setInterval=(callback,ms)=>{if(ms===1600)pollRadio=callback;return interval(callback,ms);};
 w.Panel.status=()=>statusChecks++;
 for(let s of w.document.scripts)w.eval(s.src?read(s.getAttribute('src')):s.textContent);
 const el=w.el;
 w.navigate('preferences');w.openPage('permissions');
 assert(!el('preciseRow').hidden);
 assert.equal(requests.length,0);
 el('permitScan').click();w.accessDenied('scan');
 assert(!el('accessDetails').hidden);
 el('permitNotify').click();assert.deepEqual(requests,['scan','notify']);
 grants.scan=grants.connect=grants.notifications=true;w.updateAccess();
 assert(el('accessDetails').hidden&&el('peerPermission').hidden);
 assert.equal(el('accessScan').textContent,w.tr('Autorisé'));
 w.navigate('direct');
 function sharedMenu(){
   for(let id of ['contentHeading','routineSettings','phoneSettings','nightSettings','nightTest','directAlertsRow'])
     assert(!el(id).hidden,id);
   return [...el('preferences').querySelectorAll('[data-route]')].map(b=>[b.dataset.route,b.querySelector('span').textContent]);
 }
 const menu=sharedMenu();
 assert.equal(w.document.querySelectorAll('[data-route="editor"]').length,1);
 w.panelStorage.setItem('test','legacy');
 w.profileId=2;
 assert.equal(w.panelStorage.getItem('test'),null);
 w.panelStorage.setItem('test','another');
 assert.equal(w.panelStorage.getItem('appearance'),w.localStorage.getItem('appearance'));
 w.profileId=0;
 assert.equal(w.panelStorage.getItem('test'),'legacy');
 assert.equal(w.document.documentElement.lang,lang);
 assert.equal(el('languageRows').children.length,11);
 assert.equal(el('real').textContent,words['Heure réelle']);
 assert(w.document.body.classList.contains('direct'));
 assert.equal(el('status').textContent,words.Horloge);
 const tabs=[...w.document.querySelectorAll('nav button')];
 assert.deepEqual(tabs.map(b=>b.dataset.page),['direct','panels','preferences']);
 const active=()=>tabs.filter(b=>b.getAttribute('aria-pressed')==='true').map(b=>b.dataset.page);
 assert.deepEqual(active(),['direct']);
 assert(el('routineTabs').hidden&&el('simulationMode').hidden);
 const choose=key=>w.document.querySelector('[data-tool='+key+']').click();
 choose('score');assert.deepEqual(commands.pop(),['score','0,0']);
 assert(!el('teams').hidden&&el('startScore').hidden);
 choose('timer');el('lengths').children[0].click();
 assert.equal(el('mm').value,'1');assert.equal(commands.length,0);
 el('lengths').children[1].click();assert.equal(commands.length,0);el('count').click();
 assert.deepEqual(commands.pop(),['timer','300']);
 assert.equal(el('status').textContent,words.Minuteur);
 tabs[1].click();
 assert(direct&&frame[2]&&!el('replaceLive')&&w.route==='panels');
 assert(el('runBar').hidden&&el('powerBar').hidden&&el('desk').hidden);
 assert(el('routineTabs').hidden&&el('studio').hidden);
 assert.deepEqual(active(),['panels']);
 assert.deepEqual(modeChanges,[]);
 tabs[2].click();
 assert.deepEqual(active(),['preferences']);
 assert(direct&&frame[2]&&el('chooseDirect').classList.contains('active'));
 assert(!el('desk').contains(el('withSeconds'))&&el('display').contains(el('withSeconds')));
 assert(!el('directAlertsRow').hidden&&!el('directAlerts').checked);
 // Phone setup must be available even when no Live alerts are allowed.
 const phoneEntry=id=>el('phoneSettings').querySelector('[data-route="'+id+'"]').click();
 phoneEntry('androidLink');w.openPage('androidLocal');
 assert(!el('localNotices').checked&&!el('localControls').hidden);w.goBack();w.goBack();
 phoneEntry('phoneLink');assert(!el('appleStart').hidden);
 let actions=[];w.Planning.iphone=action=>actions.push(action);el('appleStart').click();
 assert(!el('appleRecover').hidden);el('appleRecover').click();
 assert.deepEqual(actions,['start','recover']);
 paired=true;w.refreshApple();assert(el('appleRecover').hidden);
 paired=false;w.refreshApple();assert(!enabledLive&&direct&&frame[2]);w.goBack();
 el('goEdit').click();assert.equal(w.route,'editor');assert.equal(el('weekdays').children.length,7);
 w.Planning.save=()=>true;
 el('weekdays').firstChild.click();el('save').click();
 assert.equal(w.route,'editor');assert(frame[2]&&direct);w.goBack();
 phoneEntry('notifications');el('directAlerts').click();w.goBack();
 assert(enabledLive&&!el('phoneSettings').hidden&&el('directNote').hidden);
 assert(!android&&!opened&&!sets&&frame[2]&&direct);
 for(let id of ['notifications','androidLink','phoneLink']){
   el('phoneSettings').querySelector('[data-route="'+id+'"]').click();
   assert.equal(w.route,id);w.goBack();
 }
 tabs[0].click();
 for(let source of ['Android','iPhone']){
   notice=['message','Sample',true,true,0,0,'timer',30000,source];
   w.render();assert.equal(el('status').textContent,source);
   assert.equal(el('caption').textContent,'Sample');assert(el('pauseLive').hidden);
 }
 notice=null;w.render();assert.equal(el('status').textContent,words.Minuteur);
 tabs[2].click();phoneEntry('notifications');el('directAlerts').click();w.goBack();
 assert(!enabledLive&&!el('phoneSettings').hidden&&!el('directNote').hidden&&frame[2]);
 w.openPage('display');el('withSeconds').click();assert(direct&&frame[2]&&!seconds);
 assert.equal(w.clockText(621,7),'10:21');el('withSeconds').click();
 assert.equal(w.clockText(621,7),'10:21:07');w.goBack();
 el('chooseDirect').click();assert(direct&&frame[2]&&w.route==='preferences');
 tabs[0].click();assert(direct&&frame[2]&&w.route==='direct'&&!w.sim);
 assert(!el('runBar').hidden&&!el('powerBar').hidden);
 assert.deepEqual(modeChanges,[]);
 el('pauseLive').click();assert.deepEqual(commands.pop(),['toggle','']);
 el('finishLive').click();
 choose('stopwatch');el('measure').click();assert.equal(commands.pop()[0],'stopwatch');
 choose('score');assert(!el('startScore').hidden&&el('teams').hidden);el('startScore').click();assert.deepEqual(commands.pop(),['score','0,0']);el('teams').querySelectorAll('button')[1].click();assert.deepEqual(commands.pop(),['score','1,0']);
 choose('art');const c=el('drawing');
 c.getBoundingClientRect=()=>({left:0,top:0,width:64,height:16});
 c.onmousedown({clientX:0,clientY:0});c.onmousemove({buttons:1,clientX:63,clientY:0});c.onmouseup();
 el('sendArt').click();let bits=commands.pop()[1];assert.equal(bits.length,1024);assert(bits.startsWith('1'.repeat(64)));
 el('clearArt').click();assert(el('sendArt').disabled);el('undo').click();assert(!el('sendArt').disabled);
 const draft64=w.localStorage.getItem('draft64');
 w.resizeDraft(32,32);assert.equal(el('artSize').textContent,'32 × 32');
 assert.equal(w.localStorage.getItem('draft64'),draft64);
 c.onmousedown({clientX:63.9,clientY:15.9});c.onmouseup();el('sendArt').click();
 let squareArt=commands.pop()[1];assert(squareArt.startsWith('32x32:')&&squareArt.endsWith('1'));
 assert(w.validDraft(squareArt));assert.equal(w.localStorage.getItem('draft64'),squareArt);
 w.localStorage.setItem('draft64',draft64);w.resizeDraft(64,16);
 choose('message');el('quickText').value='ABC';el('flash').click();assert.deepEqual(commands.pop(),['message','ABC']);
 tabs[1].click();assert(direct&&w.route==='panels');
 tabs[2].click();el('chooseRoutine').click();assert(!direct);
 assert.equal(tabs[0].textContent,words.Programme);
 tabs[0].click();assert.equal(w.route,'studio');
 assert.deepEqual(active(),['routine']);
 assert(!el('routineTabs').hidden&&!el('simulationMode').hidden);
 el('weekTab').click();
 assert(!el('calendar').hidden&&el('studio').hidden&&el('simulationMode').hidden);
 assert.deepEqual(active(),['routine']);
 el('overview').click();assert(!el('studio').hidden&&el('calendar').hidden);
 assert(!direct&&!el('powerBar').hidden);
 assert.deepEqual(sharedMenu(),menu);
 tabs[1].click();assert(!direct&&el('routineTabs').hidden&&el('studio').hidden);
 tabs[2].click();assert.deepEqual(modeChanges,[false]);
 phoneEntry('notifications');el('directAlerts').click();assert(enabledLive&&!direct);w.goBack();
 el('goEdit').click();assert.equal(w.route,'editor');w.goBack();
 assert.equal(w.route,'preferences');
 el('chooseDirect').click();assert(direct&&w.route==='preferences');
 tabs[0].click();choose('timer');el('count').click();
 tabs[2].click();el('chooseRoutine').click();assert(!el('replaceLive')&&frame[0]==='timer');
 assert(!direct&&!frame[2]&&w.route==='preferences'&&el('chooseRoutine').classList.contains('active'));
 w.openPage('permissions');assert(!el('preciseRow').hidden);
 assert.equal(el('accessSummary').textContent,w.tr('Accès requis'));
 el('permitExact').click();assert.deepEqual(requests,['scan','notify','alarms']);
 grants.exact=true;w.updateAccess();assert.equal(el('accessSummary').textContent,'');
 grants.nearby=false;w.updateAccess();assert(el('preciseRow').hidden);
 w.goBack();
 assert.deepEqual(active(),['preferences']);
 for(let s of w.document.querySelectorAll('[data-route]')){
   s.click();assert.equal(w.route,s.dataset.route);w.goBack();
 }
 const push=id=>w.document.querySelector('[data-route="'+id+'"]').click();
 push('priority');
 const originalRanks=w.order.slice(),ranks=el('rankRows');
 assert.equal(ranks.querySelectorAll('.rankHandle').length,8);
 assert(!el('priority').querySelector('.fixedNight .rankHandle'));
 function dragRank(from,to,commit){
   [...ranks.children].forEach((row,i)=>row.getBoundingClientRect=()=>({top:i*48,height:48}));
   w.startRank(from,24+from*48,true);w.rankDrag.y=24+to*48;
   w.positionRank();assert.equal(w.rankDrag.to,to);
   w.finishRank(commit);
 }
 dragRank(0,4,false);assert.equal(rankSaved,'');
 dragRank(0,4,true);assert.equal(rankSaved.split(',')[4],originalRanks[0]);
 dragRank(4,0,true);assert.equal(rankSaved,originalRanks.join(','));
 failRank=true;dragRank(0,7,true);assert.equal(w.order.join(','),originalRanks.join(','));failRank=false;
 ranks.firstChild.lastChild.dispatchEvent(new w.KeyboardEvent('keydown',{key:'End'}));
 assert.equal(w.order[7],originalRanks[0]);el('defaultRanks').click();
 assert.equal(rankSaved,originalRanks.join(','));w.goBack();
 push('display');el('withSeconds').click();assert(!seconds&&!direct);
 assert.equal(w.portableSettings().seconds,false);el('withSeconds').click();w.goBack();
 push('androidLink');assert.equal(android,0);assert(!opened);assert.equal(sets,0);
 assert.equal(el('title').textContent,'Android');
 assert.equal(el('androidLink').querySelectorAll('button').length,2);
 push('androidRemote');assert.equal(el('title').textContent,words['Autre téléphone']);
 assert(!w.document.querySelector('#linkRoles,#sendFrom,#receiveHere'));
 assert(!el('linkSetup').hidden&&el('androidPair').hidden&&!opened);
 push('androidHelp');assert.equal(w.route,'androidHelp');w.goBack();
 el('linkAndroid').click();assert(!el('androidPair').hidden);
 assert(!el('emptyPeers').hidden&&el('transferChoices').hidden);
 w.goBack();assert.equal(w.route,'androidRemote');assert(el('androidPair').hidden);
 el('linkAndroid').click();
 peers=[['mock-phone','<b>Phone</b>']];w.androidForm();
 assert.equal(el('pairedPhones').children.length,1);assert(!el('pairedPhones').querySelector('b'));
 el('pairedPhones').firstChild.click();assert(el('relayStart').disabled&&!opened);
 el('relayNotices').click();assert.equal(sets,0);
 peers=[];w.androidForm();assert(el('transferChoices').hidden&&el('relayStart').disabled);
 peers=[['mock-phone','A'],['another-phone','B']];w.androidForm();
 el('pairedPhones').firstChild.click();assert(!el('relayNotices').checked);
 el('relayReminders').click();el('pairedPhones').lastChild.click();assert(el('relayStart').disabled);
 el('relayNotices').click();el('relayStart').click();
 assert.deepEqual(remote,[1,'Test',false,1,false]);assert(!opened);
 assert(el('linkSetup').hidden&&!el('linkActive').hidden&&!el('linkHint').hidden);
 remote[2]=true;w.androidForm();assert(el('linkHint').hidden);
 assert.equal(el('linkStatus').textContent,words['Connecté']);
 el('relayPause').click();assert(remote[4]&&remote[1]==='Test');
 assert.equal(el('linkStatus').textContent,words['Reconnexion suspendue']);
 w.goBack();push('androidLocal');assert(el('localNotices').disabled);w.goBack();
 push('androidRemote');el('relayPause').click();assert(!remote[4]&&sets===1);
 el('relayStop').click();assert.equal(remote[0],0);
 assert(!opened&&!el('linkSetup').hidden);
 el('linkAndroid').click();el('relayCancel').click();assert(el('androidPair').hidden);
 remote=[2,'Test',true,1,false];w.androidForm();
 assert(el('linkDetails').textContent.includes(words['Partage actif'])&&el('relayPause').hidden);
 el('relayStop').click();w.goBack();assert.equal(w.route,'androidLink');
 opened=false;access=0;push('androidLocal');assert.equal(el('title').textContent,words['Ce téléphone']);
 assert.equal(android,0);assert(!el('localNotices').disabled);
 el('localReminders').click();assert.equal(android,2);assert(!opened);
 assert.equal(el('androidStatus').textContent,words['Accès requis']);
 el('accessSettings').click();assert(opened);access=2;w.androidForm();
 assert.equal(el('androidStatus').textContent,words['Connecté']);
 el('localNotices').click();assert.equal(android,3);
 w.refreshFilters();assert(el('filterSources').hidden);
 assert.equal(el('filterRows').querySelector('input').value,'android:chat');
 paired=true;w.refreshFilters();assert(!el('filterSources').hidden);
 el('filterApple').click();el('blockAll').click();assert.equal(filtered,'@all');
 assert.equal(el('filterRows').querySelector('input').value,'ioschat');
 el('filterAndroid').click();el('blockAll').click();assert.equal(filtered,'android:@all');
 paired=false;
 el('localReminders').click();assert.equal(android,1);
 el('localNotices').click();assert.equal(android,0);w.goBack();w.goBack();assert.equal(w.route,'preferences');
 w.openPage('languages');el('languageRows').children[2].click();assert.equal(save,'zh');w.goBack();
 w.openPage('location');el('city').value='北京';el('lat').value='39,9';el('lon').value='116.4';el('saveCity').click();assert.deepEqual(location,['北京',39.9,116.4]);w.goBack();
 w.openPage('catalog');el('choices').children[0].click();assert.equal(el('title').textContent,words['Météo']);
 assert(!el('choices').textContent.includes(words.Auto));
 const tue=el('catDays').children[1];tue.querySelector('[type=checkbox]').click();
 tue.querySelector('[type=time]').value='06:47';
 const edited=JSON.parse(JSON.stringify(w.currentPlan()));w.saveForm(edited);
 assert.equal(edited.categories.weather.byDay[2],407);assert.equal(edited.categories.weather.byDay[1],null);
 w.goBack();
 w.customForm(-1);
 assert.equal(new Set([...el('customDays').children].map(b=>b.textContent)).size,7);
 w.navigate('calendar');w.editDay(1);assert(el('dayContent').textContent.includes(words.Matières));
 w.navigate('studio');el('demo').click();el('day').value='2027-01-04';el('day').onchange();
 for(let [m,label] of [[450,'Météo'],[451,'Météo'],[452,'Emploi du temps'],[540,'Cours'],[1320,'Lecture'],[1335,'Coucher'],[1336,'Nuit']]){
   el('slider').value=m;el('slider').oninput();assert.equal(el('status').textContent,words[label]);
 }
 let events=JSON.stringify(w.compilePlan().events);if(!reference)reference=events;assert.equal(events,reference);
 tabs[1].click();assert(!direct&&!w.sim&&el('simulationMode').hidden);assert.equal(JSON.stringify(w.compilePlan().events),reference);
 tabs[2].click();w.openPage('display');
 assert.equal(el('nightValue').textContent,'1 % ÷ 8');
 const priorSeconds=seconds;
 if(!seconds)el('withSeconds').click();
 assert(!el('compareNightRow').hidden&&el('compareNightHint').hidden);
 el('compareNight').click();
 assert(!el('compareNightHint').hidden&&el('nightTest').textContent.includes('45'));
 el('withSeconds').click();
 assert(el('compareNightRow').hidden&&!el('compareNight').checked&&el('nightTest').textContent.includes('30'));
 if(priorSeconds)el('withSeconds').click();
 const oldDay=w.display.day;
 el('nightDown').click();el('nightDown').click();
 assert.equal(w.display.night,1/32);assert(el('nightDown').disabled);
 assert.equal(el('nightLevel').value,el('nightLevel').min);
 el('nightDown').click();
 assert.equal(el('nightValue').textContent,'1 % ÷ 32');
 for(let i=0;i<5;i++)el('nightUp').click();
 assert.equal(w.display.night,1);assert.equal(el('nightValue').textContent,'1 %');
 el('nightLevel').value=el('nightLevel').max;el('nightLevel').oninput();assert.equal(w.display.night,100);
 el('nightLevel').value=2;el('nightLevel').oninput();assert.equal(w.display.night,1/8);
 assert.equal(w.display.day,oldDay);w.goBack();w.openPage('backup');
 let raw='',commits=0,reloads=0,success=false;
 w.Backups={exportFile:s=>raw=s,importFile:()=>w.backupResult('loaded'),take:()=>raw,
   restore:(s,e,l)=>{commits++;assert.equal(JSON.parse(s).plan.wakes[1],440);assert(Array.isArray(JSON.parse(l)[1]));assert(JSON.parse(e)['1'].some(a=>a[0]===440));return success;},
   reload:()=>reloads++};
 el('exportFile').click();
 const original=JSON.parse(raw);
 assert.equal(original.display.night,0.125);
 const square=JSON.parse(raw);
 square.draft='32x32:'+'1'.repeat(1024);
 assert.equal(w.checkedBackup(JSON.stringify(square)).data.draft,square.draft);
 square.draft='64x32:'+'1'.repeat(1024);
 assert.throws(()=>w.checkedBackup(JSON.stringify(square)));
 const legacy=JSON.parse(raw);legacy.display.night=1;
 assert.equal(w.checkedBackup(JSON.stringify(legacy)).data.display.night,1);
 for(const d of [32,48,64]){
   legacy.display.night=1/d;
   assert.equal(w.checkedBackup(JSON.stringify(legacy)).data.display.night,1/32);
 }
 assert.equal(original.version,1);assert.equal(original.androidApps[1][0][0],'android:chat');
 for(const k of ['peer','address','auto','events','subjects','androidSources','mode','message'])assert(!(k in original));
 const baseline=JSON.stringify(w.currentPlan());
 for(const corrupt of [b=>b.version=2,b=>b.plan.wakes[1]=1300,b=>b.plan.lessons[2]=false,
   b=>b.plan.breaks=[['2027-02-31','2027-03-08','X']],b=>b.plan.custom=[{}],
   b=>b.order[0]=b.order[1],b=>b.weather[1]='',b=>b.display.night=0,b=>b.display.night=0.13,b=>b.androidApps=b.appleApps,
   b=>b.plan.categories.classes={time:930,on:true},b=>b.address='invalid']){
   let bad=JSON.parse(raw);corrupt(bad);assert.throws(()=>w.checkedBackup(JSON.stringify(bad)));
   assert.equal(JSON.stringify(w.currentPlan()),baseline);assert.equal(JSON.stringify(w.compilePlan().events),reference);
 }
 original.plan.wakes[1]=440;original.dark=true;original.weather[0]='<b>City</b>';raw=JSON.stringify(original);
 el('importFile').click();assert.equal(el('restoreCity').textContent,'<b>City</b>');assert.equal(el('restoreCity').children.length,0);
 assert(!el('restorePreview').hidden);el('cancelRestore').click();assert.equal(commits,0);
 assert.equal(JSON.stringify(w.currentPlan()),baseline);
 el('importFile').click();el('confirmRestore').click();
 assert.equal(reloads,0);assert.equal(w.localStorage.getItem('appearance'),'light');
 success=true;el('importFile').click();el('confirmRestore').click();
 assert.equal(commits,2);assert.equal(reloads,1);assert.equal(w.localStorage.getItem('appearance'),'dark');
 assert.deepEqual(modeChanges,[false,true,false]);
 // A reconnect must refresh both canvases, including when the same message is cached.
 let size='64x16',connects=[];
 function raster(w,h){
   const rows=h===20?16:h,block=rows/2,count=w/block;
   const data=Buffer.alloc(29+count*(4+rows*block/8));
   data[15]=count;data[29]=rows===32?2:0;data[33]=1;data[data.length-1]=128;
   return data.toString('base64');
 }
 w.Panel.dimensions=()=>size;
 const previousDraft=w.localStorage.getItem('draft64');
 w.Panel.preview=()=>raster(...size.split('x').map(Number));
 w.Panel.connect=(addr,id)=>connects.push([addr,id]);
 w.Planning.effective=()=>'Horloge';
 const first=['test','Desk','iPixel','64 × 16',true,true,false,'Connecté',false];
 const second=['square','<b>Room</b>','iDotMatrix','32 × 32',true,false,false,'Connexion…',true];
 let calls=[];
 for(const fn of ['selectPanel','renamePanel','mutePanel','setConnection','forget','test'])w.Panel[fn]=(...args)=>calls.push([fn,...args]);
 w.navigate('panels');
 w.panelEvent('fleet',JSON.stringify([first,second]),'test','BLE');
 assert.equal(el('panelList').children.length,2);
 assert.equal(el('panelList').querySelectorAll('b').length,0);
 assert.equal(el('powerTitle').textContent,'Desk');
 assert(el('modeLabel').textContent.includes('Desk'));
 assert(!el('backupPanel').hidden&&el('backupPanel').textContent==='Desk');
 assert(el('panelList').children[0].querySelector('small').textContent.startsWith(words.Programme));
 assert(el('panelList').children[1].querySelector('small').textContent.startsWith(words.Direct));
 el('panelList').children[1].click();
 assert.deepEqual(calls,[['selectPanel','square']]);
 w.panelEvent('fleet',JSON.stringify([first,second]),'square','BLE');
 assert.equal(el('powerTitle').textContent,'<b>Room</b>');
 el('panelList').children[1].click();
 assert.equal(w.route,'bluetooth');
 el('panelEnabled').click();el('drop').click();
 el('panelName').value='Studio';el('panelName').oninput();el('saveName').click();
 el('forget').click();el('cancelForget').click();
 assert.deepEqual(calls,[['selectPanel','square'],['mutePanel','square',true],['setConnection','square',false],['renamePanel','square','Studio']]);
 el('forget').click();el('removePanel').click();
 assert.deepEqual(calls.pop(),['forget','square']);assert.equal(w.route,'panels');
 w.panelEvent('fleet',JSON.stringify([first]),'test','BLE');
 assert.equal(el('panelList').children.length,1);assert.equal(el('powerTitle').textContent,'Desk');
 assert(el('groupNote').hidden&&el('emptyPanels').hidden);
 w.panelEvent('fleet','[]','','');
 assert(!el('emptyPanels').hidden&&el('panelList').hidden&&el('groupNote').hidden);
 const unnamed=first.slice();unnamed[1]='';unnamed[9]=42;
 w.panelEvent('fleet',JSON.stringify([unnamed]),'test','GATT');
 assert.equal(el('powerTitle').textContent,'iPixel 42');
 assert.equal(el('report').textContent,'GATT');
 assert(!el('panelList').textContent.includes('test'));
 w.panelEvent('fleet',JSON.stringify([first]),'test','BLE');
 const testRequests=[];
 w.Panel.diagnostics=run=>testRequests.push(run);
 w.navigate('preferences');el('preferences').querySelector('[data-route="health"]').click();
 assert.equal(w.route,'health');assert.deepEqual(testRequests,[false]);
 const health={state:'ok',iphone:'ok',since:68000,count:1,loss:Date.now()-24500,latency:181,test:0,events:'200000:6,180000:1'};
 const sendHealth=(patch={})=>w.panelEvent('health',JSON.stringify(Object.assign({},health,patch)));
 sendHealth();
 assert.equal(el('healthPhone').textContent,w.tr('Connecté'));
 assert.equal(el('healthSince').textContent,'00:01:08');
 assert.equal(el('healthMs').textContent,'181 ms');
 assert.equal(el('healthName').textContent,'Desk');
 for(const id of ['runHealth','tryLed','nightTest','weatherTest'])assert(el('healthTests').contains(el(id)));
 sendHealth({canDisplayTest:false,alert:true});assert(el('tryLed').disabled);
 sendHealth({canDisplayTest:true,scroll:10});assert(!el('tryLed').disabled&&el('nightTest').disabled);
 sendHealth({canDisplayTest:true,scroll:0});assert(!el('nightTest').disabled);

 el('runHealth').click();assert.deepEqual(testRequests,[false,true]);
 sendHealth({test:2});assert(el('runHealth').disabled);
 sendHealth({test:3,testMs:27,testAt:Date.now()});
 assert(el('healthResult').textContent.includes('27 ms')&&!el('runHealth').disabled);
 assert.equal(el('healthCount').textContent,'1');
 assert(el('recoveryRow').hidden);
 sendHealth({recoveryMs:5785});
 assert(!el('recoveryRow').hidden);
 assert.equal(el('recoveryTime').textContent,(5.785).toLocaleString(lang,{maximumFractionDigits:2})+' s');
 sendHealth({recoveryMs:295});assert.equal(el('recoveryTime').textContent,'295 ms');
 sendHealth({recoveryMs:305127});assert.equal(el('recoveryTime').textContent,'00:05:05');
 sendHealth({recoveryMs:-1});assert(el('recoveryRow').hidden&&el('recoveryTime').textContent==='');
 el('health').querySelector('[data-route="healthLog"]').click();sendHealth();
 assert.equal(el('healthEvents').children.length,2);
 assert(el('healthEvents').firstChild.textContent.includes(w.tr('Connexion rétablie')));
 w.goBack();sendHealth({state:'paused',iphone:'unused',events:''});
 assert(el('runHealth').disabled);
 assert.equal(el('healthPhone').textContent,w.tr('Non configuré'));
 sendHealth({state:'empty'});assert(el('healthStats').hidden);
 sendHealth({state:'transport',test:5,latency:-1});
 assert.equal(el('healthMs').textContent,'—');
 assert(el('healthResult').textContent.includes(w.tr('Écriture Bluetooth uniquement, sans confirmation du panneau.')));
 w.goBack();assert.equal(w.route,'preferences');
 for(const route of ['direct','studio','display']){
   if(route!=='display'){w.navigate('preferences');el(route==='direct'?'chooseDirect':'chooseRoutine').click();}
   w.navigate(route==='display'?'preferences':route);
   if(route==='display')w.openPage('display');
   assert.equal(w.route,route);
   const old=statusChecks;pollRadio();assert.equal(statusChecks,old+1);
   for(const [x,y] of [[32,32],[96,16],[64,20],[128,32],[448,32],[64,16]]){
     size=x+'x'+y;w.phase=53;w.sampleOffset=68;
     w.panelEvent('fleet',JSON.stringify([first]),'test','BLE');
     assert.equal(el('drawing').width,x*8);
     assert.equal(el('drawing').height,(y===20?16:y)*8);
     assert.equal(w.localStorage.getItem('draft64'),previousDraft);
     assert.equal(w.phase,0);assert.equal(w.sampleOffset,0);
     for(const canvas of [w.grid,el('led'),el('sample')]){
       assert.equal(canvas.width,x*8);assert.equal(canvas.height,y*8);
     }
     let mask=el(route==='display'?'sample':'led').ctx.mask;
     assert.equal(mask.length,x);
     assert.equal(mask[0],y===20?4:1);
     assert.equal(mask[x-1],2**(y===20?17:y-1));
   }
 }
 w.navigate('studio');
 const ctx=el('led').ctx;ctx.lastLabel=null;ctx.mask=new Uint32Array(0);
 el('led').dispatchEvent(new w.Event('contextrestored'));
 assert.equal(ctx.mask.length,64);
 w.navigate('panels');
 w.Panel.example=type=>raster(...({131:[64,16],133:[64,20],134:[128,32],256:[32,32],608:[96,16],130:[32,16],138:[64,32],139:[96,32],143:[192,32],147:[448,32]})[type]);
 w.openPage('formats');
 for(const [i,[x,y]] of [[64,16],[64,20],[128,32],[32,32],[96,16],[32,16],[64,32],[96,32],[192,32],[448,32]].entries()){
   el('formatRows').children[i].click();
   for(const b of el('formatContent').children)b.click();
   assert(el('formatSample').getAttribute('aria-label').endsWith('12 - 8'));
   assert.equal(el('formatSample').width,x*8);assert.equal(el('formatSample').height,y*8);
   assert.equal(w.screenCols,64);assert.equal(w.screenRows,16);
   assert.equal(el('led').width,512);
 }
 assert.equal(connects.length,0);
 w.goBack();el('addPanel').click();assert.equal(w.route,'pairPanel');w.panelEvent('search');
 w.panelEvent('device','other','unrelated','-55','false','-1','');
 el('device-other').click();assert.equal(connects.length,0);
 w.panelEvent('device','idm','IDM-TEST','-50','true','256','iDotMatrix · 32 × 32');
 el('device-idm').click();assert.equal(w.route,'confirmPanel');
 el('cancelDriver').click();assert.equal(connects.length,0);
 w.panelEvent('device','cool','CoolLEDX','-45','false','608','CoolLEDX · 96 × 16');
 el('device-cool').click();el('confirmDriver').click();
 assert.deepEqual(connects,[['cool',608]]);
 w.navigate('preferences');el('chooseDirect').click();tabs[0].click();
 assert(el('welcome').hidden);assert(direct);
 el('favoriteEdit').click();choose('score');el('favoriteEdit').click();
 assert.equal(el('tools').firstElementChild.dataset.tool,'score');
 assert.deepEqual(JSON.parse(w.panelStorage.getItem('favorites22')),['score']);
 choose('message');el('quickText').value='<hello>';el('saveMessage').click();
 assert.equal(w.route,'saveItem');el('storeItem').click();el('quickText').value='';
 el('libraryOpen').click();assert.equal(el('items').children.length,1);
 el('items').querySelector('.loadItem').click();assert.equal(el('quickText').value,'<hello>');
 choose('art');w.openDrawing('1'.repeat(1024));el('saveArt').click();el('storeItem').click();
 el('clearArt').click();el('libraryOpen').click();el('items').querySelector('.loadItem').click();
 assert.equal(w.draftValue(),'1'.repeat(1024));
 el('libraryOpen').click();el('items').querySelector('.danger').click();
 el('items').querySelector('.danger').click();assert(el('libraryEmpty').hidden===false);w.goBack();
 choose('timer');el('signalChoice').click();el('signalText').value='GO';el('saveSignal').click();
 assert.equal(finish,'GO');assert.equal(w.route,'direct');
 frame=['timer','00:10',true,true,0,0,'timer',500,'',10000,20000,0xff4000];w.render();
 assert(!el('remainingBar'));assert.equal(w.lastColor,w.ledColor(false,false,0xff4000));el('extend').click();assert.equal(commands.pop()[0],'extend');
 frame[1]='GO';frame[9]=0;w.render();assert(el('extend').hidden&&el('pauseLive').hidden);
 tabs[2].click();push('display');push('clockStyle');
 el('fontChoices').children[2].click();el('hourChoices').children[1].click();el('inheritTint').click();
 assert(style[0]===2&&style[1]===1&&style[2]>0);assert(w.clockText(13*60,10).startsWith('01:00'));
 w.localStorage.setItem('firstSteps','1');w.startGuide();assert(!el('welcome').hidden);
 el('firstLanguages').children[0].click();assert(!el('welcomeMode').hidden);
 el('firstRoutine').click();assert(!direct&&!el('welcomePanel').hidden);
 el('firstBack').click();el('firstDirect').click();el('firstPreview').click();
 assert(direct&&el('welcome').hidden&&!w.localStorage.getItem('firstSteps'));
 const before24=commands.length;
 w.widgetTool('art');assert.equal(w.tool,'art');
 el('patterns').click();assert.equal(el('motifs').children.length,6);
 el('motifs').children[0].click();el('appendFrame').click();
 el('patterns').click();el('motifs').children[1].click();el('appendFrame').click();
 assert.equal(el('filmstrip').children.length,2);
 el('removeFrame').click();assert(el('playback').hidden);el('undoFrames').click();
 assert(!el('playback').hidden);
 el('localPlay').click();assert(!el('animPreview').hidden);el('localPlay').click();
 const width=w.screenCols,height=w.screenRows===20?16:w.screenRows;
 const dark='0'.repeat(width*height),white='f'.repeat(width*height);
 w.imageResult([white,dark],width,height);assert(!el('importBox').hidden);
 el('useImport').click();assert.equal(commands.length,before24);
 el('sendFrames').click();assert.equal(commands.at(-1)[0],'animation');
 assert.equal(commands.at(-1)[1],'500|'+width+'x'+height+':'+'1'.repeat(width*height)+'|'+width+'x'+height+':'+dark);
 w.imageResult([white],width,height);el('cancelImport').click();assert(el('importBox').hidden);
 el('undoFrames').click();assert.equal(el('filmstrip').children.length,2);
 w.widgetTool('message');el('styles24').children[1].click();
 el('quickText').value='ABC';el('flash').click();assert.deepEqual(commands.at(-1),['styled','1ABC']);
 w.widgetTool('timer');el('focusTabs').children[1].click();assert(!el('pomodoro').hidden);
 assert.equal(commands.length,before24+2);el('startFocus').click();assert.equal(commands.at(-1)[0],'focus');
 assert.deepEqual(errors,[]);console.log('OK',lang,words.Réglages,words.Météo);
 w.close();
}
