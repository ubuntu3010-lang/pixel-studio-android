package fr.pixelstudio.community;

import android.app.Notification;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.service.notification.*;
import java.io.*;
import java.util.concurrent.*;

// Bound by Android only after notification access is granted. One session
// belongs to one selected, bonded device. No replay or notification history.
public final class RelayListener extends NotificationListenerService {
    static volatile RelayListener live;
    private volatile Session session;
    private final int salt=new java.util.Random().nextInt();
    static boolean connected(){
        RelayListener source=live;
        Session s=source==null?null:source.session;
        return s!=null&&s.flags!=0;
    }
    static void refresh(){
        RelayListener source=live;
        if(source==null)return;
        source.stopSession();
        SharedPreferences p=source.getSharedPreferences("relay",0);
        if(!p.contains("peer"))return;
        Session next=new Session(p);
        source.session=next;next.start();
    }
    private void stopSession(){
        Session s=session;session=null;
        if(s!=null)s.shutdown();
    }
    @Override public void onListenerConnected(){live=this;refresh();}
    @Override public void onListenerDisconnected(){if(live==this)live=null;stopSession();}
    @Override public void onDestroy(){onListenerDisconnected();super.onDestroy();}
    private static void close(BluetoothSocket s){
        if(s!=null)try{s.close();}catch(IOException ignored){}
    }
    private static final class Session extends Thread {
        final String address;
        final boolean title,body;
        final int requested;
        volatile boolean stopped;
        volatile int flags;
        volatile BluetoothSocket current;
        private final Handler ui=new Handler(Looper.getMainLooper());
        private final ThreadPoolExecutor writes=new ThreadPoolExecutor(1,1,0L,TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<Runnable>(24),new ThreadPoolExecutor.DiscardOldestPolicy());
        Session(SharedPreferences p){
            address=p.getString("peer","");requested=p.getInt("flags",0);
            title=p.getBoolean("title",false);body=p.getBoolean("body",false);
        }
        void shutdown(){
            stopped=true;flags=0;close(current);interrupt();writes.shutdownNow();
        }
        @Override public void run(){
            int delay=2;
            while(!stopped){
                try{
                    BluetoothAdapter adapter=BluetoothAdapter.getDefaultAdapter();
                    if(adapter==null||!adapter.isEnabled())throw new IOException();
                    BluetoothDevice d=adapter.getRemoteDevice(address);
                    if(d.getBondState()!=BluetoothDevice.BOND_BONDED)throw new IOException();
                    BluetoothSocket link=d.createRfcommSocketToServiceRecord(RelayEvent.SERVICE);
                    current=link;
                    if(stopped)return;
                    Runnable timeout=()->close(link);
                    ui.postDelayed(timeout,20000);
                    DataInputStream in;
                    try{
                        link.connect();
                        if(stopped||d.getBondState()!=BluetoothDevice.BOND_BONDED)throw new IOException();
                        in=new DataInputStream(link.getInputStream());
                        flags=RelayEvent.negotiate(in,new DataOutputStream(link.getOutputStream()),2,requested);
                    }finally{ui.removeCallbacks(timeout);}
                    delay=2;
                    if(!stopped)in.read();
                }catch(IOException|RuntimeException unavailable){
                    // Wait for the paired phone to return.
                }finally{
                    flags=0;writes.getQueue().clear();close(current);current=null;
                }
                if(stopped)return;
                try{sleep(delay*1000L);}catch(InterruptedException stopped){return;}
                delay=Math.min(30,delay*2);
            }
        }
        void send(BluetoothSocket link,RelayEvent event){
            if(stopped||link==null||flags==0||link!=current)return;
            writes.execute(()->{
                if(stopped||link!=current||flags==0)return;
                try{event.write(new DataOutputStream(link.getOutputStream()));}
                catch(IOException|RuntimeException lost){close(link);}
            });
        }
    }
    private int token(StatusBarNotification sbn){return sbn.getKey().hashCode()^salt;}
    @Override public void onNotificationRemoved(StatusBarNotification sbn){
        Session s=session;
        if(s!=null&&sbn!=null&&s.flags!=0)s.send(s.current,RelayEvent.remove(token(sbn)));
    }
    @Override public void onNotificationPosted(StatusBarNotification sbn){
        Session s=session;
        if(s==null||s.flags==0||sbn==null||!android.os.Process.myUserHandle().equals(sbn.getUser()))return;
        BluetoothSocket link=s.current;
        try{
            Notification n=sbn.getNotification();
            String pkg=sbn.getPackageName();
            if(n==null||pkg==null||getPackageName().equals(pkg)||"android".equals(pkg)||"com.android.systemui".equals(pkg))return;
            boolean reminder=AndroidAlert.reminder(pkg,n.category);
            int kind=reminder?AndroidAlert.REMINDERS:AndroidAlert.NOTIFICATIONS;
            if((s.flags&kind)==0||n.visibility==Notification.VISIBILITY_SECRET||sbn.isOngoing()
                ||(n.flags&(Notification.FLAG_FOREGROUND_SERVICE|Notification.FLAG_GROUP_SUMMARY))!=0
                ||Notification.CATEGORY_PROGRESS.equals(n.category)||Notification.CATEGORY_TRANSPORT.equals(n.category)){
                s.send(link,RelayEvent.remove(token(sbn)));return;
            }
            String name=pkg;
            try{
                PackageManager pm=getPackageManager();
                name=pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString();
            }catch(PackageManager.NameNotFoundException ignored){}
            CharSequence title=null,body=null;
            if(n.extras!=null){
                if(reminder||s.title)title=n.extras.getCharSequence(Notification.EXTRA_TITLE);
                if(!reminder&&s.body){
                    body=n.extras.getCharSequence(Notification.EXTRA_TEXT);
                    if(body==null)body=n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
                }
            }
            s.send(link,new RelayEvent(kind,token(sbn),pkg,name,title,body));
        }catch(RuntimeException malformed){s.send(link,RelayEvent.remove(token(sbn)));}
    }
}
