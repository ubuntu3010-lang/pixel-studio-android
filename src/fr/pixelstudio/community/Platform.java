package fr.pixelstudio.community;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

// Platform permissions are shared by all profiles. Reading notifications from other
// apps remains a separate, explicit opt-in via AndroidNotifications.
final class Platform {
    private Platform(){}
    private static final String TAG="PixelSystem";
    static boolean nearby(){return Build.VERSION.SDK_INT>=31;}
    static String[] permissions(String action){
        switch(action){
            case "scan":
                if(nearby())return new String[]{Manifest.permission.BLUETOOTH_SCAN,Manifest.permission.BLUETOOTH_CONNECT};
                return new String[]{Build.VERSION.SDK_INT>=29 ? Manifest.permission.ACCESS_FINE_LOCATION
                        : Manifest.permission.ACCESS_COARSE_LOCATION};
            case "connect":
                if(nearby())return new String[]{Manifest.permission.BLUETOOTH_CONNECT};
                break;
            case "iphone":
                if(nearby())return new String[]{Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.BLUETOOTH_ADVERTISE};
                break;
            case "notify":
                if(Build.VERSION.SDK_INT>=33)return new String[]{Manifest.permission.POST_NOTIFICATIONS};
                break;
        }
        return new String[0];
    }
    static boolean allowed(Context c,String action){
        for(String name:permissions(action))
            if(c.checkSelfPermission(name)!=PackageManager.PERMISSION_GRANTED)return false;
        return true;
    }
    static boolean precise(Context c){
        return Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }
    static boolean notifications(Context c){
        return allowed(c,"notify")&&c.getSystemService(NotificationManager.class).areNotificationsEnabled();
    }
    static Notification.Builder notice(Context c,String channel,String title){
        if(Build.VERSION.SDK_INT<26)return new Notification.Builder(c);
        NotificationManager manager=c.getSystemService(NotificationManager.class);
        if(manager.getNotificationChannel(channel)==null)
            manager.createNotificationChannel(new NotificationChannel(channel,title,NotificationManager.IMPORTANCE_LOW));
        return new Notification.Builder(c,channel);
    }
    static boolean launch(Context c,Intent intent,String access){
        if(!allowed(c,access))return false;
        try{
            if(Build.VERSION.SDK_INT>=26)return c.startForegroundService(intent)!=null;
            return c.startService(intent)!=null;
        }catch(IllegalStateException|SecurityException blocked){
            // The OS may disallow background starts. Preserve saved devices for the next resume.
            Log.w(TAG,"Service deferred by Android");
            return false;
        }
    }
    static boolean foreground(Service service,int id,Notification notice,String access){
        try{
            if(allowed(service,access)){
                service.startForeground(id,notice);
                return true;
            }
        }catch(SecurityException|IllegalStateException blocked){
            Log.w(TAG,"Foreground access unavailable");
        }
        service.stopSelf();
        return false;
    }
    // Only protected system Bluetooth actions belong in this filter. On newer
    // releases Bluetooth broadcasts can originate from a separate privileged UID.
    static void listen(Context c,BroadcastReceiver receiver,IntentFilter filter){
        if(Build.VERSION.SDK_INT>=33)c.registerReceiver(receiver,filter,Context.RECEIVER_EXPORTED);
        else c.registerReceiver(receiver,filter);
    }
}
