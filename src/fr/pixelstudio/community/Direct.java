package fr.pixelstudio.community;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;

final class Direct {
    static final String MODE="Direct";
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("direct",0);}
    static boolean active(Context c){
        SharedPreferences p=prefs(c);
        if(!p.contains("enabled")){
            // Preserve existing routines on update. A new install opens on the clock.
            boolean fresh=!c.getSharedPreferences("routine",0).contains("routine28")
                && !c.getSharedPreferences("routine",0).contains("settings");
            p.edit().putBoolean("enabled",fresh).apply();
        }
        return p.getBoolean("enabled",true);
    }
    private static int boot(Context c){
        return android.provider.Settings.Global.getInt(c.getContentResolver(),"boot_count",-1);
    }
    private static LiveSession load(Context c){
        PanelScope profile=PanelScope.of(c);
        if(profile.session!=null)return profile.session;
        LiveSession s=new LiveSession();
        SharedPreferences p=prefs(c);
        s.tool=p.getString("tool","clock");
        s.seconds=p.getBoolean("seconds",true);
        s.pixels=p.getString("pixels","");
        if("art".equals(s.tool)&&PanelArt.read(s.pixels)==null)s.select("clock");
        s.left=p.getInt("left",0);s.right=p.getInt("right",0);
        s.base=p.getLong("base",0);s.started=p.getLong("started",0);
        s.running=p.getBoolean("running",false);
        if(s.running && (p.getInt("boot",-2)!=boot(c)||SystemClock.elapsedRealtime()<s.started))
            s.select("clock");
        profile.session=s;
        return s;
    }
    // Shared clock preference. Do not select the clock or reset an active timer.
    static synchronized boolean seconds(Context c){return load(c).seconds;}
    static synchronized boolean setSeconds(Context c,boolean value){
        if(!prefs(c).edit().putBoolean("seconds",value).commit())return false;
        restoreSeconds(c,value);
        LedService.changed();
        return true;
    }
    static synchronized void restoreSeconds(Context c,boolean value){load(c).seconds=value;}
    static synchronized boolean command(Context c,String key,String value){
        if(!active(c)||key==null||value==null)return false;
        LiveSession s=load(c);
        if(!s.command(key,value,SystemClock.elapsedRealtime()))return false;
        persist(c,s).apply();
        LedService.changed();
        return true;
    }
    private static SharedPreferences.Editor persist(Context c,LiveSession s){
        // Never persist the temporary message.
        return prefs(c).edit().putString("tool",s.tool).putBoolean("seconds",s.seconds)
            .putLong("started",s.started).putLong("base",s.base).putBoolean("running",s.running)
            .putInt("boot",boot(c)).putInt("left",s.left).putInt("right",s.right)
            .putString("pixels",s.pixels);
    }
    static final class Frame {
        final String tool,text;
        final long delay;
        Frame(LiveSession s,long now){
            s.advance(now);
            tool=s.message.isEmpty()?s.tool:"message";
            delay=s.nextChange(now,System.currentTimeMillis());
            String clock=tool.equals("clock")?new SimpleDateFormat("HH:mm:ss",Locale.ROOT).format(new Date()):"";
            text=s.text(now,clock);
        }
    }
    static synchronized Frame frame(Context c){return new Frame(load(c),SystemClock.elapsedRealtime());}
    static synchronized String snapshot(Context c){
        LiveSession session=load(c);
        Frame frame=frame(c);
        return new JSONArray().put(frame.tool).put(frame.text).put(session.running)
            .put(session.seconds).put(session.left).put(session.right).put(session.tool).put(frame.delay).toString();
    }
    static void switchMode(Context c,boolean enabled){
        synchronized(Routine.class){
            if(active(c)==enabled)return;
            synchronized(Direct.class){
                LiveSession s=load(c);
                if(!enabled)s.suspend(SystemClock.elapsedRealtime());
                persist(c,s).putBoolean("enabled",enabled).apply();
            }
            c.getSystemService(android.app.NotificationManager.class).cancel(PanelScope.of(c).notice());
            String current=Routine.schedule(c);
            if(!enabled){
                Iphone.resume(c);
                Routine.resumeContent(c,current);
            }
        }
    }
}
