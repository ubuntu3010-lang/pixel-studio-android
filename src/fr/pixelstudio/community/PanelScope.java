package fr.pixelstudio.community;

import android.content.*;
import java.util.*;

// A stable, local slot binds each output to its own state. Never consult the
// currently open screen while handling a BLE callback, alarm or weather result.
final class PanelScope extends ContextWrapper {
    private static final Map<Integer,PanelScope> profiles=new HashMap<>();
    final int id;
    final Schedule schedule=new Schedule();
    final Alerts alerts=new Alerts();
    LiveSession session;
    volatile boolean retired;
    private PanelScope(Context app,int id){super(app);this.id=id;}
    public SharedPreferences getSharedPreferences(String name,int mode){
        return super.getSharedPreferences(file(name,id),mode);
    }
    static String file(String name,int id){return id==0?name:name+".panel"+id;}
    int notice(){return id==0?15:10000+id;}
    private static PanelStore store(Context c){
        return new PanelStore(c.getApplicationContext().getSharedPreferences("panel",0));
    }
    static synchronized PanelScope forAddress(Context c,String address){
        Context app=c.getApplicationContext();
        PanelStore registry=store(app);
        boolean legacy=!address.isEmpty()&&!app.getSharedPreferences("panel",0).contains("slot."+address);
        int slot=registry.profileId(address);
        PanelScope p=profiles.get(slot);
        if(p==null){p=new PanelScope(app,slot);profiles.put(slot,p);}
        if(!address.isEmpty()&&(registry.muted(address)||(legacy&&slot!=0&&!Schedule.powered(app)))){
            p.getSharedPreferences("panelPower",0).edit().putBoolean("enabled",false).apply();
            registry.mute(address,false);
        }
        return p;
    }
    static PanelScope of(Context c){
        return c instanceof PanelScope?(PanelScope)c:forAddress(c,store(c).selected());
    }
    static List<PanelScope> all(Context c){
        List<String> addresses=store(c).addresses();
        if(addresses.isEmpty())return Collections.singletonList(forAddress(c,""));
        List<PanelScope> result=new ArrayList<>();
        for(String a:addresses)result.add(forAddress(c,a));
        return result;
    }
    static boolean hasProgram(Context c){
        for(PanelScope p:all(c))if(!Direct.active(p))return true;
        return false;
    }
    static void retire(PanelScope p){
        synchronized(PanelScope.class){p.retired=true;profiles.remove(p.id);}
        p.schedule.cancel(p);
        p.alerts.reset();
    }
}
