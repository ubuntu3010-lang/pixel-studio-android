package fr.pixelstudio.community;

import android.app.*;
import android.bluetooth.*;
import android.content.*;
import android.os.*;
import java.util.*;

// One foreground service owns independent BLE sessions. Reconcile by address
// so scanning, adding or suspending one device never tears down another.
public final class LedService extends Service {
    private static volatile LedService live;
    private static final Handler ui=new Handler(Looper.getMainLooper());
    private final Map<String,PanelLink> links=new java.util.concurrent.ConcurrentHashMap<>();
    private SharedPreferences settings;
    private PanelStore store;
    private static final Map<String,String> errors=new HashMap<>();
    private static PanelStore store(Context c){return new PanelStore(c.getApplicationContext().getSharedPreferences("panel",0));}
    static boolean isPanel(Context c,String address){
        return link(address)!=null||store(c).addresses().contains(address);
    }
    static boolean automatic(Context c){return store(c).any();}
    static PanelLink link(String address){
        LedService s=live;
        return s==null?null:s.links.get(address);
    }
    static String error(String address){return errors.get(address);}
    static boolean anyReady(){
        LedService s=live;
        if(s!=null)for(PanelLink p:s.links.values())if(p.ready&&p.health.since>=0)return true;
        return false;
    }
    static void resume(Context c){
        if(live==null&&automatic(c))Platform.launch(c,new Intent(c,LedService.class),"connect");
    }
    private final Runnable refresh=()->{
        if(live==this)for(PanelLink p:links.values())p.update();
    };
    static void changed(){
        LedService s=live;
        if(s!=null){ui.removeCallbacks(s.refresh);ui.post(s.refresh);}
    }
    static void configure(Context c,String address){
        errors.remove(address);
        LedService s=live;
        if(s!=null)s.reconcile();
        else resume(c);
    }
    void unsupported(String address,String reason){
        errors.put(address,reason);
        store.enable(address,false);
        reconcile();
    }
    private void reconcile(){
        store.reconcile(links,(a,delay)->{
            PanelLink p=new PanelLink(this,a,settings);
            p.startSaved(delay);
            return p;
        },PanelLink::dispose);
        if(links.isEmpty())stopSelf();
    }
    private final BroadcastReceiver radio=new BroadcastReceiver(){
        public void onReceive(Context c,Intent i){
            int state=i.getIntExtra(BluetoothAdapter.EXTRA_STATE,-1);
            for(PanelLink p:links.values())p.radio(state);
        }
    };
    public IBinder onBind(Intent i){return null;}
    public void onCreate(){
        super.onCreate();
        Strings.init(this);
        settings=getSharedPreferences("panel",0);store=new PanelStore(settings);
        live=this;
        Platform.listen(this,radio,new IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED));
    }
    private Notification panelNotice(){
        int count=0;
        for(PanelLink p:links.values())if(p.prolonged)count++;
        return Platform.notice(this,"panel",Strings.tr("Panneau LED")).setContentTitle("Pixel Studio · "+Strings.tr("Panneau LED"))
            .setOnlyAlertOnce(true)
            .setContentText(count==0?"Pixel Studio":Strings.tr("Déconnexion prolongée")+" · "+count)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(PendingIntent.getActivity(this,42,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE))
            .setPriority(Notification.PRIORITY_LOW).setShowWhen(false).setVisibility(Notification.VISIBILITY_SECRET).build();
    }
    void outageChanged(){
        if(live!=this||!Platform.notifications(this))return;
        try{getSystemService(NotificationManager.class).notify(42,panelNotice());}
        catch(SecurityException ignored){}
    }
    public int onStartCommand(Intent intent,int flags,int id){
        if(!store.any()){stopSelf();return START_NOT_STICKY;}
        if(!Platform.foreground(this,42,panelNotice(),"connect"))return START_NOT_STICKY;
        Routine.scheduleAll(this);
        reconcile();
        return START_STICKY;
    }
    public void onDestroy(){
        if(live==this)live=null;
        unregisterReceiver(radio);
        ui.removeCallbacks(refresh);
        for(PanelLink p:links.values())p.dispose();
        links.clear();
        stopForeground(true);
        super.onDestroy();
    }
}
