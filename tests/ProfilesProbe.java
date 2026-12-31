package fr.pixelstudio.community;

import android.content.*;
import org.json.*;

// Test-only receiver for an isolated, permission-free APK. Never register in the app.
public final class ProfilesProbe extends BroadcastReceiver {
    private static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    private static String week(String mode)throws JSONException{
        JSONObject events=new JSONObject();
        for(int i=0;i<7;i++)events.put(""+i,new JSONArray().put(new JSONArray().put(0).put(mode)));
        return events.toString();
    }
    private static void checkSchedule(PanelScope a,PanelScope b)throws JSONException{
        SharedPreferences routine=b.getSharedPreferences("routine",0);
        String original=routine.getString("events",null);
        for(String mode:new String[]{"Météo","Emploi du temps","Cours","Maison","Lecture","Coucher","Nuit","Horloge"}){
            routine.edit().putString("events",week(mode)).apply();
            String actual=Routine.schedule(b);
            boolean expired=DisplayWindow.reminder(mode)&&!mode.equals(actual);
            if(expired){
                check(DisplayWindow.after(mode,true).equals(actual)&&b.schedule.panelText(actual).isEmpty(),"expired "+mode);
            }else check(mode.equals(actual)&&mode.equals(b.alerts.mode),"mode "+mode);
            if(!expired&&DisplayWindow.reminder(mode))
                check(!b.schedule.panelText(mode).isEmpty(),"missing reminder");
            if("Nuit".equals(mode)||"Coucher".equals(mode)||"Cours".equals(mode)){
                b.alerts.post(b,new AlertPriority.Alert(8,"test","sample",0));
                check(b.alerts.visible(b)==null&&!b.alerts.eligible(b,"test"),"quiet mode "+mode);
            }
            check(a.session.running&&"timer".equals(a.session.tool),"timer disturbed by "+mode);
        }
        routine.edit().putString("events",original).apply();
        Routine.schedule(b);
    }
    private static void checkRestore(PanelScope a,PanelScope b)throws JSONException{
        JSONArray empty=new JSONArray().put(true).put(new JSONArray());
        JSONObject backup=new JSONObject().put("format","PixelStudio").put("version",1)
            .put("order",new JSONArray(java.util.Arrays.asList(AlertPriority.DEFAULT.split(","))))
            .put("seconds",false).put("language","auto").put("fields",Ancs.TITLE).put("defer",false)
            .put("appleApps",empty).put("androidApps",empty).put("plan",new JSONObject())
            .put("weather",new JSONArray().put("Sample").put(10).put(20))
            .put("display",new JSONObject().put("night",1.0/32).put("day",30).put("speed",1).put("color","#82dfff"));
        check(!BackupStore.restore(b,"{}",week("Maison"),"[]"),"invalid backup");
        check(BackupStore.restore(b,backup.toString(),week("Maison"),"[]"),"restore");
        check(Panel.nightLevel(b.getSharedPreferences("panel",0))==1.0/32&&
            b.getSharedPreferences("panel",0).getInt("day",0)==30&&a.getSharedPreferences("panel",0).getInt("day",0)==65,"levels");
        check(Alerts.fields(b)==Ancs.TITLE&&Alerts.fields(a)==Ancs.APP&&!Direct.seconds(b),"restore isolation");
        check(Weather.location(b).contains("Sample")&&!Weather.location(a).contains("Sample"),"city isolation");
        check("Maison".equals(b.alerts.mode)&&a.session.running,"restore schedule");
    }
    private static void checkLive(PanelScope a,PanelScope b){
        long now=android.os.SystemClock.elapsedRealtime();
        AlertPriority.Alert apple=new AlertPriority.Alert(21,"com.apple.mobilesms","Messages",now);
        AlertPriority.Alert androidAlert=new AlertPriority.Alert(true,"22","android:test","android:test","Chat",now);
        check(!Direct.notifications(a)&&!a.alerts.eligible(a,apple.rank),"default off");
        check(!Direct.showingClock(a)&&a.session.running,"timer cannot be replaced by preview");
        check(AndroidNotifications.configure(a,1)&&!Direct.notifications(a)&&AndroidNotifications.options(a)==1,"setup independent");
        check(AndroidNotifications.configure(a,0),"reset source");
        check(Direct.setNotifications(b,true)&&Direct.setNotifications(b,false)&&b.alerts.visible(b)!=null,"schedule preserved");
        a.getSharedPreferences("routine",0).edit().putString("events","{}").apply();
        check(Direct.MODE.equals(Routine.schedule(a))&&a.session.running,"saving plan while timer runs");
        check(Direct.setNotifications(a,true)&&Direct.notifications(a)&&!Direct.notifications(b),"panel opt-in");
        check(!a.alerts.eligible(a,"com.chess.iphone")||!AppFilters.enabled(a,"com.chess.iphone"),"filter");
        a.alerts.post(a,new AlertPriority.Alert(23,"com.chess.iphone","blocked",now));
        check(a.alerts.visible(a)==null,"blocked app");
        a.alerts.post(a,apple);
        check("iPhone".equals(Direct.frame(a).source)&&"Messages".equals(Direct.frame(a).text),"apple overlay");
        a.alerts.post(a,androidAlert);
        a.alerts.dismiss(false,null);
        check("Android".equals(Direct.frame(a).source)&&"Chat".equals(Direct.frame(a).text),"android overlay");
        a.alerts.dismiss(true,"22");
        check("timer".equals(Direct.frame(a).tool)&&a.session.running,"resume timer");
        a.alerts.post(a,apple);
        Routine.power(a,false);Routine.power(a,true);
        check(a.alerts.visible(a)==null,"no replay on power");
        a.alerts.post(a,androidAlert);
        check(Direct.setNotifications(a,false)&&a.alerts.visible(a)==null&&a.session.running,"disable immediately");
        check(Direct.setNotifications(a,true)&&a.alerts.visible(a)==null,"no replay on enable");
        a.alerts.post(a,apple);
        a.alerts.changeMode(a,"Maison");
        check(a.alerts.visible(a)==null,"no carry to schedule");
        a.alerts.changeMode(a,"Météo");a.alerts.post(a,apple);
        a.alerts.changeMode(a,Direct.MODE);
        check(a.alerts.visible(a)==null,"no deferred alert in live");
        Direct.setNotifications(a,false);
    }
    private static void checkTimerSize(Context c){
        PanelText font=new PanelText(c);
        for(String label:new String[]{"00:00","05:28","01:05:28"}){
            byte[] timer=font.message(label,0xffffff,40,PanelProfile.DEFAULT,0,true);
            byte[] clock=font.message(label,0xffffff,40);
            int top=16,bottom=-1;
            for(int block=0;block<8;block++){
                int offset=33+20*block;
                for(int y=0;y<15;y++){
                    check(timer[offset+y]==clock[offset+y],"timer digits");
                    if(timer[offset+y]!=0){top=Math.min(top,y);bottom=Math.max(bottom,y);}
                }
                check(timer[offset+15]==0,"no timer bar");
            }
            check(top>=2&&bottom<=12&&bottom-top>=6&&bottom-top<=9,"timer margins");
        }
    }
    private static void creative(PanelScope panel)throws Exception{
        // Two synthetic checker halves, 500 ms per frame.
        byte[] gif=android.util.Base64.decode("R0lGODlhIAAQAPcfMQAAACQAAEgAAGwAAJAAALQAANgAAPwAAAAkACQkAEgkAGwkAJAkALQkANgkAPwkAABIACRIAEhIAGxIAJBIALRIANhIAPxIAABsACRsAEhsAGxsAJBsALRsANhsAPxsAACQACSQAEiQAGyQAJCQALSQANiQAPyQAAC0ACS0AEi0AGy0AJC0ALS0ANi0APy0AADYACTYAEjYAGzYAJDYALTYANjYAPzYAAD8ACT8AEj8AGz8AJD8ALT8ANj8APz8AAAAVSQAVUgAVWwAVZAAVbQAVdgAVfwAVQAkVSQkVUgkVWwkVZAkVbQkVdgkVfwkVQBIVSRIVUhIVWxIVZBIVbRIVdhIVfxIVQBsVSRsVUhsVWxsVZBsVbRsVdhsVfxsVQCQVSSQVUiQVWyQVZCQVbSQVdiQVfyQVQC0VSS0VUi0VWy0VZC0VbS0Vdi0Vfy0VQDYVSTYVUjYVWzYVZDYVbTYVdjYVfzYVQD8VST8VUj8VWz8VZD8VbT8Vdj8Vfz8VQAAqiQAqkgAqmwAqpAAqrQAqtgAqvwAqgAkqiQkqkgkqmwkqpAkqrQkqtgkqvwkqgBIqiRIqkhIqmxIqpBIqrRIqthIqvxIqgBsqiRsqkhsqmxsqpBsqrRsqthsqvxsqgCQqiSQqkiQqmyQqpCQqrSQqtiQqvyQqgC0qiS0qki0qmy0qpC0qrS0qti0qvy0qgDYqiTYqkjYqmzYqpDYqrTYqtjYqvzYqgD8qiT8qkj8qmz8qpD8qrT8qtj8qvz8qgAA/yQA/0gA/2wA/5AA/7QA/9gA//wA/wAk/yQk/0gk/2wk/5Ak/7Qk/9gk//wk/wBI/yRI/0hI/2xI/5BI/7RI/9hI//xI/wBs/yRs/0hs/2xs/5Bs/7Rs/9hs//xs/wCQ/ySQ/0iQ/2yQ/5CQ/7SQ/9iQ//yQ/wC0/yS0/0i0/2y0/5C0/7S0/9i0//y0/wDY/yTY/0jY/2zY/5DY/7TY/9jY//zY/wD8/yT8/0j8/2z8/5D8/7T8/9j8//z8/yH/C05FVFNDQVBFMi4wAwEAAAAh+QQEMgAfACwAAAAAIAAQAAAIVQB//RtI8J/AggMBKFzIsCEAhBAROpy4MKLFfxQpXoyYcWLBgwhBdnS4EeLIhiUlnqyYkuDKhSA/cnz5sGVCmjZvvsyJESfBmD9d+rRJsybRoS2LBgQAIfkEBDIAHwAsAAAAACAAEAAACFMAAQgcSLAggF//Eir8h3BhQoMQBzqc6DBiRIoY/1mEmJHiRoMLGzoU+bFgx4klCZ6smFLgyoUtBYoM6THmS4UxAdx8aHNnTpoTSfa8+dPn0JcBAQA7",0);
        JSONArray result=new JSONArray(ImageImport.convert(new java.io.ByteArrayInputStream(gif),64,16));
        check(result.length()==2,"GIF frame count "+result.length());
        String first=result.getString(0),last=result.getString(1);
        check(first.length()==1024&&first.charAt(0)=='_'&&first.charAt(20)>'8'&&last.charAt(20)<'8',"GIF scaled and centered "+first.substring(0,64)+" "+last.substring(0,64));
        android.graphics.Bitmap still=android.graphics.Bitmap.createBitmap(10,10,android.graphics.Bitmap.Config.ARGB_8888);
        still.eraseColor(0xffffffff);
        java.io.ByteArrayOutputStream data=new java.io.ByteArrayOutputStream();
        still.compress(android.graphics.Bitmap.CompressFormat.PNG,100,data);still.recycle();
        JSONArray image=new JSONArray(ImageImport.convert(new java.io.ByteArrayInputStream(data.toByteArray()),32,32));
        check(image.length()==1&&image.getString(0).matches("f{1024}"),"PNG image");
        boolean invalid=false;
        try{ImageImport.convert(new java.io.ByteArrayInputStream(new byte[5]),32,32);}
        catch(java.io.IOException expected){invalid=true;}
        check(invalid,"damaged image");
        check(Direct.command(panel,"focus","")&&Direct.frame(panel).text.equals("25:00"),"focus");
        panel.session=null;
        check(new JSONArray(Direct.snapshot(panel)).getInt(12)==1,"restore focus");
        String clip="500|"+first.replaceAll("[0-7_]","0").replaceAll("[89a-f]","1")+"|"+
            last.replaceAll("[0-7_]","0").replaceAll("[89a-f]","1");
        check(Direct.command(panel,"animation",clip),"send animation");
        panel.session=null;
        check(new JSONArray(Direct.snapshot(panel)).getBoolean(14)&&Direct.frame(panel).delay>0,"restore animation");
        check(Direct.command(panel,"styled","1Test")&&Direct.frame(panel).style==1,"spectrum");
        check(Direct.command(panel,"clock",""),"reset after creative");
    }
    public void onReceive(Context c,Intent intent){
        try{
            PanelStore store=new PanelStore(c.getSharedPreferences("panel",0));
            boolean verify=intent.getBooleanExtra("verify",false);
            if(!verify){
                store.add("A",0x83);store.enable("A",false);
                store.add("B",0x100);store.enable("B",false);
            }
            checkTimerSize(c);
            long now=System.currentTimeMillis();
            check(Weather.usable(now,now)&&!Weather.usable(now-10800000L,now)&&!Weather.usable(now+1,now),"weather cache limits");
            PanelScope a=PanelScope.forAddress(c,"A"),b=PanelScope.forAddress(c,"B");
            check(LedService.isPanel(c,"A")&&LedService.isPanel(c,"B")&&!LedService.isPanel(c,"unknown"),"panel isolation");
            check(a.id==0&&a!=b&&a.notice()!=b.notice(),"identities");
            if(verify){
                check("Perso#0".equals(b.alerts.mode),"scheduled alarm");
                check("Studio B".equals(b.schedule.panelText(b.alerts.mode)),"scheduled frame");
                String timer=Direct.frame(a).text;
                check(a.session.running&&!"05:00".equals(timer)&&Direct.active(a)&&!Direct.active(b),"timer");
                check(a.getSharedPreferences("panel",0).getInt("day",0)==65&&
                    b.getSharedPreferences("panel",0).getInt("day",0)==15,"brightness");
                checkSchedule(a,b);
                checkRestore(a,b);
                Direct.switchMode(b,true);
                check(Direct.command(b,"stopwatch","")&&Direct.frame(b).tool.equals("stopwatch"),"second tool");
                Direct.switchMode(b,false);
                check(!b.session.running&&a.session.running&&"timer".equals(a.session.tool),"independent pause");
                check(Direct.command(a,"clock",""),"reset");
                b.schedule.cancel(b);
                setResultData("PASS timer "+timer+" + scheduled frame Studio B + 8 modes + quiet hours + backup isolation + independent pause");
                return;
            }
            check(Direct.active(a)&&Direct.active(b),"default modes");
            creative(a);
            a.getSharedPreferences("panel",0).edit().putInt("day",65).apply();
            b.getSharedPreferences("panel",0).edit().putInt("day",15).apply();
            b.getSharedPreferences("routine",0).edit().putString("events",week("Perso#0"))
                .putString("settings","{\"custom\":[{\"text\":\"Studio B\"}]}").apply();
            Direct.switchMode(b,false);
            Routine.scheduleAll(c);
            check(Direct.signal(a,"FIN")&&"00:00".equals(Direct.signal(b)),"panel signal");
            check(Direct.command(a,"timer","1"),"trial timer");
            a.session.started-=1200;
            check("FIN".equals(Direct.frame(a).text)&&Direct.frame(a).remaining==0&&Direct.frame(a).timerColor==0xff0000,"signal");
            a.session.started-=8100;
            check(Direct.showingClock(a),"finish to clock");
            check(Direct.command(a,"timer","300")&&!Direct.command(b,"timer","300"),"mode gates");
            check(Routine.power(a,false)&&!Routine.powered(a)&&Routine.powered(b)&&Routine.power(a,true),"power");
            check(Alerts.setFields(b,Ancs.MESSAGE)&&Alerts.fields(a)==Ancs.APP,"fields");
            String id="com.chess.iphone";
            check(AppFilters.set(a,id,false)&&AppFilters.enabled(b,id),"app filters");
            store.select("A");
            check(PanelScope.of(c)==a&&Direct.seconds(a)&&Direct.seconds(b),"selection");
            check(Direct.setSeconds(a,false)&&Direct.seconds(b),"seconds");
            check("Studio B".equals(b.schedule.panelText(b.alerts.mode)),"initial frame");
            b.alerts.changeMode(b,"Maison");
            AlertPriority.Alert alert=new AlertPriority.Alert(3,id,"test",android.os.SystemClock.elapsedRealtime());
            b.alerts.post(b,alert);a.alerts.post(a,alert);
            check(a.alerts.visible(a)==null&&b.alerts.visible(b)==alert,"alerts");
            checkLive(a,b);
            b.alerts.reset();
            b.schedule.arm(b,System.currentTimeMillis()+4000,"Perso#0",0);
            Routine.schedule(a); // Must not cancel B's alarm.
            setResultData("PASS modes, GIF, PNG, animation, focus, spectrum, timer, power, brightness, seconds, fields, filters, alerts, live Android + iPhone opt-in, B armed");
        }catch(Throwable failure){setResultData("FAIL "+failure+" "+failure.getStackTrace()[0]);}
    }
}
