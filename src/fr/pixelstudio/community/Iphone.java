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
    static volatile String status="Déconnecté";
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
    static String diagnosticState(Context c){
        Iphone service=active;
        if(service!=null&&running&&!service.closed)return service.ready?"ok":confirm?"confirm":"waiting";
        SharedPreferences saved=prefs(c);
        if(!saved.getBoolean("auto",false))return saved.contains("peer")?"paused":"unused";
        return Platform.allowed(c,"iphone")?"idle":"denied";
    }
    static void discardDetails(){
        Iphone i=active;
        if(i!=null)i.parser.discardDetails();
    }
    public int fields(String app,String name){
        int fields=0;
        for(PanelScope p:PanelScope.all(this))
            if(p.alerts.eligible(p,app)&&AppFilters.accept(p,app,name))fields|=Alerts.fields(p);
        return fields;
    }
    // ANCS fetches the union once. Never send that combined string to a panel.
    public void details(int id,String app,int available,String name,String title,String body){
        for(PanelScope p:PanelScope.all(this)){
            int fields=available&Alerts.fields(p);
            if(fields!=0&&p.alerts.eligible(p,app)&&AppFilters.enabled(p,app)){
                String text=Ancs.composeFields(fields,name,title,body);
                p.alerts.post(p,new AlertPriority.Alert(id,app,text,SystemClock.elapsedRealtime()));
            }
        }
    }
    public boolean remindersEnabled(){
        for(PanelScope p:PanelScope.all(this))
            if(p.alerts.eligible(p,AppFilters.REMINDERS)&&AppFilters.enabled(p,AppFilters.REMINDERS))return true;
        return false;
    }
    private final Runnable expire=()->end("Délai dépassé");
    private void post(Runnable action){ui.post(()->{
        if(!closed)try{action.run();}catch(RuntimeException e){end("Bluetooth indisponible");}
    });}
    static String today(){
        java.text.SimpleDateFormat f=new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.ROOT);
        f.setTimeZone(TimeZone.getDefault());
        return f.format(new Date());
    }
    private void notice(){
        LedService.changed();
        if(closed)return;
        Notification n=Platform.notice(this,"iphone","iPhone").setSmallIcon(android.R.drawable.stat_notify_chat)
          .setContentTitle("Pixel Studio · iPhone").setContentText(Strings.tr(status))
          .setContentIntent(PendingIntent.getActivity(this,41,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE))
          .setOnlyAlertOnce(true).setVisibility(Notification.VISIBILITY_SECRET).setShowWhen(false).build();
        Platform.foreground(this,41,n,"iphone");
    }
    private void state(String value){status=value;notice();}
    private void timeout(long ms){ui.removeCallbacks(expire);if(ms>0)ui.postDelayed(expire,ms);}
    @Override public IBinder onBind(Intent i){return null;}
    static SharedPreferences prefs(Context c){return c.getApplicationContext().getSharedPreferences("iphone",0);}
    static void resume(Context c){
        if(!running && prefs(c).getBoolean("auto",false))
            Platform.launch(c,new Intent(c,Iphone.class).setAction("resume"),"iphone");
    }
    // A previous OS bond can survive the loss of the app's local pairing.
    // Offer manual recovery only for a single, already bonded BLE iPhone.
    // Android may also have a separate Classic record for the same phone.
    static BluetoothDevice bondedPhone(Context c){
        if(!Platform.allowed(c,"connect")||prefs(c).contains("peer"))return null;
        try{
            BluetoothAdapter a=BluetoothAdapter.getDefaultAdapter();
            if(a==null||!a.isEnabled())return null;
            BluetoothDevice found=null;
            for(BluetoothDevice d:a.getBondedDevices()){
                int type=d.getType();
                if(type!=BluetoothDevice.DEVICE_TYPE_LE&&type!=BluetoothDevice.DEVICE_TYPE_DUAL)continue;
                String name=d.getName();
                if(name==null||!name.toLowerCase(Locale.ROOT).contains("iphone")
                        ||d.getBondState()!=BluetoothDevice.BOND_BONDED||LedService.isPanel(c,d.getAddress()))continue;
                if(found!=null)return null;
                found=d;
            }
            return found;
        }catch(SecurityException unavailable){return null;}
    }
    private BluetoothDevice recovering;
    private boolean automatic, retrying, linked;
    private int attempts;
    private final Runnable restart=()->post(this::advertise);
    private long waitUntil;
    private final Runnable initialLink=()->post(this::waitForPanel);
    private boolean serviceReady;
    private void startRadios(){
        waitUntil=SystemClock.elapsedRealtime()+LinkPolicy.PANEL_WINDOW_MS;
        ui.removeCallbacks(initialLink);
        // A server also sees outbound GATT connections on some Android stacks.
        // Defer server registration itself until the panel has had its window.
        post(this::waitForPanel);
    }
    static void releasePanel(BluetoothDevice device){
        Iphone service=active;
        if(service==null||service.server==null||service.closed||device.equals(service.peer))return;
        try{
            if(LedService.isPanel(service,device.getAddress()))
                service.server.cancelConnection(device);
        }catch(RuntimeException ignored){ /* The radio may already be down. */ }
    }
    private void waitForPanel(){
        int delay=LinkPolicy.phoneDelay(automatic&&LedService.automatic(this),LedService.anyReady(),
                waitUntil-SystemClock.elapsedRealtime());
        if(delay>0)ui.postDelayed(initialLink,delay);
        else advertise();
    }
    private void resetLink(){
        Alerts.remove(this,false,null);
        ui.removeCallbacks(expire);
        ui.removeCallbacks(restart);
        ui.removeCallbacks(initialLink);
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
        advertiser=null;serviceReady=false;
        peer=null;
    }
    private void forget(String reason){
        prefs(this).edit().remove("peer").remove("auto").apply();
        automatic=false;
        end(reason);
    }
    @Override public int onStartCommand(Intent intent,int flags,int id){
        Strings.init(this);
        if(!Platform.allowed(this,"iphone")){stopSelf();return START_NOT_STICKY;}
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
            boolean recover=intent!=null&&"recover".equals(intent.getAction());
            if(recover)recovering=bondedPhone(this);
            automatic=recovering!=null||prefs(this).getBoolean("auto",false);
            IntentFilter filter=new IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
            filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
            Platform.listen(this,bond,filter);
            Routine.scheduleAll(this);
            state("Préparation du Bluetooth…");
            if(recover&&recovering==null){end("Jumelage indisponible");return START_NOT_STICKY;}
            if(!automatic)timeout(90000);
            startRadios();
        }
        return automatic?START_STICKY:START_NOT_STICKY;
    }
    private void advertise(){
        retrying=false;
        BluetoothManager manager=getSystemService(BluetoothManager.class);
        BluetoothAdapter a=manager.getAdapter();
        if(a==null || !a.isEnabled()){end("Active le Bluetooth");return;}
        if(automatic){
            String address=recovering!=null?recovering.getAddress():prefs(this).getString("peer","");
            if(!BluetoothAdapter.checkBluetoothAddress(address)){forget("Jumelage manquant");return;}
            peer=a.getRemoteDevice(address);
            if(peer.getBondState()!=BluetoothDevice.BOND_BONDED){end("Jumelage indisponible");return;}
            state("Reconnexion · En attente de l’iPhone");
            connect();
            if(client==null)return;
        }
        if(server==null)registerService(manager,a);
        else if(serviceReady)beginAdvertising();
    }
    private void registerService(BluetoothManager manager,BluetoothAdapter a){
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
            serviceReady=true;
            if(!automatic||peer!=null)beginAdvertising();
        });}
        public void onCharacteristicReadRequest(BluetoothDevice d,int id,int offset,BluetoothGattCharacteristic ch){
            post(()->{if(server!=null)server.sendResponse(d,id,offset==0?0:BluetoothGatt.GATT_INVALID_OFFSET,offset,
                "Pixel Studio".getBytes(java.nio.charset.StandardCharsets.UTF_8));});
        }
        public void onConnectionStateChange(BluetoothDevice d,int result,int connection){post(()->{
            if(server==null||retrying||(automatic&&peer==null))return;
            // Keep panel connections outside the iPhone pairing flow.
            if(LedService.isPanel(Iphone.this,d.getAddress()))return;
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
    private void beginAdvertising(){
            if(linked||ready||server==null||advertiser==null)return;
            AdvertiseSettings cfg=new AdvertiseSettings.Builder().setConnectable(true).setTimeout(automatic?0:90000)
              .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_BALANCED).build();
            AdvertiseData data=new AdvertiseData.Builder().addServiceUuid(new ParcelUuid(PIXEL)).build();
            AdvertiseData scan=new AdvertiseData.Builder().addServiceData(new ParcelUuid(UUID.fromString("0000ffff-0000-1000-8000-00805f9b34fb")),
                "Pixel Studio".getBytes(java.nio.charset.StandardCharsets.UTF_8)).build();
            advertiser.startAdvertising(cfg,data,automatic?null:scan,adv);
    }
    private final BroadcastReceiver bond=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){
            if(BluetoothAdapter.ACTION_STATE_CHANGED.equals(i.getAction())){
                if(closed||!automatic)return;
                int bt=i.getIntExtra(BluetoothAdapter.EXTRA_STATE,0);
                if(bt==BluetoothAdapter.STATE_TURNING_OFF || bt==BluetoothAdapter.STATE_OFF){
                    retrying=true;resetLink();state("Bluetooth désactivé · Reprise automatique");
                }else if(bt==BluetoothAdapter.STATE_ON && retrying){
                    ui.removeCallbacks(restart);retrying=false;startRadios();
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
                    recovering=null;
                    prefs(Iphone.this).edit().putString("peer",peer.getAddress()).putBoolean("auto",true).apply();
                }
                android.util.Log.i("PixelSystem","ANCS subscribed");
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
        if(AppFilters.REMINDERS.equals(app)&&text.startsWith("Rappels"))text=Strings.tr("Rappels")+text.substring(7);
        for(PanelScope p:PanelScope.all(this))p.alerts.post(p,new AlertPriority.Alert(id,app,text,SystemClock.elapsedRealtime()));
    }
    public void remove(int id){Alerts.remove(this,false,String.valueOf(id));}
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
            active=null;running=false;confirm=false;
            ui.removeCallbacksAndMessages(null);
            unregisterReceiver(bond);
            resetLink();
            stopForeground(true);
        }
        super.onDestroy();
    }
}
