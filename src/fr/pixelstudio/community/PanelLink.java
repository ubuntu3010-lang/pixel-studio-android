package fr.pixelstudio.community;

import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.SharedPreferences;
import android.os.*;
import android.util.Log;
import java.util.*;

// All radio state is scoped to one peripheral, including timeouts and pending frames.
final class PanelLink {
    private static final String TAG="PixelLED";
    private final LedService owner;
    private final PanelScope scope;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final String address;
    private final PanelStore store;
    final PanelHealth health;
    private boolean active=true;
    volatile boolean ready;
    String status="Connexion…",report="";
    PanelLink(LedService owner,String address,SharedPreferences settings){
        this.owner=owner;this.address=address;scope=PanelScope.forAddress(owner,address);
        this.settings=scope.getSharedPreferences("panel",0);
        store=new PanelStore(settings);
        health=new PanelHealth(scope.getSharedPreferences("diagnostics",0));
        font=new PanelText(owner);
        PowerManager manager=owner.getSystemService(PowerManager.class);
        cpu=manager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"PixelStudio:led");
        cpu.setReferenceCounted(false);
        clockLock=manager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"PixelStudio:seconds");
        clockLock.setReferenceCounted(false);
    }
    // One deadline per uninterrupted outage, not one per retry. No polling
    // and no wake lock while disconnected. A handshake is not a displayed frame.
    static final long LONG_LOSS=300000;
    private long missingSince=-1;
    boolean prolonged;
    private final Runnable warn=this::warnIfMissing;
    private void warnIfMissing(){
        if(!active||missingSince<0||prolonged)return;
        prolonged=true;
        Log.i(TAG,"Déconnexion prolongée · 5 min");
        health.prolonged();
        owner.outageChanged();
    }
    long outage(){return missingSince<0?-1:SystemClock.elapsedRealtime()-missingSince;}
    // Handler delays use uptime, which excludes deep sleep. Check real
    // elapsed time on wake without scheduling a wake-up for an absent panel.
    private void catchUpOutage(){
        if(!prolonged&&outage()>=LONG_LOSS)warnIfMissing();
    }
    private void watch(){
        if(missingSince>=0||!active)return;
        missingSince=SystemClock.elapsedRealtime();
        ui.postDelayed(warn,LONG_LOSS);
    }
    private void restored(){
        if(missingSince<0)return;
        retries=0;
        missingSince=-1;
        ui.removeCallbacks(warn);
        if(prolonged){
            if(active)Log.i(TAG,"Fin de déconnexion prolongée · affichage rétabli");
            prolonged=false;owner.outageChanged();
        }
    }
    private boolean initialProbe;
    void startSaved(long delay){
        initialProbe=store.type(address)!=0;
        start(delay+(initialProbe?LinkPolicy.STARTUP_SETTLE_MS:0));
    }
    void start(long delay){watch();later(delay);}
    void dispose(){active=false;restored();close();ui.removeCallbacksAndMessages(null);}
    void radio(int state){
        if(!active)return;
        if(state==BluetoothAdapter.STATE_ON && link==null && probe==null && scannedDevice==null){
            catchUpOutage();
            if(prolonged)initialProbe=true;
            retries=0;retryWithAutoTransport=false;recovery.reset();later(1500);
        }
        if(state==BluetoothAdapter.STATE_TURNING_OFF||state==BluetoothAdapter.STATE_OFF){
            watch();
            if(link!=null||probe!=null)health.failure(PanelHealth.RADIO);
            close();status="Bluetooth désactivé";
        }
    }
    private final BluetoothAdapter adapter=BluetoothAdapter.getDefaultAdapter();
    private final LinkPolicy.Recovery recovery=new LinkPolicy.Recovery();
    private boolean identifying,discovering,seen;
    private boolean backgroundAttempt,retryWithAutoTransport;
    private final Runnable checkConnection=this::recoverMissingCallback;
    // The manager reports the device, not this particular GATT client. Never
    // mark it ready from this hint. The normal service, sync and ACK checks apply.
    private void recoverMissingCallback(){
        BluetoothGatt g=link;
        if(!active||g==null||identifying||ready)return;
        try{
            BluetoothManager manager=owner.getSystemService(BluetoothManager.class);
            if(manager!=null&&manager.getConnectionState(g.getDevice(),BluetoothProfile.GATT)
                    ==BluetoothProfile.STATE_CONNECTED){
                Log.i(TAG,"Connexion signalée par Android · vérification du panneau");
                identify(g);
            }
        }catch(RuntimeException ignored){ /* The original deadline is still armed. */ }
    }
    private BluetoothGatt retiring;
    private final Runnable releaseOld=this::releaseRetiring;
    private BluetoothGatt link;
    private BluetoothLeScanner scanner;
    private ScanCallback probe;
    private final Runnable probeTimeout=()->{
        if(probe==null)return;
        Log.i(TAG,"Bandeau mémorisé non détecté pendant la recherche");
        stopProbe();
        connectSaved();
    };
    private BluetoothGattCharacteristic tx;
    private SharedPreferences settings;
    private PanelText font;
    private PanelProfile profile;
    private int retries,light=-1,on=-1;
    private byte[] frame,response,lastText,wire;
    private final ArrayDeque<byte[]> packets=new ArrayDeque<>();
    private int payloadSize=20;
    // Use a single write for a 64 x 16 iPixel night clock or countdown only
    // after a successful ordinary frame and MTU negotiation.
    private static final int CLOCK_BYTES=189;
    private static final java.util.regex.Pattern TIME_SECONDS=java.util.regex.Pattern.compile("[0-9]{2}:[0-9]{2}:[0-9]{2}");
    private boolean mtuPending,mtuAttempted,wideClock,wideFailed,wideWrite;
    private final Runnable mtuTimeout=()->{
        if(mtuPending){mtuPending=false;wideFailed=true;update();}
    };
    private void prepareClock(){
        if(mtuAttempted||wideFailed)return;
        mtuAttempted=true;
        try{mtuPending=link.requestMtu(CLOCK_BYTES+3);}
        catch(RuntimeException unavailable){mtuPending=false;}
        if(mtuPending)ui.postDelayed(mtuTimeout,1500);
    }
    private boolean writing;
    private int sent;
    private PowerManager.WakeLock cpu,clockLock;
    private long renewAt;
    private final Runnable clockTick=this::update;
    private void tickAfter(long delay){tickAfter(delay,false);}
    private void tickAfter(long delay,boolean keepAwake){
        ui.removeCallbacks(clockTick);
        if(delay<=0){
            if(clockLock.isHeld())clockLock.release();
            return;
        }
        // Messages and active countdowns need a bounded lease even on battery. Long scheduled
        // text uses the same charging policy as the clock and a system alarm.
        long now=SystemClock.elapsedRealtime();
        if(keepAwake){
            clockLock.acquire(delay+2000);
            renewAt=0;
        }else if(now>=renewAt||!clockLock.isHeld()){
            boolean charging=owner.getSystemService(BatteryManager.class).isCharging();
            if(charging){clockLock.acquire(90000);renewAt=now+60000;}
            else if(clockLock.isHeld())clockLock.release();
        }
        ui.postDelayed(clockTick,delay+3);
    }
    private long demoUntil;
    private String timeoutReason="Délai dépassé";
    private final Runnable connect=this::open, timeout=()->{
        // A visible peripheral can stall even before Android reports CONNECTED.
        if(!ready&&!identifying){
            recoverMissingCallback();
            if(identifying)return;
        }
        fail(timeoutReason);
    };
    private void later(long delay){
        ui.removeCallbacks(connect);
        ui.postDelayed(connect,delay);
    }
    private void deadline(long ms){deadline(ms,"Délai dépassé");}
    private void deadline(long ms,String reason){
        timeoutReason=reason;
        ui.removeCallbacks(timeout);
        ui.postDelayed(timeout,ms);
    }
    private void open(){
        if(!active||link!=null||probe!=null||scannedDevice!=null)return;
        releaseRetiring();
        if(!Platform.allowed(owner,"connect")){status="Accès requis";return;}
        if(adapter==null||!adapter.isEnabled()){status="Bluetooth désactivé";return;}
        if(!BluetoothAdapter.checkBluetoothAddress(address)){unsupported("adresse");return;}
        // After a timeout, refresh Android's BLE discovery for this device only.
        // Never silently switch to a different panel. Keep direct GATT as fallback.
        catchUpOutage();
        boolean scanFirst=initialProbe||retries>0;
        initialProbe=false;
        if(!recovery.pending()&&scanFirst&&probeSaved(address))return;
        connectSaved();
    }
    private boolean probeSaved(String address){
        if(!Platform.allowed(owner,"scan"))return false;
        try{
            scanner=adapter.getBluetoothLeScanner();
            if(scanner==null)return false;
            probe=new ScanCallback(){
                @Override public void onScanResult(int type,ScanResult result){
                    if(!address.equals(result.getDevice().getAddress()))return;
                    ui.post(()->{
                        if(probe!=this)return;
                        seen=true;
                        Log.i(TAG,"Bandeau mémorisé détecté");
                        stopProbe();
                        // Let the scanner unregister before allocating a GATT client.
                        scannedDevice=result.getDevice();
                        ui.postDelayed(afterScan,LinkPolicy.PROBE_SETTLE_MS);
                    });
                }
                @Override public void onScanFailed(int code){
                    ui.post(()->{if(probe==this){stopProbe();connectSaved();}});
                }
            };
            status="Recherche…";
            scanner.startScan(Collections.singletonList(new ScanFilter.Builder().setDeviceAddress(address).build()),
                    new ScanSettings.Builder().setScanMode(prolonged?ScanSettings.SCAN_MODE_BALANCED:ScanSettings.SCAN_MODE_LOW_LATENCY).build(),probe);
            ui.postDelayed(probeTimeout,5000);
            return true;
        }catch(RuntimeException unavailable){stopProbe();return false;}
    }
    private void stopProbe(){
        ui.removeCallbacks(probeTimeout);
        ScanCallback old=probe;
        probe=null;
        if(old!=null&&scanner!=null)try{scanner.stopScan(old);}catch(RuntimeException ignored){}
        scanner=null;
    }
    private BluetoothDevice scannedDevice;
    private final Runnable afterScan=()->{
        BluetoothDevice device=scannedDevice;
        scannedDevice=null;
        if(device!=null)connectSaved(device);
    };
    private void connectSaved(){connectSaved(null);}
    private void connectSaved(BluetoothDevice scanned){
        if(!active||link!=null||probe!=null)return;
        status="Connexion…";
        try{
            backgroundAttempt=recovery.take();
            // After a failed background attempt, give the freshly scanned
            // device one direct attempt with Android's own transport selection.
            boolean extended=retryWithAutoTransport&&!backgroundAttempt&&scanned!=null;
            if(extended)retryWithAutoTransport=false;
            if(backgroundAttempt)Log.i(TAG,"Reprise automatique Android après identification bloquée");
            if(extended)Log.i(TAG,"Reprise sur détection · transport automatique");
            BluetoothDevice device=scanned!=null?scanned:adapter.getRemoteDevice(address);
            link=device.connectGatt(owner,backgroundAttempt,callback,
                    extended?BluetoothDevice.TRANSPORT_AUTO:BluetoothDevice.TRANSPORT_LE);
            if(link==null){fail("Connexion impossible");return;}
            int limit=backgroundAttempt?LinkPolicy.AUTO_CONNECT_MS:
                    extended?LinkPolicy.EXTENDED_CONNECT_MS:LinkPolicy.connectionTimeout(retries);
            deadline(limit,"Connexion sans réponse");
            ui.postDelayed(checkConnection,LinkPolicy.CHECK_CONNECTION_MS);
        }catch(RuntimeException e){fail("Bluetooth indisponible");}
    }
    private void fail(String why){fail(why,false);}
    private void fail(String why,boolean disconnected){
        watch();
        health.failure(ready?(disconnected?PanelHealth.LOST:PanelHealth.WRITE):
                identifying?PanelHealth.IDENTIFY:PanelHealth.CONNECT);
        if(identifying||(!ready&&(seen||(!backgroundAttempt&&retries>0))))recovery.failedIdentification();
        if(backgroundAttempt&&!ready)retryWithAutoTransport=true;
        BluetoothGatt stale=link;
        close(!disconnected,disconnected);
        // Drop only the matching peripheral from our companion GATT server.
        // Keep the iPhone, other displays and the system adapter running.
        if(stale!=null&&recovery.pending())Iphone.releasePanel(stale.getDevice());
        if(!active)return;
        int seconds=LinkPolicy.retrySeconds(retries++);
        if(prolonged&&!owner.getSystemService(BatteryManager.class).isCharging())seconds=Math.max(seconds,30);
        if(recovery.pending()){
            seconds=Math.max(seconds,LinkPolicy.RECOVERY_PAUSE_SECONDS);
            Log.w(TAG,"Identification bloquée · Reprise ciblée du panneau");
        }
        status=why+" · Nouvel essai dans "+seconds+" s";
        Log.w(TAG,status);
        later(1000*seconds);
    }
    private void releaseRetiring(){
        ui.removeCallbacks(releaseOld);
        BluetoothGatt old=retiring;
        retiring=null;
        if(old!=null)try{old.close();}catch(RuntimeException ignored){}
    }
    private void close(){close(false,false);}
    private void close(boolean waitForDisconnect,boolean disconnected){
        releaseRetiring();
        stopProbe();
        ui.removeCallbacks(afterScan);
        scannedDevice=null;
        tickAfter(0);
        ui.removeCallbacks(checkConnection);
        identifying=discovering=seen=backgroundAttempt=false;
        ui.removeCallbacks(timeout);ui.removeCallbacks(connect);
        ui.removeCallbacks(endDemo);
        demoUntil=0;
        cancelNightTest();
        BluetoothGatt old=link;
        link=null;tx=null;ready=false;frame=response=lastText=null;writing=false;
        light=on=-1;rendered=null;raster=null;
        if(wideWrite||mtuPending)wideFailed=true;
        ui.removeCallbacks(mtuTimeout);
        mtuPending=mtuAttempted=wideClock=wideWrite=false;
        profile=null;wire=null;packets.clear();payloadSize=20;
        if(cpu.isHeld())cpu.release();
        if(old!=null){
            retiring=old;
            if(!disconnected)try{old.disconnect();}catch(RuntimeException ignored){waitForDisconnect=false;}
            if(waitForDisconnect)ui.postDelayed(releaseOld,LinkPolicy.DISCONNECT_GRACE_MS);
            else releaseRetiring();
        }
    }
    private void post(BluetoothGatt g,Runnable action){
        ui.post(()->{if(g==link && active)try{action.run();}catch(RuntimeException ex){fail("Erreur Bluetooth");}});
    }
    private void identify(BluetoothGatt g){
        if(identifying||ready)return;
        ui.removeCallbacks(checkConnection);
        identifying=true;
        status="Identification du panneau…";
        Log.i(TAG,"Liaison établie, identification du panneau");
        int limit=LinkPolicy.discoveryTimeout(retries);
        deadline(limit,"Identification incomplète");
        if(owner.getSystemService(BatteryManager.class).isCharging())cpu.acquire(limit+2000);
        ui.postDelayed(()->post(g,()->{
            discovering=true;
            if(!g.discoverServices())fail("Services indisponibles");
        }),LinkPolicy.discoveryDelay(retries));
    }
    private final BluetoothGattCallback callback=new BluetoothGattCallback(){
        public void onConnectionStateChange(BluetoothGatt g,int code,int state){
            if(state==BluetoothProfile.STATE_DISCONNECTED)
                ui.post(()->{if(g==retiring)releaseRetiring();});
            post(g,()->{
                if(code!=0||state==BluetoothProfile.STATE_DISCONNECTED){fail("Liaison interrompue ("+code+")",state==BluetoothProfile.STATE_DISCONNECTED);return;}
                if(state==BluetoothProfile.STATE_CONNECTED)identify(g);
            });
        }
        public void onServicesDiscovered(BluetoothGatt g,int code){
            post(g,()->{
                if(!discovering)return;
                discovering=false;
                if(code!=0){fail("Erreur de découverte");return;}
                BluetoothGattService srv=g.getService(Panel.uuid("00fa"));
                report=Panel.inventory(g.getServices());
                PanelProfile saved=PanelProfile.stored(store.type(address));
                if(saved!=null&&saved.experimentalDriver()){
                    if(g.getServices().isEmpty()){fail("Services indisponibles");return;}
                    if(saved.cool()){
                        BluetoothGattService cool=g.getService(Panel.uuid("fff0"));
                        tx=cool==null?null:cool.getCharacteristic(Panel.uuid("fff1"));
                        if(tx==null||(tx.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE)==0){
                            unsupported("CoolLEDX FFF1");return;
                        }
                        profile=saved;
                        deadline(10000,"MTU Bluetooth");
                        if(!g.requestMtu(512))fail("MTU Bluetooth");
                    }else{
                        if(!Panel.matches(srv)){unsupported("iDotMatrix FA02/FA03");return;}
                        tx=srv.getCharacteristic(Panel.uuid("fa02"));
                        profile=saved;
                        driverReady();
                    }
                    return;
                }
                if(!Panel.matches(srv)){
                    // Empty discovery can be transient after Android replaces the app.
                    if(g.getServices().isEmpty()||store.type(address)!=0)fail("Service iPixel indisponible");
                    else unsupported("service iPixel absent");
                    return;
                }
                tx=srv.getCharacteristic(Panel.uuid("fa02"));
                BluetoothGattCharacteristic rx=srv.getCharacteristic(Panel.uuid("fa03"));
                BluetoothGattDescriptor d=rx.getDescriptor(Panel.uuid("2902"));
                if(d==null||!g.setCharacteristicNotification(rx,true)){fail("Réponses indisponibles");return;}
                Log.i(TAG,"Service iPixel détecté");
                deadline(12000,"Abonnement impossible");
                d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
                if(!g.writeDescriptor(d))fail("Abonnement impossible");
            });
        }
        public void onMtuChanged(BluetoothGatt g,int mtu,int code){
            post(g,()->{
                if(profile==PanelProfile.DEFAULT&&ready){
                    if(!mtuPending){
                        if(code==0&&mtu<CLOCK_BYTES+3)wideClock=false;
                        return;
                    }
                    ui.removeCallbacks(mtuTimeout);
                    mtuPending=false;
                    wideClock=code==0&&mtu>=CLOCK_BYTES+3;
                    Log.i(TAG,(renderedTimer?"Minuteur":"Horloge de nuit")+(wideClock?" · écriture unique":" · écriture standard"));
                    update();
                    return;
                }
                if(profile==null||!profile.cool()||ready)return;
                if(code!=0){fail("MTU Bluetooth");return;}
                payloadSize=mtu-3;
                if(payloadSize<140){unsupported("MTU Bluetooth "+mtu);return;}
                driverReady();
            });
        }
        public void onDescriptorWrite(BluetoothGatt g,BluetoothGattDescriptor d,int code){
            post(g,()->{if(code!=0)fail("Abonnement refusé");else send(PixelFrame.sync(now()));});
        }
        public void onCharacteristicWrite(BluetoothGatt g,BluetoothGattCharacteristic c,int code){
            post(g,()->{
                if(code!=0){fail("Écriture refusée");return;}
                writing=false;
                if(frame==null)return;
                if(sent<wire.length)chunk();
                else if(!packets.isEmpty()){wire=packets.remove();sent=0;chunk();}
                else if(profile!=null&&profile.experimentalDriver())written();
                else complete();
            });
        }
        public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c){
            byte[] data=c.getValue().clone();
            post(g,()->{
                if(profile!=null&&profile.experimentalDriver())return;
                if(frame==null||data.length<5||data[2]!=frame[2]||data[3]!=frame[3])return;
                response=data;complete();
            });
        }
    };
    private void identified(){
        identifying=false;
        recovery.reset();
        backgroundAttempt=retryWithAutoTransport=false;
        // Identified is not displayed. Preserve the retry budget if the
        // brightness or first display command subsequently times out.
        ready=true;
        if(cpu.isHeld())cpu.release();
    }
    private void driverReady(){
        ui.removeCallbacks(timeout);
        status="Connecté · "+profile.size()+" · "+profile.family()+" · expérimental";
        identified();
        Log.i(TAG,profile.family()+" GATT "+profile.size());
        update();
    }
    // A successful GATT write is not an iPixel firmware acknowledgement.
    private void written(){
        ui.removeCallbacks(timeout);
        if(frame[2]==4)light=frame[4]&255;
        else if(frame[2]==7)on=frame[4];
        else lastText=frame;
        health.received(false,frame[2]);
        if(health.since>=0)restored();
        wire=frame=null;
        if(cpu.isHeld())cpu.release();
        update();
    }
    private void unsupported(String reason){
        health.failure(PanelHealth.UNSUPPORTED);
        owner.unsupported(address,"Panneau incompatible · "+reason);
    }
    private void send(byte[] data){
        packets.addAll(PanelWire.encode(profile,data));
        if(profile!=null&&profile.cool()){
            // Each escaped CoolLEDX packet must fit in one acknowledged write.
            for(byte[] packet:packets)if(packet.length>payloadSize){
                unsupported("MTU Bluetooth "+(payloadSize+3));return;
            }
        }
        wire=packets.remove();
        long limit=LinkPolicy.writeTimeout(profile==PanelProfile.DEFAULT,data.length);
        cpu.acquire(limit+2000);
        health.sent();
        frame=data;sent=0;response=null;
        deadline(limit);
        chunk();
    }
    private void chunk(){
        int end=Math.min(sent+(wideWrite?CLOCK_BYTES:payloadSize),wire.length);
        boolean fast=(profile==null||!profile.cool())&&(tx.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)!=0;
        tx.setWriteType(fast?BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE:BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        tx.setValue(Arrays.copyOfRange(wire,sent,end));
        sent=end;writing=true;
        if(!link.writeCharacteristic(tx))fail("Écriture impossible");
    }
    private void complete(){
        if(writing||response==null||sent<frame.length)return;
        ui.removeCallbacks(timeout);
        int cmd=frame[2]&255, result=response[4]&255;
        if(cmd==1){
            if(response.length<11){fail("Identification incomplète");return;}
            profile=PanelProfile.identify(result);
            if(profile==null){unsupported("type iPixel 0x"+Integer.toHexString(result)+" non pris en charge");return;}
            store.identified(address,profile.type);
            identified();
            status="Connecté · "+profile.size()+(profile==PanelProfile.DEFAULT?"":" · expérimental");
            Log.i(TAG,"iPixel "+profile.size()+" confirmé");
        }else if(cmd==0?(result!=3&&result!=1):result!=1){fail("Commande refusée ("+result+")");return;}
        else if(cmd==4){light=frame[4]&255;Log.i(TAG,"Luminosité confirmée "+light);}
        else if(cmd==7){on=frame[4];Log.i(TAG,"Alimentation confirmée "+on);}
        else if(cmd==0){
            if(lastText==null||confirmedDivisor!=renderedDivisor){
                confirmedDivisor=renderedDivisor;
                Log.i(TAG,"Diviseur RVB confirmé "+confirmedDivisor);
            }
            lastText=frame;
            if(rendered==null || !TIME_SECONDS.matcher(rendered).matches() || rendered.endsWith(":00"))
                Log.i(TAG,"Texte confirmé · "+frame.length+" octets");
        }
        boolean checking=health.test==PanelHealth.IN_FLIGHT;
        health.received(true,cmd);
        if(health.since>=0)restored();
        if(checking)
            Log.i(TAG,"Diagnostic · réponse du panneau en "+health.testMs+" ms");
        boolean clock=cmd==0&&fastTimeFrame(frame);
        wideWrite=false;
        wire=frame=response=null;
        if(cpu.isHeld())cpu.release();
        if(clock&&on==1)prepareClock();
        update();
    }
    private static Calendar now(){return Calendar.getInstance(TimeZone.getDefault());}
    private final Runnable endDemo=()->{demoUntil=0;update();};
    int scrollSeconds(){
        return (int)Math.max(0,(demoUntil-SystemClock.elapsedRealtime()+999)/1000);
    }
    boolean canDisplayTest(){return ready&&canTest();}
    void test(){
        if(demoUntil!=0){
            demoUntil=0;ui.removeCallbacks(endDemo);update();return;
        }
        if(!canDisplayTest())return;
        cancelNightTest();
        demoUntil=SystemClock.elapsedRealtime()+12000;
        ui.removeCallbacks(endDemo);ui.postDelayed(endDemo,12000);update();
    }
    private volatile long nightUntil;
    private boolean compareNight;
    private String heldClock;
    private final Runnable endNight=()->{cancelNightTest();update();};
    private void cancelNightTest(){
        nightUntil=0;
        compareNight=false;heldClock=null;
        ui.removeCallbacks(endNight);
    }
    int nightTestSeconds(){
        return (int)Math.max(0,(nightUntil-SystemClock.elapsedRealtime()+999)/1000);
    }
    void nightTest(boolean start,boolean compare){
        cancelNightTest();
        if(start&&ready&&canTest()){
            demoUntil=0;
            ui.removeCallbacks(endDemo);
            compareNight=compare&&Direct.seconds(scope);
            int duration=compareNight?45000:30000;
            nightUntil=SystemClock.elapsedRealtime()+duration;
            ui.postDelayed(endNight,duration);
        }
        update();
    }
    private boolean daytimeClock(){
        String mode=scope.alerts.mode;
        return Routine.powered(scope)&&("Maison".equals(mode)||"Horloge".equals(mode)
                ||(Direct.MODE.equals(mode)&&Direct.showingClock(scope)));
    }
    private boolean canTest(){return daytimeClock()&&scope.alerts.visible(scope)==null;}
    private boolean fastTimeFrame(byte[] data){
        if(profile!=PanelProfile.DEFAULT||data.length!=CLOCK_BYTES||rendered==null)return false;
        if(renderedTimer)return rendered.matches("[0-9]{2}:[0-9]{2}(:[0-9]{2})?");
        return renderedDivisor==32&&TIME_SECONDS.matcher(rendered).matches();
    }
    private String rendered;
    private int renderedColor,renderedSpeed;
    private byte[] raster;
    String displayState(){
        if(on==0)return "sleep";
        if(on!=1||health.since<0)return "waiting";
        return profile.experimentalDriver()?"transport":"ok";
    }
    void checkPanel(){
        if(!active||!ready||link==null)return;
        health.request();
        update();
    }
    void update(){
        if(!active||!ready||link==null||frame!=null||mtuPending)return;
        long end=Direct.MODE.equals(scope.alerts.mode)?0:scope.schedule.refreshBoundary(scope);
        String mode=scope.alerts.mode;
        boolean live=Direct.MODE.equals(mode);
        if(demoUntil!=0&&!canTest())demoUntil=0;
        // An incoming alert must never switch a dim preview to daytime brightness.
        if(nightUntil!=0&&!daytimeClock())cancelNightTest();
        if(!Routine.powered(scope)||"Cours".equals(mode)||"Éteint".equals(mode)||"Arrêt manuel".equals(mode)){
            health.unavailable();
            tickAfter(0);
            rendered=null;raster=lastText=null;
            if(on!=0)send(PixelFrame.power(false));
            return;
        }
        boolean night="Nuit".equals(mode)||"Heure seule".equals(mode);
        int preview=nightTestSeconds();
        boolean dim=NightLight.dim(mode)||preview>0;
        double requested=dim?Panel.nightLevel(settings):settings.getInt("day",15);
        int level=Math.max(1,(int)requested);
        if(light!=level){send(PixelFrame.light(level));return;}
        // Serialize the check with normal writes. Reassert the current level
        // without turning the panel on, replacing its content or changing mode.
        if(health.test==PanelHealth.QUEUED&&on==1){
            health.test=PanelHealth.IN_FLIGHT;
            send(PixelFrame.light(level));return;
        }
        // Both modes use the same timed preview. A live tool cancels it above.
        if(live&&preview==0&&demoUntil==0){
            Direct.Frame f=Direct.frame(scope);
            tickAfter(f.delay,"message".equals(f.tool)||"timer".equals(f.tool));
            output(f.text,"art".equals(f.tool),1,"clock".equals(f.tool),f.timerColor,f.style);
            return;
        }
        String message=live?"":scope.schedule.panelText(mode);
        AlertPriority.Alert alert=scope.alerts.visible(scope);
        long wait=live?60000:DisplayWindow.remaining(end,System.currentTimeMillis());
        boolean brief=DisplayWindow.reminder(mode);
        if(!night&&preview==0&&alert!=null){
            message=alert.text;
            brief=true;
            wait=Math.min(wait,scope.alerts.remaining());
        }
        long demoLeft=demoUntil-SystemClock.elapsedRealtime();
        if(demoLeft>0&&canTest()){
            StringBuilder sample=new StringBuilder("Pixel Studio  •  0123456789");
            while(sample.length()*6<profile.width+32)sample.append("  •  Pixel Studio");
            message=sample.toString();
            wait=Math.min(wait,demoLeft);
            brief=true;
        }
        boolean isClock=message.isEmpty();
        if(isClock){
            Calendar n=now();
            boolean seconds=Direct.seconds(scope);
            tickAfter(Math.min(wait,LiveSession.clockDelay(seconds,n.getTimeInMillis())));
            message=Direct.clockText(n,seconds,settings.getInt("twelve",0)==1);
            if(compareNight&&seconds&&preview<=30&&preview>15){
                if(heldClock==null)heldClock=message;
                message=heldClock;
            }
        }else tickAfter(wait,brief);
        output(message,false,NightLight.divisor(requested),isClock,-1,0);
    }
    private boolean wasArt;
    private int renderedDivisor,confirmedDivisor;
    private int renderedFace,renderedStyle;
    private boolean renderedTimer;
    private void output(String message,boolean art,int divisor,boolean clock,int timerColor,int style){
        boolean timer=timerColor>=0;
        int face=clock?settings.getInt("face",0):0;
        int tint=clock?settings.getInt("clockTint",0):0;
        int color=timer?timerColor:NightLight.rgb(tint==0?settings.getInt("color",0x82dfff):tint,divisor), speed=settings.getInt("speed",40);
        renderedDivisor=divisor;
        if(style==2)speed=20;
        if(style==3)speed=90;
        if(style!=renderedStyle||face!=renderedFace||timer!=renderedTimer||art!=wasArt||!message.equals(rendered)||color!=renderedColor||speed!=renderedSpeed){
            raster=art?LiveSession.art(message,color,speed,profile):font.message(message,color,speed,profile,face,timer);
            if(style==1)PixelFrame.spectrum(raster,profile);
            renderedStyle=style;
            renderedFace=face;renderedTimer=timer;
            wasArt=art;
            rendered=message;renderedColor=color;renderedSpeed=speed;
        }
        if(!Arrays.equals(lastText,raster)){
            wideWrite=wideClock&&fastTimeFrame(raster);
            send(raster);return;
        }
        if(on!=1)send(PixelFrame.power(true));
    }
}
