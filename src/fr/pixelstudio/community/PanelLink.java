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
    private boolean active=true;
    volatile boolean ready;
    String status="Connexion…",report="";
    PanelLink(LedService owner,String address,SharedPreferences settings){
        this.owner=owner;this.address=address;scope=PanelScope.forAddress(owner,address);
        this.settings=scope.getSharedPreferences("panel",0);
        store=new PanelStore(settings);
        font=new PanelText(owner);
        PowerManager manager=owner.getSystemService(PowerManager.class);
        cpu=manager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"PixelStudio:led");
        cpu.setReferenceCounted(false);
        clockLock=manager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"PixelStudio:seconds");
        clockLock.setReferenceCounted(false);
    }
    void start(long delay){later(delay);}
    void dispose(){active=false;close();ui.removeCallbacksAndMessages(null);}
    void radio(int state){
        if(state==BluetoothAdapter.STATE_ON){retries=0;recovery.reset();later(1500);}
        if(state==BluetoothAdapter.STATE_TURNING_OFF||state==BluetoothAdapter.STATE_OFF){
            close();status="Bluetooth désactivé";
        }
    }
    private final BluetoothAdapter adapter=BluetoothAdapter.getDefaultAdapter();
    private final LinkPolicy.Recovery recovery=new LinkPolicy.Recovery();
    private boolean identifying,discovering,seen;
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
    private boolean writing;
    private int sent;
    private PowerManager.WakeLock cpu,clockLock;
    private long renewAt;
    private final Runnable clockTick=this::update;
    private void tickAfter(long delay){tickAfter(delay,false);}
    private void tickAfter(long delay,boolean transientText){
        ui.removeCallbacks(clockTick);
        if(delay<=0){
            if(clockLock.isHeld())clockLock.release();
            return;
        }
        // Short messages need a bounded lease even on battery. Long scheduled
        // text uses the same charging policy as the clock and a system alarm.
        long now=SystemClock.elapsedRealtime();
        if(transientText){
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
        if(seen&&!ready&&!identifying)recovery.failedIdentification();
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
        if(!active||link!=null||probe!=null)return;
        releaseRetiring();
        if(!Platform.allowed(owner,"connect")){status="Accès requis";return;}
        if(adapter==null||!adapter.isEnabled()){status="Bluetooth désactivé";return;}
        if(!BluetoothAdapter.checkBluetoothAddress(address)){unsupported("adresse");return;}
        // After a timeout, refresh Android's BLE discovery for this device only.
        // Never silently switch to a different panel. Keep direct GATT as fallback.
        if(!recovery.pending()&&retries>0&&probeSaved(address))return;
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
                        connectSaved();
                    });
                }
                @Override public void onScanFailed(int code){
                    ui.post(()->{if(probe==this){stopProbe();connectSaved();}});
                }
            };
            status="Recherche…";
            scanner.startScan(Collections.singletonList(new ScanFilter.Builder().setDeviceAddress(address).build()),
                    new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),probe);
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
    private void connectSaved(){
        if(!active||link!=null||probe!=null)return;
        status="Connexion…";
        try{
            boolean background=recovery.take();
            if(background)Log.i(TAG,"Reprise automatique Android après identification bloquée");
            link=adapter.getRemoteDevice(address).connectGatt(owner,background,callback,BluetoothDevice.TRANSPORT_LE);
            if(link==null)fail("Connexion impossible");
            else deadline(background?LinkPolicy.AUTO_CONNECT_MS:LinkPolicy.connectionTimeout(retries));
        }catch(RuntimeException e){fail("Bluetooth indisponible");}
    }
    private void fail(String why){
        boolean stalled=identifying;
        if(stalled)recovery.failedIdentification();
        close(stalled);
        if(!active)return;
        int seconds=LinkPolicy.retrySeconds(retries++);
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
    private void close(){close(false);}
    private void close(boolean waitForDisconnect){
        releaseRetiring();
        stopProbe();
        tickAfter(0);
        identifying=discovering=seen=false;
        ui.removeCallbacks(timeout);ui.removeCallbacks(connect);
        ui.removeCallbacks(endDemo);
        demoUntil=0;
        cancelNightTest();
        BluetoothGatt old=link;
        link=null;tx=null;ready=false;frame=response=lastText=null;writing=false;
        light=on=-1;rendered=null;raster=null;
        profile=null;wire=null;packets.clear();payloadSize=20;
        if(cpu.isHeld())cpu.release();
        if(old!=null){
            retiring=old;
            try{old.disconnect();}catch(RuntimeException ignored){waitForDisconnect=false;}
            if(waitForDisconnect)ui.postDelayed(releaseOld,LinkPolicy.DISCONNECT_GRACE_MS);
            else releaseRetiring();
        }
    }
    private void post(BluetoothGatt g,Runnable action){
        ui.post(()->{if(g==link && active)try{action.run();}catch(RuntimeException ex){fail("Erreur Bluetooth");}});
    }
    private final BluetoothGattCallback callback=new BluetoothGattCallback(){
        public void onConnectionStateChange(BluetoothGatt g,int code,int state){
            if(state==BluetoothProfile.STATE_DISCONNECTED)
                ui.post(()->{if(g==retiring)releaseRetiring();});
            post(g,()->{
                if(code!=0||state==BluetoothProfile.STATE_DISCONNECTED){fail("Liaison interrompue ("+code+")");return;}
                if(state==BluetoothProfile.STATE_CONNECTED&&!identifying&&!ready){
                    identifying=true;
                    status="Identification du panneau…";
                    Log.i(TAG,"Liaison établie, identification du panneau");
                    int limit=LinkPolicy.discoveryTimeout(retries);
                    if(owner.getSystemService(BatteryManager.class).isCharging())cpu.acquire(limit+2000);
                    deadline(limit,"Identification incomplète");
                    ui.postDelayed(()->post(g,()->{
                        discovering=true;
                        if(!g.discoverServices())fail("Services indisponibles");
                    }),
                        LinkPolicy.discoveryDelay(retries));
                }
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
        ready=true;retries=0;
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
        wire=frame=null;
        if(cpu.isHeld())cpu.release();
        update();
    }
    private void unsupported(String reason){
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
        frame=data;sent=0;response=null;
        deadline(limit);
        chunk();
    }
    private void chunk(){
        int end=Math.min(sent+payloadSize,wire.length);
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
            if(rendered==null || !rendered.matches("[0-9]{2}:[0-9]{2}:[0-9]{2}") || rendered.endsWith(":00"))
                Log.i(TAG,"Texte confirmé · "+frame.length+" octets");
        }
        wire=frame=response=null;
        if(cpu.isHeld())cpu.release();
        update();
    }
    private static Calendar now(){return Calendar.getInstance(TimeZone.getDefault());}
    private final Runnable endDemo=()->{demoUntil=0;update();};
    void test(){
        if(!ready||!canTest())return;
        cancelNightTest();
        demoUntil=SystemClock.elapsedRealtime()+12000;
        ui.removeCallbacks(endDemo);ui.postDelayed(endDemo,12000);update();
    }
    private volatile long nightUntil;
    private final Runnable endNight=()->{nightUntil=0;update();};
    private void cancelNightTest(){
        nightUntil=0;
        ui.removeCallbacks(endNight);
    }
    int nightTestSeconds(){
        return (int)Math.max(0,(nightUntil-SystemClock.elapsedRealtime()+999)/1000);
    }
    void nightTest(boolean start){
        cancelNightTest();
        if(start&&ready&&canTest()){
            demoUntil=0;
            ui.removeCallbacks(endDemo);
            nightUntil=SystemClock.elapsedRealtime()+30000;
            ui.postDelayed(endNight,30000);
        }
        update();
    }
    private boolean canTest(){return Routine.powered(scope)&&("Maison".equals(scope.alerts.mode)||"Horloge".equals(scope.alerts.mode))&&scope.alerts.visible(scope)==null;}
    private String rendered;
    private int renderedColor,renderedSpeed;
    private byte[] raster;
    void update(){
        if(!active||!ready||link==null||frame!=null)return;
        long end=Direct.MODE.equals(scope.alerts.mode)?0:scope.schedule.refreshBoundary(scope);
        String mode=scope.alerts.mode;
        if(!canTest()){
            demoUntil=0;
            if(nightUntil!=0)cancelNightTest();
        }
        if(!Routine.powered(scope)||"Cours".equals(mode)||"Éteint".equals(mode)||"Arrêt manuel".equals(mode)){
            tickAfter(0);
            rendered=null;raster=lastText=null;
            if(on!=0)send(PixelFrame.power(false));
            return;
        }
        boolean night="Nuit".equals(mode)||"Heure seule".equals(mode);
        boolean dim=NightLight.dim(mode)||nightTestSeconds()>0;
        double requested=dim?Panel.nightLevel(settings):settings.getInt("day",15);
        int level=Math.max(1,(int)requested);
        if(light!=level){send(PixelFrame.light(level));return;}
        if(Direct.MODE.equals(mode)){
            Direct.Frame f=Direct.frame(scope);
            tickAfter(f.delay,"message".equals(f.tool));
            output(f.text,"art".equals(f.tool),1);
            return;
        }
        String message=scope.schedule.panelText(mode);
        AlertPriority.Alert alert=scope.alerts.visible(scope);
        long wait=DisplayWindow.remaining(end,System.currentTimeMillis());
        boolean brief=DisplayWindow.reminder(mode);
        if(!night&&alert!=null){
            message=alert.text;
            brief=true;
            wait=Math.min(wait,scope.alerts.remaining());
        }
        long demoLeft=demoUntil-SystemClock.elapsedRealtime();
        if(canTest()&&demoLeft>0){
            message="Pixel Studio  •  "+Strings.tr("Ciel dégagé")+"  •  18 °C";
            wait=Math.min(wait,demoLeft);
            brief=true;
        }
        if(message.isEmpty()){
            Calendar n=now();
            boolean seconds=Direct.seconds(scope);
            tickAfter(Math.min(wait,LiveSession.clockDelay(seconds,n.getTimeInMillis())));
            message=String.format(Locale.ROOT,seconds?"%02d:%02d:%02d":"%02d:%02d",
                n.get(Calendar.HOUR_OF_DAY),n.get(Calendar.MINUTE),n.get(Calendar.SECOND));
        }else tickAfter(wait,brief);
        output(message,false,NightLight.divisor(requested));
    }
    private boolean wasArt;
    private int renderedDivisor,confirmedDivisor;
    private void output(String message,boolean art,int divisor){
        int color=NightLight.rgb(settings.getInt("color",0x82dfff),divisor), speed=settings.getInt("speed",40);
        renderedDivisor=divisor;
        if(art!=wasArt||!message.equals(rendered)||color!=renderedColor||speed!=renderedSpeed){
            raster=art?LiveSession.art(message,color,speed,profile):font.message(message,color,speed,profile);
            wasArt=art;
            rendered=message;renderedColor=color;renderedSpeed=speed;
        }
        if(!Arrays.equals(lastText,raster)){send(raster);return;}
        if(on!=1)send(PixelFrame.power(true));
    }
}
