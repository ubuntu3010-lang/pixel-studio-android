package fr.pixelstudio.community;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.os.*;
import android.util.Log;
import java.util.*;

// One GATT session independent of the WebView. Only one command in flight.
// Each acknowledgement triggers a fresh snapshot, never a backlog of alerts.
public final class LedService extends Service {
    private static volatile LedService live;
    private static final Handler ui=new Handler(Looper.getMainLooper());
    private static final String TAG="PixelLED";
    static String status="Déconnecté", report="";
    static boolean ready;
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("panel",0);}
    static boolean automatic(Context c){return prefs(c).getBoolean("auto",false);}
    static void resume(Context c){
        if(live==null && automatic(c))c.startService(new Intent(c,LedService.class));
    }
    static void changed(){
        LedService s=live;
        if(s!=null){ui.removeCallbacks(s.refresh);ui.post(s.refresh);}
    }
    static void select(Context c,String address){
        prefs(c).edit().putString("address",address).putBoolean("auto",true).apply();
        status="Connexion…";
        c.startService(new Intent(c,LedService.class));
    }
    static void pause(Context c,boolean forget){
        SharedPreferences.Editor e=prefs(c).edit().putBoolean("auto",false);
        if(forget)e.remove("address").remove("type");
        e.apply();
        status="Déconnecté";
        ready=false;
        if(live!=null)live.close();
        c.stopService(new Intent(c,LedService.class));
    }
    private final BluetoothAdapter adapter=BluetoothAdapter.getDefaultAdapter();
    private BluetoothGatt link;
    private BluetoothGattCharacteristic tx;
    private SharedPreferences settings;
    private PanelText font;
    private PanelProfile profile;
    private int retries,light=-1,on=-1;
    private byte[] frame,response,lastText;
    private boolean writing;
    private int sent;
    private PowerManager.WakeLock cpu,clockLock;
    private long renewAt;
    private final Runnable clockTick=this::update;
    private void ticking(boolean enabled){
        ui.removeCallbacks(clockTick);
        if(!enabled){
            if(clockLock.isHeld())clockLock.release();
            return;
        }
        // While charging, keep the CPU awake only during a live clock, with a bounded lease.
        long now=SystemClock.elapsedRealtime();
        if(now>=renewAt||!clockLock.isHeld()){
            boolean charging=getSystemService(BatteryManager.class).isCharging();
            if(charging){clockLock.acquire(90000);renewAt=now+60000;}
            else if(clockLock.isHeld())clockLock.release();
        }
        ui.postDelayed(clockTick,1000L-System.currentTimeMillis()%1000L+3);
    }
    private long demoUntil;
    private final Runnable connect=this::open, timeout=()->fail("Délai dépassé");
    private final Runnable refresh=this::update;
    private final BroadcastReceiver radio=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){
            int state=i.getIntExtra(BluetoothAdapter.EXTRA_STATE,-1);
            if(state==BluetoothAdapter.STATE_ON){retries=0;later(1500);}
            if(state==BluetoothAdapter.STATE_TURNING_OFF){close();status="Bluetooth désactivé";}
        }
    };
    public IBinder onBind(Intent i){return null;}
    public void onCreate(){
        super.onCreate();
        Strings.init(this);
        live=this;
        settings=prefs(this);
        font=new PanelText(this);
        cpu=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"PixelStudio:led");
        cpu.setReferenceCounted(false);
        clockLock=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"PixelStudio:seconds");
        clockLock.setReferenceCounted(false);
        registerReceiver(radio,new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED));
    }
    public int onStartCommand(Intent intent,int flags,int id){
        if(!automatic(this)){stopSelf();return START_NOT_STICKY;}
        Notification n=new Notification.Builder(this).setContentTitle("Pixel Studio · "+Strings.tr("Panneau LED"))
            .setContentText(Strings.tr("Automatique")).setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(PendingIntent.getActivity(this,42,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE))
            .setPriority(Notification.PRIORITY_MIN).setShowWhen(false).setVisibility(Notification.VISIBILITY_SECRET).build();
        startForeground(42,n);
        String mode=Routine.schedule(this);
        if(intent==null || !ready)Routine.resumeContent(this,mode);
        if(link==null)later(800);
        return START_STICKY;
    }
    public void onDestroy(){
        if(live==this)live=null;
        unregisterReceiver(radio);
        close();
        stopForeground(true);
        super.onDestroy();
    }
    private void later(long delay){
        ui.removeCallbacks(connect);
        ui.postDelayed(connect,delay);
    }
    private void deadline(long ms){
        ui.removeCallbacks(timeout);
        ui.postDelayed(timeout,ms);
    }
    private void open(){
        if(live!=this||link!=null||!automatic(this))return;
        if(adapter==null||!adapter.isEnabled()){status="Bluetooth désactivé";return;}
        String address=settings.getString("address","");
        if(!BluetoothAdapter.checkBluetoothAddress(address)){pause(this,true);return;}
        status="Connexion…";
        try{
            link=adapter.getRemoteDevice(address).connectGatt(this,false,callback,BluetoothDevice.TRANSPORT_LE);
            if(link==null)fail("Connexion impossible");else deadline(38000);
        }catch(RuntimeException e){fail("Bluetooth indisponible");}
    }
    private void fail(String why){
        close();
        if(!automatic(this)||live!=this)return;
        long seconds=Math.min(60,3L<<Math.min(5,retries++));
        status=why+" · Nouvel essai dans "+seconds+" s";
        Log.w(TAG,status);
        later(1000*seconds);
    }
    private void close(){
        ticking(false);
        ui.removeCallbacks(timeout);ui.removeCallbacks(connect);ui.removeCallbacks(refresh);
        ui.removeCallbacks(endDemo);
        demoUntil=0;
        BluetoothGatt old=link;
        link=null;tx=null;ready=false;frame=response=lastText=null;writing=false;
        light=on=-1;rendered=null;raster=null;
        if(cpu.isHeld())cpu.release();
        if(old!=null){
            try{old.disconnect();}catch(RuntimeException ignored){}
            old.close();
        }
    }
    private void post(BluetoothGatt g,Runnable action){
        ui.post(()->{if(g==link && live==this)try{action.run();}catch(RuntimeException ex){fail("Erreur Bluetooth");}});
    }
    private final BluetoothGattCallback callback=new BluetoothGattCallback(){
        public void onConnectionStateChange(BluetoothGatt g,int code,int state){
            post(g,()->{
                if(code!=0||state==BluetoothProfile.STATE_DISCONNECTED){fail("Liaison interrompue ("+code+")");return;}
                if(state==BluetoothProfile.STATE_CONNECTED){
                    status="Identification du panneau…";deadline(15000);
                    ui.postDelayed(()->post(g,()->{if(!g.discoverServices())fail("Services indisponibles");}),600);
                }
            });
        }
        public void onServicesDiscovered(BluetoothGatt g,int code){
            post(g,()->{
                if(code!=0){fail("Erreur de découverte");return;}
                BluetoothGattService srv=g.getService(Panel.uuid("00fa"));
                report=Panel.inventory(g.getServices());
                if(!Panel.matches(srv)){unsupported("service iPixel absent");return;}
                tx=srv.getCharacteristic(Panel.uuid("fa02"));
                BluetoothGattCharacteristic rx=srv.getCharacteristic(Panel.uuid("fa03"));
                BluetoothGattDescriptor d=rx.getDescriptor(Panel.uuid("2902"));
                if(d==null||!g.setCharacteristicNotification(rx,true)){fail("Réponses indisponibles");return;}
                d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE);
                if(!g.writeDescriptor(d))fail("Abonnement impossible");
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
                if(sent<frame.length)chunk();else complete();
            });
        }
        public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c){
            byte[] data=c.getValue().clone();
            post(g,()->{
                if(frame==null||data.length<5||data[2]!=frame[2]||data[3]!=frame[3])return;
                response=data;complete();
            });
        }
    };
    private void unsupported(String reason){
        pause(this,true);
        status="Panneau incompatible · "+reason;
    }
    private void send(byte[] data){
        long limit=data.length>5100?52000:24000;
        cpu.acquire(limit+2000);
        frame=data;sent=0;response=null;
        deadline(limit);
        chunk();
    }
    private void chunk(){
        int end=Math.min(sent+20,frame.length);
        boolean fast=(tx.getProperties()&BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)!=0;
        tx.setWriteType(fast?BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE:BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        tx.setValue(Arrays.copyOfRange(frame,sent,end));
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
            settings.edit().putInt("type",profile.type).apply();
            ready=true;retries=0;
            status="Connecté · "+profile.size()+(profile==PanelProfile.DEFAULT?"":" · expérimental");
            Log.i(TAG,"iPixel "+profile.size()+" confirmé");
        }else if(cmd==0?(result!=3&&result!=1):result!=1){fail("Commande refusée ("+result+")");return;}
        else if(cmd==4){light=frame[4]&255;Log.i(TAG,"Luminosité confirmée "+light);}
        else if(cmd==7){on=frame[4];Log.i(TAG,"Alimentation confirmée "+on);}
        else if(cmd==0){
            lastText=frame;
            if(rendered==null || !rendered.matches("[0-9]{2}:[0-9]{2}:[0-9]{2}") || rendered.endsWith(":00"))
                Log.i(TAG,"Texte confirmé · "+frame.length+" octets");
        }
        frame=response=null;
        if(cpu.isHeld())cpu.release();
        update();
    }
    private static Calendar now(){return Calendar.getInstance(TimeZone.getDefault());}
    private final Runnable endDemo=()->{demoUntil=0;changed();};
    static void test(){
        ui.post(()->{
            LedService s=live;
            if(s==null||!ready||!s.canTest())return;
            s.demoUntil=SystemClock.elapsedRealtime()+12000;
            ui.removeCallbacks(s.endDemo);ui.postDelayed(s.endDemo,12000);changed();
        });
    }
    private boolean canTest(){return Routine.powered(this)&&("Maison".equals(Iphone.mode)||"Horloge".equals(Iphone.mode))&&Iphone.label.isEmpty();}
    private String rendered;
    private int renderedColor,renderedSpeed;
    private byte[] raster;
    private void update(){
        if(live!=this||!ready||link==null||frame!=null)return;
        String mode=Iphone.mode;
        if(!canTest())demoUntil=0;
        if(!Routine.powered(this)||"Cours".equals(mode)||"Éteint".equals(mode)||"Arrêt manuel".equals(mode)){
            ticking(false);
            rendered=null;raster=lastText=null;
            if(on!=0)send(PixelFrame.power(false));
            return;
        }
        boolean night="Nuit".equals(mode)||"Heure seule".equals(mode);
        int level=settings.getInt(night?"night":"day",night?1:15);
        if(light!=level){send(PixelFrame.light(level));return;}
        Calendar n=now();
        String message=Routine.panelText(mode);
        if(!night&&Iphone.visibleAlert())message=Iphone.label;
        if(canTest()&&SystemClock.elapsedRealtime()<demoUntil)message="Pixel Studio  •  "+Strings.tr("Ciel dégagé")+"  •  18 °C";
        ticking(message.isEmpty());
        if(message.isEmpty())message=String.format(Locale.ROOT,"%02d:%02d:%02d",n.get(Calendar.HOUR_OF_DAY),n.get(Calendar.MINUTE),n.get(Calendar.SECOND));
        int color=settings.getInt("color",0x82dfff), speed=settings.getInt("speed",40);
        if(!message.equals(rendered)||color!=renderedColor||speed!=renderedSpeed){
            raster=font.message(message,color,speed,profile);
            rendered=message;renderedColor=color;renderedSpeed=speed;
        }
        if(!Arrays.equals(lastText,raster)){send(raster);return;}
        if(on!=1)send(PixelFrame.power(true));
    }
}
