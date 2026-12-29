package fr.pixelstudio.community;

import java.util.Locale;

// One active display, with a temporary message overlay. Time is monotonic even in sleep.
final class LiveSession {
    static final long MAX=86399000L;
    String tool="clock",pixels="",message="";
    boolean running, seconds=true;
    long base,started,until;
    int left,right;

    long value(long now){
        long passed=running?Math.max(0,now-started):0;
        return tool.equals("timer")?Math.max(0,base-passed):Math.min(MAX,base+passed);
    }
    void advance(long now){
        if(now>=until)message="";
        if(!running)return;
        if(tool.equals("timer") && now-started>=base){
            // A finishing countdown takes precedence over the quick message.
            message="";
            if(now-started>=base+8000)select("clock");
        }
        if(tool.equals("stopwatch") && value(now)==MAX){base=MAX;running=false;}
    }
    // Called after advance(). Align ticks to the counter, including a partial
    // second saved on pause. A Bluetooth acknowledgement must not shift this phase.
    static long clockDelay(boolean seconds,long wall){
        long period=seconds?1000:60000;
        return period-wall%period;
    }
    long nextChange(long now,long wall){
        long delay=0;
        if(tool.equals("clock")){
            delay=clockDelay(seconds,wall);
        }else if(running && tool.equals("timer")){
            long remaining=base-(now-started);
            delay=remaining>0?(remaining-1)%1000+1:remaining+8000;
        }else if(running && tool.equals("stopwatch")){
            delay=1000-value(now)%1000;
        }
        if(!message.isEmpty())return delay==0?until-now:Math.min(delay,until-now);
        return delay;
    }
    // Hide the transient overlay, freeze the underlying tool at this exact instant.
    void suspend(long now){
        advance(now);
        message="";until=0;
        if(running){
            base=value(now);started=now;running=false;
            if(tool.equals("timer")&&base==0)select("clock");
        }
    }
    void select(String next){
        running=false;
        base=started=until=0;
        message="";
        tool=next;
    }
    boolean command(String action,String input,long now){
        advance(now);
        switch(action){
            case "clock":select("clock");break;
            case "seconds":seconds=!seconds;break;
            case "timer":
                if(!input.matches("[0-9]{1,5}"))return false;
                long length=Long.parseLong(input)*1000;
                if(length<1000||length>MAX)return false;
                select("timer");base=length;started=now;running=true;break;
            case "stopwatch":select("stopwatch");started=now;running=true;break;
            case "toggle":
                if(!tool.equals("timer")&&!tool.equals("stopwatch"))return false;
                if(tool.equals("timer")&&value(now)==0)return false;
                base=value(now);started=now;running=!running;break;
            case "message":
                if(input.trim().isEmpty()||input.length()>100)return false;
                message=input.trim();until=now+DisplayWindow.BRIEF_MS;break;
            case "dismiss":message="";until=0;break;
            case "art":
                PanelArt art=PanelArt.read(input);
                if(art==null||art.empty())return false;
                select("art");pixels=input;break;
            case "score":
                if(!input.matches("[0-9]{1,2},[0-9]{1,2}"))return false;
                select("score");
                String[] pair=input.split(",");
                left=Integer.parseInt(pair[0]);right=Integer.parseInt(pair[1]);break;
            default:return false;
        }
        return true;
    }
    String text(long now,String clock){
        if(!message.isEmpty())return message;
        if(tool.equals("art"))return pixels;
        if(tool.equals("score"))return left+" - "+right;
        if(tool.equals("clock"))return seconds?clock:clock.substring(0,5);
        long s=(value(now)+(tool.equals("timer")?999:0))/1000;
        return s<3600?String.format(Locale.ROOT,"%02d:%02d",s/60,s%60)
            :String.format(Locale.ROOT,"%02d:%02d:%02d",s/3600,s/60%60,s%60);
    }
    static byte[] art(String bits,int color,int speed,PanelProfile profile){
        return PanelArt.read(bits).frame(color,speed,profile);
    }
}
