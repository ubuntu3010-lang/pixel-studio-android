package fr.pixelstudio.community;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;
import org.json.JSONArray;

// Only app identities and preferences. Never store notification text or timestamps.
final class AppFilters {
    static volatile long revision;
    static final String REMINDERS="com.apple.reminders";
    private static final String UNKNOWN="@unknown";
    private static final Map<String,String> initial=new LinkedHashMap<>();
    static {
        initial.put("com.chess.iphone","Chess.com");
        initial.put("com.burbn.instagram","Instagram");
        initial.put("com.apple.mobilesms","Messages");
        initial.put(REMINDERS,"Rappels");
        initial.put("com.toyopagroup.picaboo","Snapchat");
        initial.put("net.whatsapp.whatsapp","WhatsApp");
        initial.put(UNKNOWN,"Sans identifiant");
    }
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("appFilters",0);}
    static String key(String id){
        return id==null||id.isEmpty()||id.matches("(?s).*\\p{Cntrl}.*")?UNKNOWN:id.toLowerCase(Locale.ROOT);
    }
    static boolean enabled(Context c,String id){
        SharedPreferences p=prefs(c);
        String k=key(id);
        return p.getBoolean("allow:"+k,initial.containsKey(k)||p.getBoolean("future",true));
    }
    static synchronized boolean accept(Context c,String id,String name){
        String k=key(id);
        SharedPreferences p=prefs(c);
        boolean allow=enabled(c,k);
        if(!initial.containsKey(k)){
            String old=p.getString("name:"+k,null);
            if(old==null||(!name.equals(old)&&!name.equalsIgnoreCase(k))){
                p.edit().putString("name:"+k,name).putBoolean("allow:"+k,allow).apply();
                revision++;
            }
        }
        return allow;
    }
    private static Map<String,String> apps(Context c){
        Map<String,String> all=new LinkedHashMap<>(initial);
        for(Map.Entry<String,?> entry:prefs(c).getAll().entrySet()){
            String k=entry.getKey();
            if(k.startsWith("name:"))all.put(k.substring(5),(String)entry.getValue());
        }
        return all;
    }
    static synchronized String list(Context c){
        JSONArray rows=new JSONArray();
        for(Map.Entry<String,String> e:apps(c).entrySet())
            rows.put(new JSONArray().put(e.getKey()).put(e.getValue()).put(enabled(c,e.getKey())));
        return new JSONArray().put(prefs(c).getBoolean("future",true)).put(rows).toString();
    }
    static synchronized boolean set(Context c,String id,boolean allow){
        SharedPreferences.Editor edit=prefs(c).edit();
        if("@all".equals(id)){
            for(String key:apps(c).keySet())edit.putBoolean("allow:"+key,allow);
            edit.putBoolean("future",allow);
        }else if("@future".equals(id))edit.putBoolean("future",allow);
        else if(apps(c).containsKey(id))edit.putBoolean("allow:"+id,allow);
        else return false;
        boolean ok=edit.commit();
        revision++;
        Iphone.filtersChanged();
        return ok;
    }
    static synchronized void clear(Context c){prefs(c).edit().clear().apply();revision++;}
}
