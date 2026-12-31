package fr.pixelstudio.community;

import java.util.Locale;

// One active display, with a temporary message overlay. Time is monotonic even in sleep.
final class LiveSession {
    static final long MAX=86399000L;
    String tool="clock",pixels="",message="";
    boolean running, seconds=true;
    long base,started,until,total;
    int left,right;
    // 1,3,5,7 are focus periods. Even periods are short breaks.
    int focus,style;
    String[] frames;
    int period;
    boolean animation(String data,long now){
        if(data.length()>230000)return false;
        String[] parts=data.split("[|]",-1);
        if(parts.length<3||parts.length>17||!parts[0].matches("500|1000|2000"))return false;
        boolean lit=false;
        for(int i=1;i<parts.length;i++){
            PanelArt frame=PanelArt.read(parts[i]);
            if(frame==null)return false;
            lit|=!frame.empty();
        }
        if(!lit)return false;
        select("art");
        period=Integer.parseInt(parts[0]);
        frames=java.util.Arrays.copyOfRange(parts,1,parts.length);
        pixels=data;started=now;
        return true;
    }

    long value(long now){
        long passed=running?Math.max(0,now-started):0;
        return tool.equals("timer")?Math.max(0,base-passed):Math.min(MAX,base+passed);
    }
    void advance(long now){
        if(now>=until)message="";
        if(!running)return;
        // Catch up after sleep without stretching any phase or accumulating drift.
        while(focus>0 && focus<7 && now-started>=base){
            started+=base;
            focus++;
            total=base=focus%2==0?300000L:1500000L;
            message="";
        }
        if(tool.equals("timer") && now-started>=base){
            // A finishing countdown takes precedence over the quick message.
            message="";
            if(now-started>=base+8000)select("clock");
        }
        if(tool.equals("stopwatch") && value(now)==MAX){base=MAX;running=false;}
    }
    // A phone alert never replaces a manual message or the end of a countdown.
    long alertWindow(long now){
        advance(now);
        if(!message.isEmpty())return 0;
        return running&&tool.equals("timer")?Math.min(value(now),DisplayWindow.BRIEF_MS):DisplayWindow.BRIEF_MS;
    }
    // Called after advance(). Align ticks to the counter, including a partial
    // second saved on pause. A Bluetooth acknowledgement must not shift this phase.
    static long clockDelay(boolean seconds,long wall){
        long period=seconds?1000:60000;
        return period-wall%period;
    }
    long nextChange(long now,long wall){
        long delay=0;
        if(frames!=null && message.isEmpty()){
            delay=period-Math.max(0,now-started)%period;
        }else if(tool.equals("clock")){
            delay=clockDelay(seconds,wall);
        }else if(running && tool.equals("timer")){
            long remaining=base-(now-started);
            int interval=message.isEmpty()?halfPeriod(remaining):1000;
            delay=remaining>0?(remaining-1)%interval+1:remaining+8000;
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
        base=started=until=total=0;
        message="";
        focus=style=period=0;
        frames=null;
        if(!next.equals("art"))pixels="";
        tool=next;
    }
    boolean command(String action,String input,long now){
        advance(now);
        switch(action){
            case "clock":select("clock");break;
            case "seconds":seconds=!seconds;break;
            case "focus":
                select("timer");focus=1;total=base=1500000;started=now;running=true;break;
            case "animation":return animation(input,now);
            case "timer":
                if(!input.matches("[0-9]{1,5}"))return false;
                long length=Long.parseLong(input)*1000;
                if(length<1000||length>MAX)return false;
                select("timer");total=base=length;started=now;running=true;break;
            case "extend":
                if(!tool.equals("timer")||total>MAX-30000||value(now)<=0)return false;
                base+=30000;total+=30000;break;
            case "stopwatch":select("stopwatch");started=now;running=true;break;
            case "toggle":
                if(!tool.equals("timer")&&!tool.equals("stopwatch"))return false;
                if(tool.equals("timer")&&value(now)==0)return false;
                base=value(now);started=now;running=!running;break;
            case "styled":
            case "message":
                int effect=0;
                if(action.equals("styled")){
                    if(input.length()<2||input.charAt(0)<'1'||input.charAt(0)>'3')return false;
                    effect=input.charAt(0)-'0';input=input.substring(1);
                }
                if(input.trim().isEmpty()||input.length()>100)return false;
                style=effect;message=input.trim();until=now+DisplayWindow.BRIEF_MS;break;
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
    // Anchor every transition to remaining time, never to BLE callback timing.
    // These half-periods divide one second and never skip a digit boundary.
    private static int halfPeriod(long left){
        return left>20000?1000:left>5000?500:250;
    }
    static int timerColor(int base,long left,boolean running){
        base&=0xffffff;
        if(left>30000)return base;
        if(left<=0)return 0xff0000;
        int seconds=(int)((left+999)/1000);
        int red=255-(255-(base>>16))*(seconds-1)/30;
        int green=((base>>8)&255)*(seconds-1)/30;
        int blue=(base&255)*(seconds-1)/30;
        // Keep the digits legible during the low phase. Pause freezes the tint
        // at full strength. Never change panel brightness or power to blink.
        if(running && ((left-1)/halfPeriod(left))%2==0){
            red=red*24/100;green=green*24/100;blue=blue*24/100;
        }
        return (red<<16)|(green<<8)|blue;
    }
    static int hour(int h,boolean twelve){return twelve?(h+11)%12+1:h;}
    String text(long now,String clock){
        if(!message.isEmpty())return message;
        if(frames!=null)return frames[(int)(Math.max(0,now-started)/period%frames.length)];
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
