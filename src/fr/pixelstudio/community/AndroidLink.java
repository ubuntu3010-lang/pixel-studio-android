package fr.pixelstudio.community;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.os.*;
import java.io.*;
import java.util.concurrent.*;
import org.json.JSONArray;

// One explicitly selected, bonded Android peer. Receiving never needs local
// notification access. This opt-in configuration is excluded from backups.
public final class AndroidLink extends Service {
    private static final String CHANNEL="androidLink";
    private static volatile AndroidLink live;
    private static SharedPreferences prefs(Context c){return c.getApplicationContext().getSharedPreferences("androidAlerts",0);}
    static int role(Context c){return prefs(c).getInt("role",0);} // 1 receives, 2 sends
    static int sending(Context c){return role(c)==2?prefs(c).getInt("share",0):0;}
    // The sending phone has one peer. Switching the open panel must never
    // change the fields or apps that were consented to when linking it.
    static PanelScope sender(Context c){
        // The sender explicitly opted into this relay. Only the receiving panel
        // decides whether to display the alert in its current mode.
        if(sending(c)==0)return null;
        int slot=prefs(c).getInt("shareSlot",0);
        for(PanelScope p:PanelScope.all(c))if(p.id==slot)return p;
        return null;
    }
    private static BluetoothDevice bonded(String address){
        BluetoothAdapter a=BluetoothAdapter.getDefaultAdapter();
        if(a==null||!a.isEnabled()||!BluetoothAdapter.checkBluetoothAddress(address))return null;
        BluetoothDevice d=a.getRemoteDevice(address);
        return d.getBondState()==BluetoothDevice.BOND_BONDED?d:null;
    }
    private static boolean candidate(Context c,BluetoothDevice d){
        if(d==null||d.getAddress().equals(Iphone.prefs(c).getString("peer","")))return false;
        BluetoothClass cl=d.getBluetoothClass();
        if(cl!=null&&cl.getMajorDeviceClass()!=BluetoothClass.Device.Major.PHONE
                &&cl.getMajorDeviceClass()!=BluetoothClass.Device.Major.UNCATEGORIZED)return false;
        // A bond alone doesn't identify the OS. Exclude known Apple devices and
        // BLE-only accessories. The session still requires a matching Pixel Studio peer.
        return d.getType()!=BluetoothDevice.DEVICE_TYPE_LE&&RelayEvent.possiblePhone(d.getName());
    }
    static String list(Context c){
        if(!Platform.allowed(c,"connect"))return "null";
        JSONArray rows=new JSONArray();
        try{
            BluetoothAdapter a=BluetoothAdapter.getDefaultAdapter();
            if(a==null||!a.isEnabled())return "null";
            for(BluetoothDevice d:a.getBondedDevices()){
                if(!candidate(c,d))continue;
                String name=AndroidAlert.clean(d.getName());
                rows.put(new JSONArray().put(d.getAddress()).put(name.isEmpty()?"Android":name));
            }
        }catch(SecurityException unavailable){return "null";}
        return rows.toString();
    }
    static String state(Context c){
        SharedPreferences p=prefs(c);
        AndroidLink link=live;
        boolean connected=link!=null&&link.ready&&link.current();
        int flags=connected?link.peerFlags:p.getInt("share",0);
        return new JSONArray().put(role(c)).put(p.getString("label",""))
            .put(connected).put(flags).put(paused(c)).toString();
    }
    private static boolean paused(Context c){return prefs(c).getBoolean("paused",false);}
    static synchronized boolean pause(Context c,boolean value){
        if(role(c)!=1||(!value&&!Platform.allowed(c,"connect")))return false;
        if(!prefs(c).edit().putBoolean("paused",value).commit())return false;
        if(value){
            AndroidLink link=live;
            if(link!=null)link.running=false;
            c.stopService(new Intent(c,AndroidLink.class));
            Alerts.remove(c,true,null);
        }else resume(c);
        return true;
    }
    static synchronized boolean forget(Context c){
        if(role(c)==0)return true;
        if(!prefs(c).edit().remove("role").remove("peer").remove("label").remove("share")
                .remove("shareSlot").remove("paused").commit())return false;
        c.stopService(new Intent(c,AndroidLink.class));
        Alerts.remove(c,true,null);
        return true;
    }
    static synchronized boolean link(Context c,String address,int flags){
        if(!Platform.allowed(c,"connect")||live!=null||role(c)!=0||AndroidNotifications.any(c)||flags<1||flags>3)return false;
        try{
            BluetoothDevice d=bonded(address);
            if(!candidate(c,d))return false;
            String name=AndroidAlert.clean(d.getName());
            if(!prefs(c).edit().putInt("role",1).remove("paused").putString("peer",address)
                    .putString("label",name.isEmpty()?"Android":name).putInt("share",flags)
                    .commit())return false;
            resume(c);
            return true;
        }catch(RuntimeException failure){
            prefs(c).edit().remove("role").remove("peer").remove("label").remove("share").remove("shareSlot").apply();
            return false;
        }
    }
    static void resume(Context c){
        if(role(c)==0||paused(c))return;
        AndroidLink link=live;
        if(link!=null&&link.running&&!link.closed)return;
        Intent intent=new Intent(c,AndroidLink.class);
        Platform.launch(c,intent,"connect");
    }
    private final Handler ui=new Handler(Looper.getMainLooper());
    private volatile boolean closed,ready,running;
    private volatile BluetoothServerSocket listener;
    private volatile BluetoothSocket socket;
    private Thread worker;
    private int direction,flags;
    private String address;
    private final ThreadPoolExecutor writes=new ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,
            new ArrayBlockingQueue<Runnable>(16),new ThreadPoolExecutor.DiscardOldestPolicy());
    @Override public IBinder onBind(Intent intent){return null;}
    @Override public int onStartCommand(Intent intent,int options,int startId){
        if(worker!=null)return START_STICKY;
        direction=role(this);
        if(direction==0||paused(this)){stopSelf();return START_NOT_STICKY;}
        address=prefs(this).getString("peer","");
        flags=prefs(this).getInt("share",0);
        Strings.init(this);
        Notification.Builder b=Platform.notice(this,CHANNEL,"Pixel Studio · Android");
        if(!Platform.foreground(this,46,b.setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle("Pixel Studio · Android")
            .setContentText(Strings.tr(direction==1?"Notifications":"Partage actif"))
            .setContentIntent(PendingIntent.getActivity(this,46,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE))
            .setVisibility(Notification.VISIBILITY_SECRET).setOngoing(true).build(),"connect"))return START_NOT_STICKY;
        running=true;live=this;
        worker=new Thread(this::runLink,"PixelAndroidLink");
        worker.start();
        return START_STICKY;
    }
    private boolean current(){
        return running&&!closed&&live==this&&!paused(this)&&direction==role(this)&&address.equals(prefs(this).getString("peer",""));
    }
    private static void close(Closeable c){if(c!=null)try{c.close();}catch(IOException ignored){}}
    private void runLink(){
        int delay=2;
        while(current()){
            try{
                BluetoothDevice peer=bonded(address);
                if(peer==null)throw new IOException();
                if(direction==1){
                    listener=BluetoothAdapter.getDefaultAdapter().listenUsingRfcommWithServiceRecord("Pixel Studio",RelayEvent.SERVICE);
                    if(!current())return;
                    socket=listener.accept();
                    close(listener);listener=null;
                }else{
                    socket=peer.createRfcommSocketToServiceRecord(RelayEvent.SERVICE);
                    if(!current())return;
                    socket.connect();
                }
                BluetoothSocket session=socket;
                if(!current()||!peer.equals(session.getRemoteDevice())||bonded(address)==null)throw new IOException();
                DataInputStream in=new DataInputStream(session.getInputStream());
                DataOutputStream out=new DataOutputStream(session.getOutputStream());
                Runnable timeout=()->close(session);
                ui.postDelayed(timeout,10000);
                try{
                    peerFlags=RelayEvent.negotiate(in,out,direction,flags);
                }finally{ui.removeCallbacks(timeout);}
                ready=true;delay=2;
                if(direction==2)in.read(); // The receiver sends no payload. EOF means reconnect.
                else while(current()){
                    RelayEvent event=RelayEvent.read(in);
                    ui.post(()->{if(session==socket&&current()&&ready)receive(event);});
                }
            }catch(IOException|RuntimeException disconnected){
                // Retry only this peer. Never log device identifiers or notification text.
            }finally{
                ready=false;writes.getQueue().clear();
                close(socket);socket=null;close(listener);listener=null;
                if(direction==1&&current())Alerts.remove(this,true,null);
            }
            if(!current())return;
            try{Thread.sleep(1000L*delay);}catch(InterruptedException stopped){return;}
            delay=Math.min(30,delay*2);
        }
    }
    private int peerFlags;
    private void receive(RelayEvent e){
        if(e.type==0){Alerts.remove(this,true,e.key());return;}
        if((flags&peerFlags&e.type)==0)return;
        boolean reminder=e.type==AndroidAlert.REMINDERS;
        String app="android:"+e.pkg,rank=reminder?AppFilters.REMINDERS:app;
        for(PanelScope p:PanelScope.all(this)){
            if(!p.alerts.eligible(p,rank)||!AppFilters.accept(p,app,e.name)){p.alerts.dismiss(true,e.key());continue;}
            String text=AndroidAlert.compose(Alerts.fields(p),reminder,e.name,e.title,e.body,Strings.tr("Rappels"));
            if(text.isEmpty())p.alerts.dismiss(true,e.key());
            else p.alerts.post(p,new AlertPriority.Alert(true,e.key(),app,rank,text,SystemClock.elapsedRealtime()));
        }
    }
    static void send(RelayEvent e){
        AndroidLink link=live;
        if(link==null||!link.ready||link.direction!=2||!link.current())return;
        if(e.type!=0&&(link.flags&link.peerFlags&e.type)==0)return;
        BluetoothSocket session=link.socket;
        if(session==null)return;
        link.writes.execute(()->{
            if(!link.current()||session!=link.socket||!link.ready)return;
            try{e.write(new DataOutputStream(session.getOutputStream()));}
            catch(IOException disconnected){close(session);}
        });
    }
    @Override public void onDestroy(){
        closed=true;ready=false;
        if(live==this)live=null;
        close(listener);close(socket);
        if(worker!=null)worker.interrupt();
        writes.shutdownNow();
        if(direction==1)Alerts.remove(this,true,null);
        super.onDestroy();
    }
}
