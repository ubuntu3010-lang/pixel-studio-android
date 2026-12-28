package fr.pixelstudio.community;

import android.content.SharedPreferences;
import java.util.*;

// One ordered list for this controller. Picking a preview never changes routing.
// Device identities stay in private preferences, outside portable backups.
final class PanelStore {
    private final SharedPreferences data;
    PanelStore(SharedPreferences prefs){data=prefs;}
    List<String> addresses(){
        String value=data.getString("members",data.getString("address",""));
        return value.isEmpty()?new ArrayList<>():new ArrayList<>(Arrays.asList(value.split(",")));
    }
    String selected(){return data.getString("address","");}
    // Slot zero keeps the pre-profile installation, including unsaved first pairing.
    int profileId(String address){
        synchronized(PanelStore.class){
            if(address.isEmpty())return data.getInt("unpairedSlot",0);
            int id=data.getInt("slot."+address,-1);
            if(id>=0)return id;
            String selected=selected();
            SharedPreferences.Editor change=data.edit();
            int next=data.getInt("nextSlot",1);
            if(!data.contains("nextSlot")&&!selected.isEmpty()){
                change.putInt("slot."+selected,0);
                if(address.equals(selected))id=0;
            }
            if(id<0)id=next++;
            change.putInt("slot."+address,id).putInt("nextSlot",next).apply();
            return id;
        }
    }
    boolean enabled(String a){
        return data.getBoolean("auto."+a,!data.contains("members")&&a.equals(selected())&&data.getBoolean("auto",false));
    }
    int type(String a){
        return data.getInt("type."+a,!data.contains("members")&&a.equals(selected())?data.getInt("type",0):0);
    }
    String name(String a){return data.getString("name."+a,"");}
    boolean muted(String a){return data.getBoolean("mute."+a,false);}
    boolean any(){
        for(String a:addresses())if(enabled(a))return true;
        return false;
    }
    // Upgrade the single-panel record in the same edit as the first change.
    private SharedPreferences.Editor edit(){
        SharedPreferences.Editor e=data.edit();
        if(!data.contains("members")){
            String a=selected();
            e.putString("members",a);
            if(!a.isEmpty())e.putBoolean("auto."+a,enabled(a)).putInt("type."+a,type(a));
            e.remove("auto").remove("type");
        }
        return e;
    }
    private static String join(List<String> values){
        StringBuilder result=new StringBuilder();
        for(String a:values){
            if(result.length()>0)result.append(',');
            result.append(a);
        }
        return result.toString();
    }
    // Called on the service thread. Never restart a retained connection, even
    // when its peer is temporarily out of range and a retry is pending.
    <T> void reconcile(Map<String,T> links,java.util.function.BiFunction<String,Integer,T> open,
                       java.util.function.Consumer<T> close){
        List<String> active=addresses();
        active.removeIf(a->!enabled(a));
        for(String a:new ArrayList<>(links.keySet())){
            if(!active.contains(a))close.accept(links.remove(a));
        }
        int delay=1200;
        for(String a:active)if(!links.containsKey(a)){
            links.put(a,open.apply(a,delay));
            delay+=1800;
        }
    }
    void add(String a,int type){
        List<String> all=addresses();
        if(all.contains(a))return;
        synchronized(PanelStore.class){
            if(!all.isEmpty())profileId(selected());
            int next=data.getInt("nextSlot",1);
            int slot=all.isEmpty()?profileId(""):next++;
            all.add(a);
            edit().putString("members",join(all)).putString("address",a)
                .putInt("slot."+a,slot).putInt("nextSlot",next)
                .putInt("type."+a,type).putBoolean("auto."+a,true).apply();
        }
    }
    void select(String a){if(addresses().contains(a))edit().putString("address",a).apply();}
    void identified(String a,int id){if(addresses().contains(a))edit().putInt("type."+a,id).apply();}
    void enable(String a,boolean on){if(addresses().contains(a))edit().putBoolean("auto."+a,on).apply();}
    void mute(String a,boolean value){if(addresses().contains(a))edit().putBoolean("mute."+a,value).apply();}
    void rename(String a,String value){
        if(value!=null&&value.length()<=32&&addresses().contains(a))
            edit().putString("name."+a,value.trim()).apply();
    }
    void forget(String a){
        List<String> all=addresses();
        if(!all.remove(a))return;
        int slot=profileId(a);
        SharedPreferences.Editor e=edit().putString("members",join(all)).remove("slot."+a)
            .remove("type."+a).remove("auto."+a).remove("name."+a).remove("mute."+a);
        if(all.isEmpty())e.putInt("unpairedSlot",slot);
        if(a.equals(selected()))e.putString("address",all.isEmpty()?"":all.get(0));
        e.apply();
    }
}
