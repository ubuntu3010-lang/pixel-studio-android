package fr.pixelstudio.community;

import android.content.*;
import java.util.*;
import org.json.*;

// Accept only portable fields. Pairings, consent, live counters, mode and power stay local.
final class BackupStore {
    private final Map<SharedPreferences,SharedPreferences.Editor> edits=new LinkedHashMap<>();
    private final Map<SharedPreferences,Map<String,?>> before=new LinkedHashMap<>();
    private SharedPreferences.Editor edit(Context c,String name){
        SharedPreferences p=c.getSharedPreferences(name,0);
        if(edits.containsKey(p))return edits.get(p);
        before.put(p,p.getAll());
        SharedPreferences.Editor editor=p.edit();
        edits.put(p,editor);
        return editor;
    }
    private static void filters(SharedPreferences.Editor edit,JSONArray data,boolean local)throws JSONException{
        edit.putBoolean(local?"androidFuture":"future",data.getBoolean(0));
        JSONArray rows=data.getJSONArray(1);
        for(int i=0;i<rows.length();i++){
            JSONArray row=rows.getJSONArray(i);
            String key=row.getString(0);
            if(key.startsWith("android:")!=local||!key.equals(AppFilters.key(key)))throw new JSONException("app");
            edit.putBoolean("allow:"+key,row.getBoolean(2)).putString("name:"+key,row.getString(1));
        }
    }
    private boolean commit(){
        List<SharedPreferences> touched=new ArrayList<>();
        try{
            for(SharedPreferences p:edits.keySet()){
                touched.add(p);
                if(!edits.get(p).commit())throw new IllegalStateException();
            }
            return true;
        }catch(RuntimeException failure){
            for(SharedPreferences p:touched){
                SharedPreferences.Editor old=p.edit().clear();
                for(Map.Entry<String,?> entry:before.get(p).entrySet()){
                    Object v=entry.getValue();String k=entry.getKey();
                    if(v instanceof String)old.putString(k,(String)v);
                    if(v instanceof Boolean)old.putBoolean(k,(Boolean)v);
                    if(v instanceof Integer)old.putInt(k,(Integer)v);
                    if(v instanceof Long)old.putLong(k,(Long)v);
                    if(v instanceof Float)old.putFloat(k,(Float)v);
                }
                old.commit();
            }
            return false;
        }
    }
    static boolean restore(Context c,String json,String events,String subjects){
        synchronized(Routine.class){
            synchronized(Direct.class){
                try{
                    JSONObject b=new JSONObject(json);
                    JSONArray ranks=b.getJSONArray("order");
                    List<String> names=new ArrayList<>();
                    for(int i=0;i<ranks.length();i++)names.add(ranks.getString(i));
                    String order=android.text.TextUtils.join(",",names);
                    if(!"PixelStudio".equals(b.getString("format"))||b.getInt("version")!=1||!AlertPriority.valid(order))return false;
                    int fields=b.getInt("fields");
                    if(fields<1||fields>7)return false;
                    boolean seconds=b.getBoolean("seconds");
                    BackupStore store=new BackupStore();
                    JSONObject d=b.getJSONObject("display");
                    double night=d.getDouble("night");
                    if(!NightLight.valid(night))return false;
                    Panel.nightSettings(store.edit(c,"panel"),night).putInt("color",android.graphics.Color.parseColor(d.getString("color")))
                            .putInt("day",d.getInt("day"))
                            .putInt("speed",(int)Math.round(50*d.getDouble("speed")));
                    store.edit(c.getApplicationContext(),"region").putString("language",b.getString("language"));
                    store.edit(c,"region").putString("weather",b.getJSONArray("weather").toString());
                    store.edit(c,"iphone").putInt("fields",fields).putBoolean("deferMorning",b.getBoolean("defer"));
                    store.edit(c,"direct").putBoolean("seconds",seconds);
                    SharedPreferences.Editor apps=store.edit(c,"appFilters").clear();
                    filters(apps,b.getJSONArray("appleApps"),false);
                    filters(apps,b.getJSONArray("androidApps"),true);
                    store.edit(c,"routine").putString("settings",b.getJSONObject("plan").toString())
                            .putString("events",events).putString("subjects",subjects).putString("order",order);
                    if(!store.commit())return false;
                    Direct.restoreSeconds(c,seconds);
                }catch(JSONException|RuntimeException invalid){return false;}
            }
            AppFilters.revision++;
            PanelScope.of(c).alerts.reset();
            Strings.init(c);
            c.getSystemService(android.app.NotificationManager.class).cancel(PanelScope.of(c).notice());
            PanelScope.of(c).schedule.resetContent();
            String mode=Routine.schedule(c);
            Routine.resumeContent(c,mode);
            return true;
        }
    }
}
