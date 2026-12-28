package fr.pixelstudio.community;

import android.content.*;

// Every device gets a distinct PendingIntent request code, including after boot.
// Slot zero retains the legacy alarm identity so updating does not duplicate it.
public final class Routine extends BroadcastReceiver {
    static final String TICK="fr.pixelstudio.community.ROUTINE";
    static boolean isClock(String mode){return Schedule.isClock(mode);}
    static boolean powered(Context c){return Schedule.powered(c);}
    static boolean bedtimeNight(Context c){return Schedule.bedtimeNight(c);}
    static String effective(Context c,String current){return Schedule.effective(c,current);}
    static boolean power(Context c,boolean on){return PanelScope.of(c).schedule.power(c,on);}
    static String schedule(Context c){
        PanelScope p=PanelScope.of(c);
        return p.schedule.schedule(p);
    }
    static void resumeContent(Context c,String mode){
        PanelScope p=PanelScope.of(c);
        p.schedule.resumeContent(p,mode);
    }
    static void scheduleAll(Context c){
        for(PanelScope p:PanelScope.all(c)){
            String mode=p.schedule.schedule(p);
            p.schedule.resumeContent(p,mode);
        }
    }
    @Override public void onReceive(Context c,Intent intent){
        if(!TICK.equals(intent.getAction())){
            scheduleAll(c);Iphone.resume(c);AndroidLink.resume(c);return;
        }
        int id=intent.getIntExtra("slot",0);
        for(PanelScope p:PanelScope.all(c))if(p.id==id){
            p.schedule.receive(p,intent,this);
            return;
        }
    }
}
