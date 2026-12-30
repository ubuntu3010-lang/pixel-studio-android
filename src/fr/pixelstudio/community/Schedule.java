package fr.pixelstudio.community;

import android.app.*;
import android.content.*;
import android.os.PowerManager;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONException;
import java.io.*;
import java.util.*;

final class Schedule {
    private static final String TICK=Routine.TICK;
    private static final int FLAGS=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
    private static int notice(Context c){return PanelScope.of(c).notice();}
    private Intent tick(Context c){
        return new Intent(c,Routine.class).setAction(TICK).putExtra("slot",PanelScope.of(c).id);
    }
    synchronized void cancel(Context c){
        PendingIntent alarm=PendingIntent.getBroadcast(c,PanelScope.of(c).id,tick(c),FLAGS);
        c.getSystemService(AlarmManager.class).cancel(alarm);
        c.getSystemService(NotificationManager.class).cancel(notice(c));
    }

    static boolean isClock(String mode) {
        return "Horloge".equals(mode) || "Nuit".equals(mode) || "Heure seule".equals(mode);
    }

    // The alarm fires every minute. Parse the timetable once per revision.
    private String cachedEvents;
    private JSONObject cachedPlan;
    private static String asset(Context context, String filename) throws IOException {
        try (BufferedReader input = new BufferedReader(new InputStreamReader(
                context.getAssets().open(filename), "UTF-8"))) {
            return input.readLine();
        }
    }

    private JSONObject plan(Context context) throws IOException, JSONException {
        String events = context.getSharedPreferences("routine", 0).getString("events", null);
        if (cachedPlan == null || !Objects.equals(cachedEvents, events)) {
            cachedPlan = new JSONObject(events == null ? asset(context, "transitions.json") : events);
            cachedEvents = events;
        }
        return cachedPlan;
    }

    static boolean bedtimeNight(Context c) {
        try {
            JSONObject options=new JSONObject(c.getSharedPreferences("routine",0).getString("settings","{}")).optJSONObject("categories");
            JSONObject night=options==null?null:options.optJSONObject("night");
            if(night==null)return true;
            JSONArray byDay=night.optJSONArray("byDay");
            int day=Calendar.getInstance().get(Calendar.DAY_OF_WEEK)-1;
            return night.isNull("time")&&(byDay==null||byDay.isNull(day));
        } catch(JSONException e){return true;}
    }
    static boolean powered(Context c) {
        return c.getSharedPreferences("panelPower",0).getBoolean("enabled",true);
    }
    // These describe the underlying slot even while the output is paused.
    private String scheduled="";
    private long slotStart, nextAt;
    static String effective(Context c,String current) {
        if(!powered(c))return "Arrêt manuel";
        if("Cours".equals(current) && Iphone.today().equals(c.getSharedPreferences("routine",0).getString("returned","")))return "Maison";
        if(("Cours".equals(current)||"Éteint".equals(current)) &&
                c.getSharedPreferences("panelPower",0).getLong("clockUntil",0)>System.currentTimeMillis())
            return "Heure seule";
        return current;
    }
    synchronized boolean power(Context c,boolean on) {
        if(Direct.active(c)){
            c.getSharedPreferences("panelPower",0).edit().putBoolean("enabled",on).apply();
            if(!on)PanelScope.of(c).alerts.reset();
            LedService.changed();
            return true;
        }
        boolean quiet="Cours".equals(scheduled)||"Éteint".equals(scheduled);
        if(!c.getSharedPreferences("panelPower",0).edit().putBoolean("enabled",on)
                .putLong("clockUntil",on&&quiet?nextAt:0).commit())return false;
        c.getSystemService(NotificationManager.class).cancel(notice(c));
        String current=schedule(c);
        if(on && !isClock(current) && !"Maison".equals(current)){
            Intent tick=tick(c).putExtra("mode",current)
                    .putExtra("at",slotStart).putExtra("resume",true);
            c.sendBroadcast(tick);
        }
        return true;
    }
    private String textMode="", textValue="";
    private long requestedAt=-1;
    synchronized void resetContent(){textMode=textValue="";requestedAt=-1;}
    synchronized void resumeContent(Context c,String mode){
        if(PanelScope.of(c).retired||!textValue.isEmpty()||slotStart==requestedAt||!mode.equals(PanelScope.of(c).alerts.mode))return;
        if(!"Météo".equals(mode)&&!"Emploi du temps".equals(mode))return;
        requestedAt=slotStart;
        c.sendBroadcast(tick(c).putExtra("mode",mode)
                .putExtra("at",slotStart).putExtra("resume",true));
    }
    // Also evaluated by the connected panel. An inexact or delayed system alarm
    // must not leave the previous text scrolling indefinitely.
    synchronized long refreshBoundary(PanelScope p){
        long now=System.currentTimeMillis();
        if(nextAt>0 && now>=nextAt && !p.retired){
            String current=schedule(p);
            resumeContent(p,current);
        }
        return nextAt;
    }
    synchronized String panelText(String mode){
        if("Lecture".equals(mode))return Strings.tr("Temps de lire");
        if("Coucher".equals(mode))return Strings.tr("Au lit");
        return mode.equals(textMode)?textValue:"";
    }
    // Apply once on app replacement, before opening the UI or scheduling an alarm.
    private static void upgrade(Context context){
        SharedPreferences panel=context.getSharedPreferences("panel",0);
        if(!panel.getBoolean("display28",false)){
            int speed=Math.round(panel.getInt("speed",50)*0.8f);
            panel.edit().putInt("speed",Math.max(1,speed)).putInt("night",1).putBoolean("display28",true).apply();
        }
        SharedPreferences p=context.getSharedPreferences("routine",0);
        if(p.getBoolean("routine28",false))return;
        String old=p.getString("order",AlertPriority.DEFAULT);
        ArrayList<String> order=new ArrayList<>(Arrays.asList(old.split(",")));
        order.remove("Actualité");
        String next=android.text.TextUtils.join(",",order);
        SharedPreferences.Editor edit=p.edit().putString("order",AlertPriority.upgraded(next));
        try{
            String settings=p.getString("settings","");
            if(!settings.isEmpty()){
                JSONObject config=new JSONObject(settings);
                JSONObject categories=config.optJSONObject("categories");
                if(categories!=null&&categories.has("news")){
                    categories.remove("news");
                    edit.putString("settings",config.toString());
                }
            }
            String stored=p.getString("events",null);
            if(stored!=null&&stored.contains("Actualité")){
                JSONObject days=new JSONObject(stored);
                for(Iterator<String> it=days.keys();it.hasNext();){
                    JSONArray changes=days.getJSONArray(it.next());
                    for(int i=changes.length()-1;i>=0;i--){
                        JSONArray row=changes.getJSONArray(i);
                        if(!"Actualité".equals(row.getString(1)))continue;
                        if(i==0)row.put(1,"Nuit");
                        else changes.remove(i);
                    }
                }
                edit.putString("events",days.toString());
            }
        }catch(JSONException e){Log.w("PixelRoutine","Migration du planning incomplète",e);return;}
        edit.putBoolean("routine28",true).apply();
    }
    synchronized String schedule(Context context) {
        if(PanelScope.of(context).retired)return Direct.MODE;
        Strings.init(context);
        boolean direct=Direct.active(context);
        upgrade(context);
        if(direct){
            nextAt=0;
            cancel(context);
            textValue=textMode="";requestedAt=-1;
            PanelScope.of(context).alerts.changeMode(context,Direct.MODE);
            LedService.resume(context);
            LedService.changed();
            return Direct.MODE;
        }
        try {
            JSONObject schedule = plan(context);
            java.text.SimpleDateFormat key = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
            key.setTimeZone(TimeZone.getDefault());
            long now = System.currentTimeMillis();
            Calendar day = Calendar.getInstance(TimeZone.getDefault());
            // Keep the last mode until the first transition of the following day.
            String current = "";
            for (int offset = 0; offset < 2; offset++, day.add(Calendar.DATE, 1)) {
                JSONArray events = schedule.optJSONArray(key.format(day.getTime()));
                if (events == null) events = schedule.getJSONArray(String.valueOf(day.get(Calendar.DAY_OF_WEEK) - 1));
                for (int i = 0; i < events.length(); i++) {
                    JSONArray event = events.getJSONArray(i);
                    int minute = event.getInt(0);
                    Calendar at = (Calendar) day.clone();
                    at.set(Calendar.HOUR_OF_DAY, minute / 60);
                    at.set(Calendar.MINUTE, minute % 60);
                    at.set(Calendar.SECOND, 0);
                    at.set(Calendar.MILLISECOND, 0);
                    if (at.getTimeInMillis() > now) {
                        scheduled=current;
                        nextAt=at.getTimeInMillis();
                        current=effective(context,current);
                        long end=DisplayWindow.until(current,slotStart,nextAt);
                        if(end<=now){
                            current=DisplayWindow.after(current,bedtimeNight(context));
                            if(!current.equals(textMode))
                                context.getSystemService(NotificationManager.class).cancel(notice(context));
                        }else nextAt=end;
                        if(!current.equals(textMode)){textMode=current;textValue="";}
                        if(current.startsWith("Perso#")){
                            // Look up only the selected entry. Custom text stays out of logs and system notices.
                            JSONObject config=new JSONObject(context.getSharedPreferences("routine",0).getString("settings","{}"));
                            JSONObject entry=config.getJSONArray("custom").getJSONObject(Integer.parseInt(current.substring(6)));
                            textValue=entry.getString("text");
                        }
                        PanelScope.of(context).alerts.changeMode(context,current);
                        LedService.resume(context);
                        LedService.changed();
                        if (isClock(current)) {
                            updateClock(context, current);
                            long nextMinute = (now / 60000L + 1) * 60000L;
                            if (nextMinute < at.getTimeInMillis()) {
                                arm(context, nextMinute, current, 0);
                                return current;
                            }
                        }
                        if(nextAt<at.getTimeInMillis())
                            arm(context,nextAt,"Horloge",0);
                        else arm(context, at.getTimeInMillis(), event.getString(1), 0);
                        return current;
                    }
                    current = event.getString(1);
                    slotStart = at.getTimeInMillis();
                }
            }
            throw new IllegalStateException("Planning sans transition");
        } catch (IOException | JSONException e) { throw new IllegalStateException("Planning illisible", e); }
    }

    void arm(Context context, long at, String mode, int request) {
        Intent event = tick(context)
                .putExtra("mode", mode).putExtra("at", at);
        PendingIntent alarm = PendingIntent.getBroadcast(context, PanelScope.of(context).id, event, FLAGS);
        AlarmManager manager = context.getSystemService(AlarmManager.class);
        if(Platform.precise(context)){
            try{
                if(isClock(mode)&&request==0&&at-System.currentTimeMillis()<=60000)
                    manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,alarm);
                else manager.setAlarmClock(new AlarmManager.AlarmClockInfo(at,open(context)),alarm);
                return;
            }catch(SecurityException revoked){
                // Special access can change between the check and the scheduling call.
                Log.w("PixelRoutine","Exact alarm access changed");
            }
        }
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,alarm);
    }

    private static PendingIntent open(Context context) {
        return PendingIntent.getActivity(context, 0, new Intent(context, Main.class), FLAGS);
    }

    void receive(PanelScope context,Intent intent,Routine receiver){
        String current=schedule(context);
        if(Direct.MODE.equals(current))return;
        String mode = intent.getStringExtra("mode");
        // A delayed alarm must not overwrite a newer mode or erase its clock.
        if (!powered(context)) return;
        if ("Maison".equals(current) && "Heure seule".equals(mode)) {
            context.getSystemService(NotificationManager.class).cancel(notice(context));
        }
        if(current.startsWith("Perso#"))context.getSystemService(NotificationManager.class).cancel(notice(context));
        if (isClock(mode) || !current.equals(mode)) return;
        long due = intent.getLongExtra("at", 0);
        NotificationManager notices = context.getSystemService(NotificationManager.class);
        notices.cancel(notice(context));
        if (!intent.getBooleanExtra("resume",false) && System.currentTimeMillis() - due > 5 * 60000L) return;
        if ("Lecture".equals(mode) || "Coucher".equals(mode)) {
            show(context, mode, "Lecture".equals(mode) ? Strings.tr("Temps de lire") : Strings.tr("Au lit"));
        }
        if ("Emploi du temps".equals(mode)) {
            Calendar date=Calendar.getInstance(TimeZone.getDefault());
            date.setTimeInMillis(due);
            try{
                String content=subjects(context,date);
                if(!content.isEmpty())show(context,mode,content);
            }catch(IOException|JSONException e){Log.e("PixelRoutine","Lecture des cours impossible",e);}
        }
        if(!"Météo".equals(mode))return;
        synchronized(this){requestedAt=slotStart;}
        String config = context.getSharedPreferences("routine", 0).getString("settings", "{}");

        BroadcastReceiver.PendingResult pending = receiver.goAsync();
        PowerManager.WakeLock cpu = context.getSystemService(PowerManager.class)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PixelStudio:bulletin");
        cpu.acquire(50000);
        new Thread(() -> {
            try {
                String text;
                try { text=Weather.bulletin(context)+" · Open-Meteo"; }
                catch(Exception e){
                    // With no recent weather, keep the clock until the next event.
                    android.util.Log.w("PixelWeather",e.getClass().getSimpleName());
                    return;
                }
                if (System.currentTimeMillis() >= due + 120000L) return;
                if (!config.equals(context.getSharedPreferences("routine",0).getString("settings","{}"))) return;
                synchronized(Schedule.this) {
                    if(!mode.equals(PanelScope.of(context).alerts.mode) || System.currentTimeMillis() >= nextAt)return;
                    show(context, "Bulletin météo", text);
                }
            } finally {
                if (cpu.isHeld()) cpu.release();
                pending.finish();
            }
        }).start();
    }

    static String subjects(Context context,Calendar date)throws IOException,JSONException{
        String saved=context.getSharedPreferences("routine",0).getString("subjects",null);
        JSONArray rows=new JSONArray(saved==null?asset(context,"lessons.json"):saved)
                .getJSONArray(date.get(Calendar.DAY_OF_WEEK)-1);
        ArrayList<String> lines=new ArrayList<>();
        for(int i=0;i<rows.length();i++)lines.add(saved==null?Strings.example(rows.getString(i)):rows.getString(i));
        return android.text.TextUtils.join("\n",SchoolWeek.select(lines,SchoolWeek.at(date)));
    }

    private void updateClock(Context context, String mode) {
        java.text.SimpleDateFormat format = new java.text.SimpleDateFormat("HH:mm", Locale.FRANCE);
        format.setTimeZone(TimeZone.getDefault());
        show(context, "Nuit".equals(mode) ? "Horloge de nuit" : "Heure seule".equals(mode)?"Horloge":"Horloge de vacances", format.format(new Date()));
    }

    private synchronized void show(Context context, String title, String text) {
        if(PanelScope.of(context).retired||!powered(context))return;
        if(!isClock(PanelScope.of(context).alerts.mode) && (title.equals(PanelScope.of(context).alerts.mode) ||
            ("Bulletin météo".equals(title) && "Météo".equals(PanelScope.of(context).alerts.mode)))){
            textValue=text.replace(" · Open-Meteo",""); LedService.changed();
        }
        if(!Platform.notifications(context))return;
        Notification notification = Platform.notice(context,"routine",Strings.tr("Programme"))
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(Strings.tr(title)).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open(context))
                .setOnlyAlertOnce(true).setShowWhen(false).setAutoCancel(true).build();
        context.getSystemService(NotificationManager.class).notify(notice(context), notification);
        Log.i("PixelRoutine", "Affichage mis à jour");
    }
}
