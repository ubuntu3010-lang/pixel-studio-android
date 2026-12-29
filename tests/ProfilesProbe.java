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
    public void onReceive(Context c,Intent intent){
        try{
            PanelStore store=new PanelStore(c.getSharedPreferences("panel",0));
            boolean verify=intent.getBooleanExtra("verify",false);
            if(!verify){
                store.add("A",0x83);store.enable("A",false);
                store.add("B",0x100);store.enable("B",false);
            }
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
            a.getSharedPreferences("panel",0).edit().putInt("day",65).apply();
            b.getSharedPreferences("panel",0).edit().putInt("day",15).apply();
            b.getSharedPreferences("routine",0).edit().putString("events",week("Perso#0"))
                .putString("settings","{\"custom\":[{\"text\":\"Studio B\"}]}").apply();
            Direct.switchMode(b,false);
            Routine.scheduleAll(c);
            check(Direct.command(a,"timer","300")&&!Direct.command(b,"timer","300"),"mode gates");
            check(Routine.power(a,false)&&!Routine.powered(a)&&Routine.powered(b)&&Routine.power(a,true),"power");
            check(Alerts.setFields(b,Ancs.MESSAGE)&&Alerts.fields(a)==Ancs.APP,"fields");
            String id="com.chess.iphone";
            check(AppFilters.set(a,id,false)&&AppFilters.enabled(b,id),"app filters");
            store.select("A");
            check(PanelScope.of(c)==a&&PanelScope.hasProgram(c)&&Direct.seconds(a)&&Direct.seconds(b),"selection");
            check(Direct.setSeconds(a,false)&&Direct.seconds(b),"seconds");
            check("Studio B".equals(b.schedule.panelText(b.alerts.mode)),"initial frame");
            b.alerts.changeMode(b,"Maison");
            AlertPriority.Alert alert=new AlertPriority.Alert(3,id,"test",android.os.SystemClock.elapsedRealtime());
            b.alerts.post(b,alert);a.alerts.post(a,alert);
            check(a.alerts.visible(a)==null&&b.alerts.visible(b)==alert,"alerts");
            b.alerts.reset();
            b.schedule.arm(b,System.currentTimeMillis()+4000,"Perso#0",0);
            Routine.schedule(a); // Must not cancel B's alarm.
            setResultData("PASS modes, timer, power, brightness, seconds, fields, filters, alerts, B armed");
        }catch(Throwable failure){setResultData("FAIL "+failure+" "+failure.getStackTrace()[0]);}
    }
}
