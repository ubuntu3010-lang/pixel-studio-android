package fr.pixelstudio.community;

import android.content.SharedPreferences;
import java.lang.reflect.Proxy;
import java.util.*;

public final class PanelStoreTest {
    // Exercise the real upgrade/selection code without opening a Bluetooth adapter.
    static SharedPreferences memory(Map<String,Object> disk){
        Map<String,Object> pending=new HashMap<>();
        SharedPreferences.Editor edit=(SharedPreferences.Editor)Proxy.newProxyInstance(
            PanelStoreTest.class.getClassLoader(),new Class[]{SharedPreferences.Editor.class},(p,m,a)->{
                if(m.getName().equals("apply")){
                    pending.forEach((key,value)->{if(value==null)disk.remove(key);else disk.put(key,value);});
                    pending.clear();return null;
                }
                pending.put((String)a[0],a.length==1?null:a[1]);return p;
            });
        return (SharedPreferences)Proxy.newProxyInstance(PanelStoreTest.class.getClassLoader(),
            new Class[]{SharedPreferences.class},(p,m,a)->{
                if(m.getName().equals("edit"))return edit;
                if(m.getName().equals("contains"))return disk.containsKey(a[0]);
                return disk.getOrDefault(a[0],a[1]);
            });
    }
    static class Session {
        final String key;
        final int delay;
        boolean closed;
        Session(String key,int delay){this.key=key;this.delay=delay;}
        byte[] frame(PanelStore store){
            if(store.muted(key))return PixelFrame.power(false);
            PanelProfile p=PanelProfile.stored(store.type(key));
            return PanelLayout.message("Au lit",0xffcc00,40,p,LedFont::raster);
        }
    }
    static void sync(PanelStore store,Map<String,Session> sessions){
        store.reconcile(sessions,Session::new,s->{assert !s.closed;s.closed=true;});
    }
    public static void main(String[] args){
        Map<String,Object> disk=new HashMap<>();
        disk.put("address","desk");disk.put("type",0x83);disk.put("auto",true);
        disk.put("nightDivisor",32);disk.put("day",55);
        SharedPreferences prefs=memory(disk);
        PanelStore store=new PanelStore(prefs);
        Map<String,Session> links=new LinkedHashMap<>();
        sync(store,links);
        Session first=links.get("desk");
        assert store.any()&&first!=null;
        store.add("square",0x100);store.add("wide",0x260);store.add("desk",0x100);
        sync(store,links);
        Session square=links.get("square"),wide=links.get("wide");
        assert links.size()==3&&links.get("desk")==first&&!first.closed;
        assert store.profileId("desk")==0;
        int other=store.profileId("square"),last=store.profileId("wide");
        assert other>0&&last>0&&other!=last;
        assert square.delay<wide.delay;
        assert store.type("desk")==0x83&&store.selected().equals("wide");
        assert first.frame(store).length==189;
        assert square.frame(store).length==165;
        assert wide.frame(store).length==269;
        assert PanelWire.encode(PanelProfile.IDOT,square.frame(store)).get(0)[2]==3;
        assert PanelWire.encode(PanelProfile.cool(96,16),wide.frame(store)).size()>2;
        store.select("square");store.rename("square","Home");store.mute("square",true);
        sync(store,links);
        assert links.get("square")==square&&Arrays.equals(square.frame(store),PixelFrame.power(false));
        assert !store.muted("desk")&&first.frame(store).length==189;
        store.enable("wide",false);sync(store,links);
        assert links.size()==2&&wide.closed&&!square.closed&&!first.closed;
        PanelStore restored=new PanelStore(prefs);
        assert restored.profileId(restored.selected())==other&&restored.profileId("desk")==0;
        assert restored.name("square").equals("Home")&&restored.muted("square");
        assert restored.selected().equals("square")&&!restored.enabled("wide");
        restored.forget("square");sync(restored,links);
        assert square.closed&&links.size()==1&&links.get("desk")==first;
        assert restored.selected().equals("desk")&&restored.name("square").isEmpty();
        restored.enable("wide",true);sync(restored,links);
        assert links.size()==2&&links.get("wide")!=wide;
        assert restored.type("wide")==0x260&&disk.get("nightDivisor").equals(32)&&disk.get("day").equals(55);
        restored.forget("desk");restored.forget("wide");sync(restored,links);
        assert links.isEmpty()&&first.closed&&!restored.any()&&restored.selected().isEmpty();
        assert restored.profileId("")==last;
        restored.add("new",0x83);
        assert restored.profileId("new")==last;
        restored.add("square",0x100);
        assert restored.profileId("square")>last;
        System.out.println("OK: migration, three panel sessions, independent formats, power, reconnect, removal and restart");
    }
}
