package fr.pixelstudio.community;

import android.app.Notification;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

// System-bound, opt-in. Never enumerate existing notifications on reconnect.
public final class AndroidNotifications extends NotificationListenerService {
    private static volatile AndroidNotifications connected;
    static int options(Context c){return c.getSharedPreferences("androidAlerts",0).getInt("sources",0);}
    static boolean any(Context c){
        for(PanelScope p:PanelScope.all(c))if(options(p)!=0)return true;
        return false;
    }
    static boolean configure(Context c,int value){
        if(value<0||value>3||AndroidLink.role(c)!=0)return false;
        if(!c.getSharedPreferences("androidAlerts",0).edit().putInt("sources",value).commit())return false;
        PanelScope.of(c).alerts.dismiss(true,null);
        return true;
    }
    static int access(Context c){
        if(connected!=null)return 2;
        String list=Settings.Secure.getString(c.getContentResolver(),"enabled_notification_listeners");
        ComponentName self=new ComponentName(c,AndroidNotifications.class);
        if(list!=null)for(String entry:list.split(":"))
            if(self.equals(ComponentName.unflattenFromString(entry)))return 1;
        return 0;
    }
    @Override public void onListenerConnected(){
        connected=this;
        if(any(this))Routine.scheduleAll(this);
    }
    private void disconnect(){
        if(connected==this){connected=null;if(any(this))Alerts.remove(this,true,null);}
    }
    @Override public void onListenerDisconnected(){disconnect();}
    @Override public void onDestroy(){disconnect();super.onDestroy();}
    private final int salt=new java.util.Random().nextInt();
    private int token(StatusBarNotification sbn){return sbn.getKey().hashCode()^salt;}
    private void removed(StatusBarNotification sbn){
        if(AndroidLink.sending(this)!=0)AndroidLink.send(RelayEvent.remove(token(sbn)));
        else if(any(this))Alerts.remove(this,true,sbn.getKey());
    }
    @Override public void onNotificationRemoved(StatusBarNotification sbn){
        if(connected==this&&sbn!=null)removed(sbn);
    }
    @Override public void onNotificationPosted(StatusBarNotification sbn){
        if(connected!=this||sbn==null||(!any(this)&&AndroidLink.sending(this)==0))return;
        if(!android.os.Process.myUserHandle().equals(sbn.getUser())||getPackageName().equals(sbn.getPackageName()))return;
        try{receive(sbn);}catch(RuntimeException malformed){
            // Third-party extras can contain unsupported values. Do not log them.
            removed(sbn);
        }
    }
    private void receive(StatusBarNotification sbn){
        Notification n=sbn.getNotification();
        String pkg=sbn.getPackageName();
        if(n==null||pkg==null)return;
        // An update can replace a formerly visible notification with a private one.
        if(n.visibility==Notification.VISIBILITY_SECRET||sbn.isOngoing()
                ||(n.flags&(Notification.FLAG_GROUP_SUMMARY|Notification.FLAG_FOREGROUND_SERVICE))!=0
                ||"android".equals(pkg)||"com.android.systemui".equals(pkg)
                ||Notification.CATEGORY_TRANSPORT.equals(n.category)||Notification.CATEGORY_PROGRESS.equals(n.category)){
            removed(sbn);return;
        }
        boolean reminder=AndroidAlert.reminder(pkg,n.category);
        int source=reminder?AndroidAlert.REMINDERS:AndroidAlert.NOTIFICATIONS;
        String app="android:"+pkg;
        String rank=reminder?AppFilters.REMINDERS:app;
        int share=AndroidLink.sending(this);
        PanelScope sender=share==0?null:AndroidLink.sender(this);
        if(share!=0&&((share&source)==0||sender==null)){removed(sbn);return;}
        String name=pkg;
        try{
            PackageManager pm=getPackageManager();
            name=AndroidAlert.clean(pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)));
            if(name.isEmpty())name=pkg;
        }catch(PackageManager.NameNotFoundException ignored){}
        for(PanelScope p:PanelScope.all(this)){
            if(share!=0&&p!=sender)continue;
            if(share==0&&((options(p)&source)==0||!p.alerts.eligible(p,rank))){
                p.alerts.dismiss(true,sbn.getKey());continue;
            }
            if(!AppFilters.accept(p,app,name)){
                if(share!=0)removed(sbn);else p.alerts.dismiss(true,sbn.getKey());
                continue;
            }
            deliver(p,sbn,n,app,rank,pkg,name,source,reminder,share);
        }
    }
    private void deliver(PanelScope p,StatusBarNotification sbn,Notification n,String app,String rank,
                         String pkg,String name,int source,boolean reminder,int share){
        int fields=Alerts.fields(p);
        Bundle extras=n.extras;
        CharSequence title=null,body=null;
        if(extras!=null&&(reminder||(fields&Ancs.TITLE)!=0))title=extras.getCharSequence(Notification.EXTRA_TITLE);
        if(extras!=null&&!reminder&&(fields&Ancs.MESSAGE)!=0){
            body=extras.getCharSequence(Notification.EXTRA_TEXT);
            if(body==null)body=extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
        }
        if(share!=0){
            AndroidLink.send(new RelayEvent(source,token(sbn),pkg,name,title,body));
            return;
        }
        String text=AndroidAlert.compose(fields,reminder,name,title,body,Strings.tr("Rappels"));
        if(text.isEmpty()){p.alerts.dismiss(true,sbn.getKey());return;}
        p.alerts.post(p,new AlertPriority.Alert(true,sbn.getKey(),app,rank,text,SystemClock.elapsedRealtime()));
    }
}
