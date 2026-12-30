package fr.pixelstudio.community;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

// Shared by the Android listener and ANCS. No notification text is persisted.
// The main looper serializes posts, dismissals, expiry and source disconnects.
final class Alerts {
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final AlertPriority pending=new AlertPriority();
    private volatile AlertPriority.Alert shown;
    private volatile long shownUntil;
    volatile String mode="";
    private final Runnable discard=pending::clear;
    private final Runnable hide=()->{shown=null;LedService.changed();};
    private void main(Runnable action){
        if(Looper.myLooper()==ui.getLooper())action.run();else ui.post(action);
    }
    private void clearPending(){ui.removeCallbacks(discard);pending.clear();}
    private void clearShown(){ui.removeCallbacks(hide);hide.run();}
    static String order(Context c){
        return AlertPriority.upgraded(c.getSharedPreferences("routine",0).getString("order",AlertPriority.DEFAULT));
    }
    // Keep the existing preference keys and rank identifiers on upgrades.
    static boolean deferEnabled(Context c){return c.getSharedPreferences("iphone",0).getBoolean("deferMorning",true);}
    static int fields(Context c){return c.getSharedPreferences("iphone",0).getInt("fields",Ancs.APP);}
    static boolean setFields(Context c,int fields){
        if(fields<1||fields>7||!c.getSharedPreferences("iphone",0).edit().putInt("fields",fields).commit())return false;
        PanelScope.of(c).alerts.reset();
        return true;
    }
    void reset(){
        main(()->{clearPending();clearShown();});
    }
    private boolean silent(Context c){
        return PanelScope.of(c).retired||mode.isEmpty()||"Nuit".equals(mode)||"Éteint".equals(mode)
            ||"Heure seule".equals(mode)||"Arrêt manuel".equals(mode)||!Routine.powered(c)
            ||(Direct.MODE.equals(mode)&&Direct.alertWindow(c,SystemClock.elapsedRealtime())==0)
            ||("Coucher".equals(mode)&&Routine.bedtimeNight(c));
    }
    private boolean allowed(Context c,String rank){
        return !silent(c)&&(Direct.MODE.equals(mode)||AlertPriority.wins(order(c),mode,rank));
    }
    boolean eligible(Context c,String rank){
        return allowed(c,rank)||(!silent(c)&&AlertPriority.protectedMode(mode)&&deferEnabled(c));
    }
    private boolean outranked(Context c,AlertPriority.Alert a){
        AlertPriority.Alert current=shown;
        return current!=null&&!current.kind().equals(a.kind())&&AlertPriority.wins(order(c),a.kind(),current.rank);
    }
    long remaining(){return DisplayWindow.remaining(shownUntil,SystemClock.elapsedRealtime());}
    AlertPriority.Alert visible(Context c){
        AlertPriority.Alert a=shown;
        return a!=null&&SystemClock.elapsedRealtime()<shownUntil&&allowed(c,a.rank)&&AppFilters.enabled(c,a.app)?a:null;
    }
    void changeMode(Context c,String next){
        boolean switched=Direct.MODE.equals(mode)!=Direct.MODE.equals(next);
        mode=next;
        main(()->{
            // Never replay a deferred morning notification when switching to Live.
            if(switched){clearPending();clearShown();return;}
            if(silent(c)){clearPending();clearShown();return;}
            if(shown!=null&&!allowed(c,shown.rank))clearShown();
            AlertPriority.Alert a=pending.peek();
            if(a==null)return;
            boolean display=allowed(c,a.rank)&&!outranked(c,a);
            if(pending.transition(mode,display,SystemClock.elapsedRealtime())!=null
                    &&deferEnabled(c)&&AppFilters.enabled(c,a.app))show(c,a);
        });
    }
    void filtersChanged(Context c){
        main(()->{
            AlertPriority.Alert a=pending.peek();
            if(a!=null&&(!deferEnabled(c)||!AppFilters.enabled(c,a.app)))clearPending();
            if(shown!=null&&!AppFilters.enabled(c,shown.app))clearShown();
        });
    }
    void post(Context c,AlertPriority.Alert a){
        if(a.text.isEmpty()||!eligible(c,a.rank)||!AppFilters.enabled(c,a.app)||outranked(c,a))return;
        if(allowed(c,a.rank)){show(c,a);return;}
        clearPending();
        pending.defer(a);
        ui.postDelayed(discard,AlertPriority.MAX_AGE);
    }
    private void show(Context c,AlertPriority.Alert a){
        clearPending();
        long now=SystemClock.elapsedRealtime();
        long window=Direct.MODE.equals(mode)?Direct.alertWindow(c,now):DisplayWindow.BRIEF_MS;
        if(window==0)return;
        // Repeated updates of the same notification cannot extend its deadline.
        if(shown==null||!shown.matches(a.android,a.key)||!shown.app.equals(a.app))
            shownUntil=now+window;
        shown=a;
        ui.removeCallbacks(hide);
        ui.postDelayed(hide,Math.max(0,shownUntil-now));
        LedService.changed();
    }
    // A disconnected source must never remove another source's alert.
    static void remove(Context context,boolean android,String key){
        for(PanelScope p:PanelScope.all(context))p.alerts.dismiss(android,key);
    }
    void dismiss(boolean android,String key){
        main(()->{
            if(shown!=null&&shown.matches(android,key))clearShown();
            AlertPriority.Alert a=pending.peek();
            if(a!=null&&a.matches(android,key))clearPending();
        });
    }
}
