package fr.pixelstudio.community;

import java.nio.*;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;

// One request at a time. Resolve the app and check consent before requesting optional attributes.
final class Ancs {
    interface Sink {
        void request(byte[] bytes);
        boolean remindersEnabled();
        int fields(String app,String name);
        void display(int id,String app,String label);
        default void details(int id,String app,int fields,String name,String title,String body){
            display(id,app,composeFields(fields,name,title,body));
        }
        void remove(int id);
        void invalid();
        void complete();
    }
    private final Sink sink;
    private final Set<Integer> pending=new LinkedHashSet<>();
    private final ByteBuffer buffer=ByteBuffer.allocate(1024).order(ByteOrder.LITTLE_ENDIAN);
    private Integer current;
    private boolean dropped;
    private byte[] header;
    private int attr;
    static final int APP=1, TITLE=2, MESSAGE=4;
    private String app,name,title;
    private int selected;
    void discardDetails(){
        if(current!=null && !REMINDERS.equals(app))dropped=true;
        title=null;
    }
    // Keep only display names, for this Bluetooth session. Never cache reminder titles.
    private final Map<String,String> names=new LinkedHashMap<>();
    private static final String CHESS="com.chess.iphone";
    private static final String REMINDERS="com.apple.reminders";
    Ancs(Sink sink){this.sink=sink;}
    void event(byte[] data){
        if(data.length!=8)return;
        int uid=ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).getInt(4);
        if(data[0]==2){
            pending.remove(uid);
            if(Objects.equals(current,uid))dropped=true;
            sink.remove(uid);
        }else if(data[0]==0 && (data[1]&5)==0 && !Objects.equals(current,uid) && pending.size()<24){
            pending.add(uid);
            next();
        }
    }
    private void next(){
        if(current!=null || pending.isEmpty())return;
        current=pending.iterator().next();
        pending.remove(current);
        dropped=false;
        app=name=title=null;
        selected=0;
        notification(0);
    }
    private void notification(int attribute){
        byte[] prefix=ByteBuffer.allocate(5).order(ByteOrder.LITTLE_ENDIAN).put((byte)0).putInt(current).array();
        ask(prefix,attribute);
    }
    private void ask(byte[] prefix,int attribute){
        header=prefix;
        attr=attribute;
        buffer.clear();
        byte[] command=Arrays.copyOf(prefix,prefix.length+(attribute==0?1:3));
        command[prefix.length]=(byte)attribute;
        if(attribute==1)command[prefix.length+1]=120;
        if(attribute==3)command[prefix.length+1]=(byte)180;
        sink.request(command);
    }
    void fragment(byte[] data){
        if(current==null)return;
        if(data.length>buffer.remaining()){sink.invalid();return;}
        buffer.put(data);
        int n=header.length;
        if(buffer.position()<n+3)return;
        for(int i=0;i<n;i++)if(buffer.get(i)!=header[i]){sink.invalid();return;}
        int len=buffer.getShort(n+1)&65535;
        if(buffer.get(n)!=attr || len>buffer.capacity()-n-3){sink.invalid();return;}
        if(buffer.position()<n+3+len)return;
        String raw=new String(buffer.array(),n+3,len,UTF_8);
        if(dropped){finish();return;}
        if(app==null){
            // Preserve the exact identifier supplied by ANCS, including non-ASCII bytes.
            if(raw.isEmpty() || len>512 || raw.indexOf(0)>=0 || raw.indexOf('\ufffd')>=0){
                show("Notification iPhone");
                return;
            }
            app=raw;
            if(REMINDERS.equalsIgnoreCase(app)){
                app=REMINDERS;
                if(sink.remindersEnabled())notification(1);else finish();
                return;
            }
            if(CHESS.equalsIgnoreCase(app)){details("Chess.com");return;}
            if(names.containsKey(app)){details(names.get(app));return;}
            byte[] id=app.getBytes(UTF_8);
            byte[] prefix=new byte[id.length+2];
            prefix[0]=1;
            System.arraycopy(id,0,prefix,1,id.length);
            ask(prefix,0);
            return;
        }
        String value=clean(raw);
        if(REMINDERS.equals(app)){
            show(value.isEmpty()?"Rappels":"Rappels · "+value);
        }else if(attr==1){
            title=value;
            if((selected&MESSAGE)!=0)notification(3);else compose("");
        }else if(attr==3){
            compose(value);
        }else if(value.isEmpty()){
            details(fallback());
        }else{
            if(names.size()>=128)names.remove(names.keySet().iterator().next());
            names.put(app,value);
            details(value);
        }
    }
    private void details(String appName){
        name=appName;
        selected=sink.fields(app,name);
        if(selected==0){finish();return;}
        if((selected&TITLE)!=0)notification(1);
        else if((selected&MESSAGE)!=0)notification(3);
        else compose("");
    }
    private void compose(String body){
        int allowed=selected&sink.fields(app,name);
        if(allowed==0){finish();return;}
        sink.details(current,app,allowed,name,title,body);
        finish();
    }
    static String composeFields(int allowed,String name,String title,String body){
        String text=(allowed&APP)!=0?name:"";
        if((allowed&TITLE)!=0 && title!=null&&!title.isEmpty())
            text+=text.isEmpty()?title:" · "+title;
        if((allowed&MESSAGE)!=0 && !body.isEmpty())
            text+=text.isEmpty()?body:" · "+body;
        return text.isEmpty()?"Notification iPhone":text;
    }
    private static String clean(String value){
        return value.replaceAll("[\\p{Cntrl}\\u202A-\\u202E\\u2066-\\u2069]"," ").trim();
    }
    private String fallback(){
        if(REMINDERS.equals(app))return "Rappels";
        String id=clean(app);
        return id.isEmpty()?"Notification iPhone":id;
    }
    // ANCS command errors have no corresponding Data Source packet.
    void unavailable(){
        if(current==null)return;
        if(dropped || app==null){finish();return;}
        if(REMINDERS.equals(app)){show("Rappels");return;}
        if(attr==0){details(fallback());return;}
        if(attr==1 && (selected&MESSAGE)!=0)notification(3);
        else compose("");
    }
    private void show(String name){
        sink.display(current,app,name);
        finish();
    }
    private void finish(){
        Arrays.fill(buffer.array(),(byte)0);
        title=null;
        sink.complete();
        current=null;
        next();
    }
}
