package fr.pixelstudio.community;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import java.util.Calendar;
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
    // Consent belongs to this panel and stays local, like the notification sources.
    static boolean notifications(Context c){return prefs(c).getBoolean("notifications",false);}
    static boolean setNotifications(Context c,boolean enabled){
        if(!prefs(c).edit().putBoolean("notifications",enabled).commit())return false;
        if(!enabled&&active(c))PanelScope.of(c).alerts.reset();
        return true;
    }
    static synchronized long alertWindow(Context c,long now){
        return notifications(c)?load(c).alertWindow(now):0;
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
        if("art".equals(s.tool)&&PanelArt.read(s.pixels)==null
            && !s.animation(s.pixels,SystemClock.elapsedRealtime()))s.select("clock");
        if("timer".equals(s.tool))s.focus=p.getInt("focus",0);
        s.left=p.getInt("left",0);s.right=p.getInt("right",0);
        s.base=p.getLong("base",0);s.total=p.getLong("total",s.base);s.started=p.getLong("started",0);
        if(s.frames!=null && (p.getInt("boot",-2)!=boot(c)||s.started>SystemClock.elapsedRealtime()))
            s.started=SystemClock.elapsedRealtime();
        s.running=p.getBoolean("running",false);
        if(s.running && (p.getInt("boot",-2)!=boot(c)||SystemClock.elapsedRealtime()<s.started))
            s.select("clock");
        profile.session=s;
        return s;
    }
    // Shared clock preference. Do not select the clock or reset an active timer.
    static synchronized boolean showingClock(Context c){
        LiveSession s=load(c);
        s.advance(SystemClock.elapsedRealtime());
        return "clock".equals(s.tool)&&s.message.isEmpty();
    }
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
        // An explicit command immediately gives control back to the user.
        PanelScope.of(c).alerts.reset();
        persist(c,s).apply();
        LedService.changed();
        return true;
    }
    private static SharedPreferences.Editor persist(Context c,LiveSession s){
        // Never persist the temporary message.
        return prefs(c).edit().putString("tool",s.tool).putBoolean("seconds",s.seconds)
            .putLong("total",s.total).putLong("started",s.started).putLong("base",s.base).putBoolean("running",s.running)
            .putInt("boot",boot(c)).putInt("left",s.left).putInt("right",s.right)
            .putInt("focus",s.focus).putString("pixels",s.pixels);
    }
    static final class Frame {
        final String tool,text,source;
        final long delay;
        final long remaining;
        final int timerColor,style;
        Frame(LiveSession s,long now,PanelScope scope){
            Alerts alerts=scope.alerts;
            s.advance(now);
            AlertPriority.Alert alert=MODE.equals(alerts.mode)?alerts.visible(scope):null;
            style=alert==null&&!s.message.isEmpty()?s.style:0;
            if(alert!=null){
                remaining=timerColor=-1;
                source=alert.android?"Android":"iPhone";
                tool="message";
                text=alert.text;
                delay=alerts.remaining();
                return;
            }
            source="";
            tool=s.message.isEmpty()?s.tool:"message";
            delay=s.nextChange(now,System.currentTimeMillis());
            remaining=tool.equals("timer")?s.value(now):-1;
            timerColor=remaining<0?-1:LiveSession.timerColor(
                s.focus>0?(s.focus%2==0?0x55efb0:0xffae56):
                scope.getSharedPreferences("panel",0).getInt("color",0x82dfff),remaining,s.running);
            if(remaining==0){
                text=prefs(scope).getString("signal","00:00");
            }else if(tool.equals("clock")){
                Calendar n=Calendar.getInstance();
                text=clockText(n,s.seconds,scope.getSharedPreferences("panel",0).getInt("twelve",0)==1);
            }else text=s.text(now,"");
        }
    }
    static String clockText(Calendar n,boolean seconds,boolean twelve){
        return String.format(Locale.ROOT,seconds?"%02d:%02d:%02d":"%02d:%02d",
            LiveSession.hour(n.get(Calendar.HOUR_OF_DAY),twelve),n.get(Calendar.MINUTE),n.get(Calendar.SECOND));
    }
    static String signal(Context c){return prefs(c).getString("signal","00:00");}
    static boolean signal(Context c,String value){
        if(value==null||value.trim().isEmpty()||value.length()>24||value.matches("(?s).*\\p{Cntrl}.*"))return false;
        if(!prefs(c).edit().putString("signal",value.trim()).commit())return false;
        LedService.changed();return true;
    }
    static synchronized Frame frame(Context c){return new Frame(load(c),SystemClock.elapsedRealtime(),PanelScope.of(c));}
    static synchronized String snapshot(Context c){
        LiveSession session=load(c);
        Frame frame=frame(c);
        return new JSONArray().put(frame.tool).put(frame.text).put(session.running)
            .put(session.seconds).put(session.left).put(session.right).put(session.tool).put(frame.delay).put(frame.source)
            .put(frame.remaining).put(session.total).put(frame.timerColor)
            .put(session.focus).put(frame.style).put(session.frames!=null).toString();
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
            if(!enabled)Routine.resumeContent(c,current);
        }
    }
}
