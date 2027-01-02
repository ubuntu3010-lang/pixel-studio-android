package fr.pixelstudio.community;

import android.content.SharedPreferences;
import android.os.SystemClock;

// Owned by one PanelLink on the main looper. Store only numbers and fixed
// event codes. Never persist frames, notification fields, device IDs or labels.
final class PanelHealth {
    static final int LOST=1, CONNECT=2, IDENTIFY=3, WRITE=4, RADIO=5, RESTORED=6, UNSUPPORTED=7, PROLONGED=8;
    static final int LIMIT=20;
    private final SharedPreferences stats;
    long lastLoss, recoveries, lastRecoveryMs;
    private long lossElapsed;
    String events;
    long since=-1, latency=-1;
    boolean awaitingRecovery;
    private long started;
    static final int QUEUED=1, IN_FLIGHT=2, CONFIRMED=3, FAILED=4, TRANSPORT=5;
    int test;
    long testMs=-1, testAt;
    PanelHealth(SharedPreferences prefs){
        stats=prefs;
        lastLoss=stats.getLong("loss",0);
        recoveries=stats.getLong("count",0);
        lastRecoveryMs=stats.getLong("recoveryMs",-1);
        events=stats.getString("events","");
    }
    private void record(int code,long now){
        String row=now+":"+code;
        events=row+(events.isEmpty()?"":","+events);
        int cut=-1;
        for(int i=0;i<LIMIT;i++){
            cut=events.indexOf(',',cut+1);
            if(cut<0)break;
        }
        if(cut>=0)events=events.substring(0,cut);
        stats.edit().putString("events",events).putLong("loss",lastLoss).putLong("count",recoveries)
            .putLong("recoveryMs",lastRecoveryMs).apply();
    }
    void prolonged(){record(PROLONGED,System.currentTimeMillis());}
    void failure(int reason){
        long now=System.currentTimeMillis();
        boolean wasConnected=since>=0;
        if(wasConnected){
            lastLoss=now;
            lossElapsed=SystemClock.elapsedRealtime();
            awaitingRecovery=true;
        }
        since=latency=-1;
        if(test==QUEUED||test==IN_FLIGHT){test=FAILED;testMs=-1;testAt=now;}
        else test=0;
        // Preserve the onset and the long-outage marker across identical retries.
        if(!wasConnected&&!events.isEmpty()){
            String latest=events.split(",",2)[0];
            if(latest.endsWith(":"+reason)||latest.endsWith(":"+PROLONGED))return;
        }
        record(reason,now);
    }
    void sent(){started=SystemClock.elapsedRealtime();}
    void received(boolean hardware,int cmd){
        long now=SystemClock.elapsedRealtime();
        // Synchronization alone isn't a restored display. Wait for content
        // or an acknowledged power command, including a scheduled power-off.
        if(since<0&&(cmd==0||cmd==7)){
            since=now;
            if(awaitingRecovery){
                awaitingRecovery=false;
                // Only completed outages from the same live session can be
                // timed reliably. A wall clock change must not skew this value.
                lastRecoveryMs=now-lossElapsed;
                recoveries++;
                record(RESTORED,System.currentTimeMillis());
            }else if(events.split(",",2)[0].endsWith(":"+PROLONGED)){
                record(RESTORED,System.currentTimeMillis());
            }
        }
        if(hardware&&cmd==0)latency=now-started;
        if(test==IN_FLIGHT){
            test=hardware?CONFIRMED:TRANSPORT;
            testMs=hardware?now-started:-1;
            testAt=System.currentTimeMillis();
        }
    }
    void request(){
        if(test==QUEUED||test==IN_FLIGHT)return;
        test=QUEUED;testMs=-1;testAt=0;
    }
    void unavailable(){
        if(test==QUEUED){test=FAILED;testAt=System.currentTimeMillis();}
    }
}
