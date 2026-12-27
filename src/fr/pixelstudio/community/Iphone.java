package fr.pixelstudio.community;

import android.app.*;
import android.content.*;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.os.*;
import java.util.*;

public final class Iphone extends Service implements Ancs.Sink {
    private static final UUID PIXEL=UUID.fromString("50584950-1976-45ac-9700-616e63730001");
    private static final UUID SERVICE=UUID.fromString("7905f431-b5ce-4e99-a40f-4b1e122d00d0");
    private static final UUID SOURCE=UUID.fromString("9fbf120d-6301-42d9-8c58-25e699a21dbd");
    private static final UUID DATA=UUID.fromString("22eac6e9-24d6-4bb5-be44-b36ace7c7bfb");
    private static final UUID CONTROL=UUID.fromString("69d1d8f3-45e1-49a8-9821-9bbdfdaad9d9");
    private static final UUID CCC=UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    static volatile String status="Déconnecté", label="", mode="";
    static volatile boolean running,confirm;
    private static volatile Iphone active;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private BluetoothLeAdvertiser advertiser;
    private BluetoothGattServer server;
    private BluetoothGatt client;
    private BluetoothDevice peer;
    private BluetoothGattCharacteristic control;
    private Ancs parser=new Ancs(this);
    private boolean closed,writing,ready;
    private byte[] waiting;
    private final AlertPriority priority=new AlertPriority();
    private final Runnable discard=priority::clear;
    private void clearPending(){
        ui.removeCallbacks(discard);
        priority.clear();
    }
    static boolean deferEnabled(Context c){return prefs(c).getBoolean("deferMorning",true);}
    private int shown;
    private String shownApp;
    static String shownKind(){
        Iphone i=active;
        return AlertPriority.kind(i==null?null:i.shownApp);
    }
    static String order(Context c){
        return AlertPriority.upgraded(c.getSharedPreferences("routine",0).getString("order",AlertPriority.DEFAULT));
    }
    private boolean silent(){
        return "Nuit".equals(mode) || "Éteint".equals(mode) || "Heure seule".equals(mode)
            || "Arrêt manuel".equals(mode) || !Routine.powered(this)
            || ("Coucher".equals(mode) && Routine.bedtimeNight(this));
    }
    static int notificationFields(Context c){return prefs(c).getInt("fields",Ancs.APP);}
    static boolean setFields(Context c,int fields){
        if(fields<1||fields>7)return false;
        if(!prefs(c).edit().putInt("fields",fields).commit())return false;
        Iphone i=active;
        if(i!=null)i.post(()->{
            i.parser.discardDetails();
            i.clearPending();
            if(!label.isEmpty()&&!AppFilters.REMINDERS.equals(i.shownApp)){
                i.ui.removeCallbacks(i.hide);
                i.hide.run();
            }
        });
        return true;
    }
    private boolean eligible(String app){
        return !silent() && (allowed(app) || (AlertPriority.protectedMode(mode)&&deferEnabled(this)));
    }
    public int fields(String app,String name){
        if(silent() || !AppFilters.accept(this,app,name) || !eligible(app))return 0;
        return notificationFields(this);
    }
    public boolean remindersEnabled(){return eligible(AppFilters.REMINDERS) && AppFilters.enabled(this,AppFilters.REMINDERS);}
    static void filtersChanged(){
        Iphone i=active;
        if(i!=null)i.post(()->{
            AlertPriority.Alert alert=i.priority.peek();
            if(alert!=null && (!deferEnabled(i)||!AppFilters.enabled(i,alert.app)))i.clearPending();
            if(!label.isEmpty()&&!AppFilters.enabled(i,i.shownApp)){
                i.ui.removeCallbacks(i.hide);
                i.hide.run();
            }
        });
    }
    private final Runnable expire=()->end("Délai dépassé");
    private final Runnable hide=()->{label="";notice();};
    private void post(Runnable action){ui.post(()->{
        if(!closed)try{action.run();}catch(RuntimeException e){end("Bluetooth indisponible");}
    });}
    static void changeMode(String value){
        mode=value;
        Iphone i=active;
        if(i==null)return;
        if(Looper.myLooper()==i.ui.getLooper())i.applyMode();
        else i.post(i::applyMode);
    }
    private void applyMode(){
        if(!label.isEmpty()&&!allowed(shownApp)){
            ui.removeCallbacks(hide);
            hide.run();
        }
        AlertPriority.Alert pending=priority.peek();
        if(pending==null)return;
        boolean visible=allowed(pending.app) && !outRanked(pending.app);
        AlertPriority.Alert next=priority.transition(mode,visible,SystemClock.elapsedRealtime());
        if(next!=null && deferEnabled(this) && AppFilters.enabled(this,next.app)){
            ui.removeCallbacks(discard);
            showAlert(next);
        }
    }
    private boolean outRanked(String app){
        return !label.isEmpty() && !AlertPriority.kind(shownApp).equals(AlertPriority.kind(app))
            && AlertPriority.wins(order(this),AlertPriority.kind(app),shownApp);
    }
    private boolean allowed(String app){
        if(silent())return false;
        return AlertPriority.wins(order(this),mode,app)||
            ("Cours".equals(mode)&&getSharedPreferences("routine",0).getString("returned","").equals(today()));
    }
    static String today(){
        java.text.SimpleDateFormat f=new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.ROOT);
        f.setTimeZone(TimeZone.getDefault());
        return f.format(new Date());
    }
    static boolean visibleAlert(){
        Iphone i=active;
        return i!=null && !label.isEmpty() && i.allowed(i.shownApp);
    }
    private void notice(){
        LedService.changed();
        if(closed)return;
        Notification n=new Notification.Builder(this).setSmallIcon(android.R.drawable.stat_notify_chat)
          .setContentTitle("Pixel Studio · iPhone").setContentText(Strings.tr(status))
          .setContentIntent(PendingIntent.getActivity(this,41,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE))
          .setOnlyAlertOnce(true).setVisibility(Notification.VISIBILITY_SECRET).setShowWhen(false).build();
        startForeground(41,n);
    }
    private void state(String value){status=value;notice();}
    private void timeout(long ms){ui.removeCallbacks(expire);if(ms>0)ui.postDelayed(expire,ms);}
    @Override public IBinder onBind(Intent i){return null;}
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("iphone",0);}
    static void resume(Context c){
        if(!running && prefs(c).getBoolean("auto",false))
            c.startService(new Intent(c,Iphone.class).setAction("resume"));
    }
    private boolean automatic, retrying, linked;
    private int attempts;
    private final Runnable restart=()->post(this::advertise);
    private void resetLink(){
        clearPending();
        ui.removeCallbacks(expire);
        ui.removeCallbacks(hide);
        ui.removeCallbacks(restart);
        label="";
        LedService.changed();
        parser=new Ancs(this);
        waiting=null;
        control=null;
        linked=ready=writing=confirm=false;
        BluetoothGatt old=client;
        client=null;
        if(old!=null)try{old.disconnect();old.close();}catch(RuntimeException ignored){}
        if(advertiser!=null)try{advertiser.stopAdvertising(adv);}catch(RuntimeException ignored){}
        if(server!=null)try{server.close();}catch(RuntimeException ignored){}
        server=null;
        advertiser=null;
        peer=null;
    }
    private void forget(String reason){
        prefs(this).edit().clear().apply();
        automatic=false;
        end(reason);
    }
    @Override public int onStartCommand(Intent intent,int flags,int id){
        Strings.init(this);
        boolean resume=intent==null||"resume".equals(intent.getAction());
        if(resume && !prefs(this).getBoolean("auto",false)){if(!running)stopSelf();return START_NOT_STICKY;}
        if(intent!=null && "allow".equals(intent.getAction())){
            if(confirm && peer!=null && !closed){
                confirm=false;
                post(()->{
                    state("Jumelage · Vérifie les codes sur les deux appareils");
                    timeout(90000);
                    if(peer.getBondState()==BluetoothDevice.BOND_BONDED)connect();
                    else if(peer.getBondState()!=BluetoothDevice.BOND_BONDING && !peer.createBond())end("Jumelage impossible");
                });
            }else if(!running)stopSelf();
        }else if(!running){
            running=true;
            active=this;
            automatic=prefs(this).getBoolean("auto",false);
            IntentFilter filter=new IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
            filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
            registerReceiver(bond,filter);
            Routine.schedule(this);
            state("Préparation du Bluetooth…");
            if(!automatic)timeout(90000);
            post(this::advertise);
        }
        return automatic?START_STICKY:START_NOT_STICKY;
    }
    private void advertise(){
        retrying=false;
        BluetoothManager manager=getSystemService(BluetoothManager.class);
        BluetoothAdapter a=manager.getAdapter();
        if(a==null || !a.isEnabled()){end("Active le Bluetooth");return;}
        if(automatic){
            String address=prefs(this).getString("peer","");
            if(!BluetoothAdapter.checkBluetoothAddress(address)){forget("Jumelage manquant");return;}
            peer=a.getRemoteDevice(address);
            if(peer.getBondState()!=BluetoothDevice.BOND_BONDED){end("Jumelage indisponible");return;}
            state("Reconnexion · En attente de l’iPhone");
            connect();
            if(client==null)return;
        }
        advertiser=a.getBluetoothLeAdvertiser();
        if(advertiser==null){if(automatic)return;end("Annonce Bluetooth indisponible");return;}
        server=manager.openGattServer(this,incoming);
        if(server==null){if(automatic)return;end("Serveur Bluetooth indisponible");return;}
        BluetoothGattService service=new BluetoothGattService(PIXEL,0);
        service.addCharacteristic(new BluetoothGattCharacteristic(UUID.fromString("50584950-1976-45ac-9700-616e63730002"),
          BluetoothGattCharacteristic.PROPERTY_READ,BluetoothGattCharacteristic.PERMISSION_READ));
        if(!server.addService(service)&&!automatic)end("Service Bluetooth indisponible");
    }
    private final AdvertiseCallback adv=new AdvertiseCallback(){
        public void onStartSuccess(AdvertiseSettings settings){post(()->{if(peer==null)state("Visible 90 s · Pixel Studio");});}
        public void onStartFailure(int error){post(()->{if(!automatic)end("Annonce impossible · "+error);});}
    };
    private final BluetoothGattServerCallback incoming=new BluetoothGattServerCallback(){
        public void onServiceAdded(int result,BluetoothGattService s){post(()->{
            if(server==null||ready||retrying)return;
            if(result!=0){if(!automatic)end("Service refusé");return;}
            AdvertiseSettings cfg=new AdvertiseSettings.Builder().setConnectable(true).setTimeout(automatic?0:90000)
              .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_BALANCED).build();
            AdvertiseData data=new AdvertiseData.Builder().addServiceUuid(new ParcelUuid(PIXEL)).build();
            AdvertiseData scan=new AdvertiseData.Builder().addServiceData(new ParcelUuid(UUID.fromString("0000ffff-0000-1000-8000-00805f9b34fb")),
                "Pixel Studio".getBytes(java.nio.charset.StandardCharsets.UTF_8)).build();
            advertiser.startAdvertising(cfg,data,automatic?null:scan,adv);
        });}
        public void onCharacteristicReadRequest(BluetoothDevice d,int id,int offset,BluetoothGattCharacteristic ch){
            post(()->server.sendResponse(d,id,offset==0?0:BluetoothGatt.GATT_INVALID_OFFSET,offset,
                "Pixel Studio".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        }
        public void onConnectionStateChange(BluetoothDevice d,int result,int connection){post(()->{
            if(server==null||retrying)return;
            if(connection==BluetoothProfile.STATE_CONNECTED && result==0){
                if(automatic){
                    if(!d.equals(peer)){server.cancelConnection(d);return;}
                    // Android 7 can report an inbound link only to the server.
                    // Attach a direct client if the background one did not attach.
                    BluetoothGatt pending=client;
                    ui.postDelayed(()->post(()->{
                        if(linked||client!=pending||peer==null||!peer.equals(d))return;
                        client=null;
                        if(pending!=null)pending.close();
                        state("Reconnexion · Liaison entrante");
                        timeout(35000);
                        client=peer.connectGatt(Iphone.this,false,callback,BluetoothDevice.TRANSPORT_LE);
                        if(client==null)end("Connexion impossible");
                    }),1800);
                    return;
                }
                if(peer!=null){if(!peer.equals(d))server.cancelConnection(d);return;}
                advertiser.stopAdvertising(adv);
                peer=d;
                confirm=true;
                state("Connexion reçue · Confirme uniquement si tu viens de connecter ton iPhone");
                timeout(60000);
            }else if(d.equals(peer) && client==null)end("iPhone déconnecté");
        });}
    };
    private final BroadcastReceiver bond=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){
            if(BluetoothAdapter.ACTION_STATE_CHANGED.equals(i.getAction())){
                if(closed||!automatic)return;
                int bt=i.getIntExtra(BluetoothAdapter.EXTRA_STATE,0);
                if(bt==BluetoothAdapter.STATE_TURNING_OFF || bt==BluetoothAdapter.STATE_OFF){
                    retrying=true;resetLink();state("Bluetooth désactivé · Reprise automatique");
                }else if(bt==BluetoothAdapter.STATE_ON && retrying){
                    ui.removeCallbacks(restart);ui.postDelayed(restart,1500);
                }
                return;
            }
            BluetoothDevice d=i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
            if(peer==null||!peer.equals(d)||confirm||closed)return;
            int value=i.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE,0);
            if(value==BluetoothDevice.BOND_BONDED)post(Iphone.this::connect);
            if(value==BluetoothDevice.BOND_NONE)forget("Jumelage annulé");
        }
    };
    private void connect(){
        if(client!=null)return;
        if(!automatic)state("Recherche du service Apple…");
        else timeout(120000);
        client=peer.connectGatt(this,automatic,callback,BluetoothDevice.TRANSPORT_LE);
        if(client==null)end("Connexion impossible");
    }
    private void subscribe(BluetoothGattCharacteristic ch){
        BluetoothGattDescriptor d=ch==null?null:ch.getDescriptor(CCC);
        if(d==null||!client.setCharacteristicNotification(ch,true)||
            !d.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)||!client.writeDescriptor(d))
            end("Abonnement Apple impossible");
    }
    private final BluetoothGattCallback callback=new BluetoothGattCallback(){
        public void onConnectionStateChange(BluetoothGatt g,int result,int connection){post(()->{
            if(g!=client)return;
            if(result!=0||connection==BluetoothProfile.STATE_DISCONNECTED)end("Liaison interrompue");
            else if(connection==BluetoothProfile.STATE_CONNECTED && !linked){
                linked=true;
                if(advertiser!=null)advertiser.stopAdvertising(adv);
                state("Recherche du service Apple…");
                timeout(60000);
                ui.postDelayed(()->post(()->{
                    if(client==g&&!g.discoverServices())end("Découverte impossible");
                }),automatic?2500:0);
            }
        });}
        public void onServicesDiscovered(BluetoothGatt g,int result){post(()->{
            if(g!=client)return;
            BluetoothGattService s=g.getService(SERVICE);
            if(result!=0||s==null|| (control=s.getCharacteristic(CONTROL))==null){
                end("Service Apple absent · Vérifie le partage des notifications et réessaie");return;
            }
            state("Autorise les notifications sur l’iPhone");
            subscribe(s.getCharacteristic(DATA));
        });}
        public void onDescriptorWrite(BluetoothGatt g,BluetoothGattDescriptor d,int result){post(()->{
            if(g!=client)return;
            if(result!=0){end("Abonnement Apple interrompu · "+result);return;}
            if(DATA.equals(d.getCharacteristic().getUuid()))subscribe(g.getService(SERVICE).getCharacteristic(SOURCE));
            else {
                ready=true;attempts=0;timeout(0);
                if(peer.getBondState()==BluetoothDevice.BOND_BONDED){
                    automatic=true;
                    prefs(Iphone.this).edit().putString("peer",peer.getAddress()).putBoolean("auto",true).apply();
                }
                state("iPhone connecté");send();
            }
        });}
        public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c){
            byte[] data=c.getValue().clone();
            post(()->{
            if(g!=client)return;if(SOURCE.equals(c.getUuid()))parser.event(data);else if(DATA.equals(c.getUuid()))parser.fragment(data);});
        }
        public void onCharacteristicWrite(BluetoothGatt g,BluetoothGattCharacteristic ch,int result){post(()->{
            if(g!=client)return;
            writing=false;
            if(result>=0xA0 && result<=0xA3)parser.unavailable();
            else if(result!=0)end("Lecture Apple refusée · "+result);
            else send();
        });}
    };
    public void request(byte[] bytes){waiting=bytes;send();}
    private void send(){
        if(!ready||writing||waiting==null)return;
        timeout(15000);
        writing=true;
        control.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        control.setValue(waiting);
        waiting=null;
        if(!client.writeCharacteristic(control))invalid();
    }
    public void invalid(){end("Réponse Apple non reconnue");}
    public void display(int id,String app,String text){
        timeout(0);
        if(silent() || !AppFilters.enabled(this,app))return;
        AlertPriority.Alert alert=new AlertPriority.Alert(id,app,text,SystemClock.elapsedRealtime());
        if(outRanked(app))return;
        if(allowed(app)){
            clearPending();
            showAlert(alert);
        }else if(AlertPriority.protectedMode(mode) && deferEnabled(this)){
            clearPending();
            priority.defer(alert);
            ui.postDelayed(discard,AlertPriority.MAX_AGE);
        }
    }
    private void showAlert(AlertPriority.Alert alert){
        shownApp=alert.app;
        shown=alert.id;
        label="com.apple.reminders".equals(alert.app)&&alert.text.startsWith("Rappels")?Strings.tr("Rappels")+alert.text.substring(7):alert.text;
        notice();
        ui.removeCallbacks(hide);
        ui.postDelayed(hide,30000);
    }
    public void remove(int id){
        priority.remove(id);
        if(id==shown && !label.isEmpty()){
            ui.removeCallbacks(hide);
            hide.run();
        }
    }
    public void complete(){timeout(0);}
    private void end(String message){
        if(closed||retrying)return;
        if(automatic && prefs(this).getBoolean("auto",false)){
            retrying=true;
            resetLink();
            long wait=Math.min(60000,3000L << Math.min(attempts++,5));
            state("Reconnexion dans "+wait/1000+" s · "+message);
            ui.postDelayed(restart,wait);
        }else {status=message;closed=true;stopSelf();}
    }
    @Override public void onDestroy(){
        if(active==this){
            if(!closed)status="Déconnecté";
            closed=true;
            active=null;running=false;confirm=false;label="";
            ui.removeCallbacksAndMessages(null);
            unregisterReceiver(bond);
            resetLink();
            stopForeground(true);
        }
        super.onDestroy();
    }
}
