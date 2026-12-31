package fr.pixelstudio.community;
import java.util.*;

// Single main queue, virtual elapsed time. All BLE events are injected by the tests.
class Handler {
    static long now, serial;
    static class Event {
        Handler handler; Runnable task; long when, id;
    }
    static PriorityQueue<Event> events = new PriorityQueue<>(
        Comparator.comparingLong((Event e)->e.when).thenComparingLong(e->e.id));
    Handler(Looper main){}
    void post(Runnable r){postDelayed(r,0);}
    void postDelayed(Runnable r,long delay){
        Event e=new Event(); e.handler=this; e.task=r; e.when=now+delay;
        e.id=serial++; events.add(e);
    }
    void removeCallbacks(Runnable r){events.removeIf(e->e.handler==this&&e.task==r);}
    void removeCallbacksAndMessages(Object token){events.removeIf(e->e.handler==this);}
    static void advance(long ms){
        long end=now+ms;
        for(int i=0;!events.isEmpty()&&events.peek().when<=end;i++){
            assert i<10000;
            Event e=events.remove(); now=e.when; e.task.run();
        }
        now=end;
    }
}
class Looper {static Looper getMainLooper(){return null;}}
class SystemClock {static long elapsedRealtime(){return Handler.now;}}
class PowerManager {
    static final int PARTIAL_WAKE_LOCK=1;
    static int held;
    static class WakeLock {
        boolean locked;
        void acquire(long limit){if(!locked)held++;locked=true;}
        void release(){assert locked;held--;locked=false;}
        void setReferenceCounted(boolean v){}
        boolean isHeld(){return locked;}
    }
    WakeLock newWakeLock(int k,String tag){return new WakeLock();}
}
class BatteryManager {boolean isCharging(){return true;}}
class Log {static void i(String t,String s){} static void w(String t,String s){}}
class SharedPreferences {
    private final Map<String,Object> data=new HashMap<>();
    int getInt(String key,int initial){return initial;}
    long getLong(String key,long initial){return (long)data.getOrDefault(key,initial);}
    String getString(String key,String initial){return (String)data.getOrDefault(key,initial);}
    SharedPreferences edit(){return this;}
    SharedPreferences putLong(String k,long v){data.put(k,v);return this;}
    SharedPreferences putString(String k,String v){data.put(k,v);return this;}
    void apply(){}
}
class Platform {static boolean allowed(LedService s,String key){return !key.equals("scan")||s.permission==0;}}
class Iphone {
    static int releases;
    static void releasePanel(BluetoothDevice device){
        assert device.address.equals("panel");
        releases++;
    }
}
class LedService {
    int notices;void outageChanged(){notices++;}
    BluetoothManager manager=new BluetoothManager();
    int permission;
    <T>T getSystemService(Class<T> c){return c.cast(c==BluetoothManager.class?manager:c==PowerManager.class?new PowerManager():new BatteryManager());}
    void unsupported(String a,String why){throw new AssertionError(why);}
}
class PanelScope {
    PanelScope alerts=this,schedule=this;
    static PanelScope simulated;
    AlertPriority.Alert alert;
    String mode="Direct";
    long refreshBoundary(PanelScope s){return System.currentTimeMillis()+60000;}
    long remaining(){return 30000;}
    AlertPriority.Alert visible(PanelScope s){return alert;}
    String panelText(String s){return "";}
    static PanelScope forAddress(LedService s,String a){return simulated=new PanelScope();}
    SharedPreferences getSharedPreferences(String k,int m){return new SharedPreferences();}
}
class PanelStore {
    PanelStore(SharedPreferences s){}
    int type(String address){return 0x83;}
    void identified(String a,int type){assert type==0x83;}
}
class Routine {static boolean powered(PanelScope p){return true;}}
class AlertPriority {static class Alert {String text;}}
class Direct {
    static final String MODE="Direct";
    static class Frame {String text="display",tool="text";int delay,style,timerColor=-1;}
    static Frame live=new Frame();
    static Frame frame(PanelScope s){return live;}
    static String clockText(Calendar n,boolean seconds,boolean twelve){
        return String.format(Locale.ROOT,"%02d:%02d:%02d",n.get(11),n.get(12),n.get(13));
    }
    static boolean clock;
    static boolean showingClock(PanelScope s){return clock;}
    static boolean seconds(PanelScope s){return true;}
}
class LiveSession {
    static int clockDelay(boolean v,long t){return (int)(1000-t%1000);}
    static byte[] art(String s,int c,int speed,PanelProfile p){throw new AssertionError();}
}
class Strings {static String tr(String s){return s;}}
class PanelText {
    PanelText(LedService s){}
    byte[] message(String s,int color,int speed,PanelProfile p,int face,boolean timer){int[] mask=new int[1024];
        if(s.matches("[0-9]{2}:[0-9]{2}:[0-9]{2}"))mask[Integer.parseInt(s.substring(6))]=-1;
        return PixelFrame.text(mask,64,color,speed,p);}
}
class Panel {
    static String uuid(String s){return s;}
    static boolean matches(BluetoothGattService s){return s!=null;}
    static String inventory(List<BluetoothGattService> s){return "";}
    static double nightLevel(SharedPreferences p){return 1.0/32;}
}
class ScanSettings {static final int SCAN_MODE_LOW_LATENCY=2,SCAN_MODE_BALANCED=1;
    static class Builder {Builder setScanMode(int m){return this;} ScanSettings build(){return new ScanSettings();}}
}
class ScanFilter {static class Builder {
    Builder setDeviceAddress(String a){return this;} ScanFilter build(){return new ScanFilter();}
}}
class ScanResult {
    BluetoothDevice device;
    ScanResult(String a){device=new BluetoothDevice(a);}
    BluetoothDevice getDevice(){return device;}
}
class ScanCallback {public void onScanResult(int t,ScanResult r){}public void onScanFailed(int code){}}
class BluetoothLeScanner {
    ScanCallback active;
    void startScan(List<ScanFilter> f,ScanSettings s,ScanCallback c){assert active==null;active=c;}
    void stopScan(ScanCallback c){assert active==c;active=null;}
}
class BluetoothAdapter {
    static final int STATE_ON=12, STATE_OFF=10, STATE_TURNING_OFF=13;
    boolean enabled=true;
    static final BluetoothAdapter instance=new BluetoothAdapter();
    static BluetoothAdapter getDefaultAdapter(){return instance;}
    boolean isEnabled(){return enabled;}
    static boolean checkBluetoothAddress(String a){return true;}
    BluetoothLeScanner scanner=new BluetoothLeScanner();
    BluetoothLeScanner getBluetoothLeScanner(){return scanner;}
    BluetoothDevice getRemoteDevice(String a){return new BluetoothDevice(a);}
}
class BluetoothManager {
    boolean connected;
    int getConnectionState(BluetoothDevice d,int profile){
        assert d.address.equals("panel")&&profile==BluetoothProfile.GATT;
        return connected?2:0;
    }
}
class BluetoothProfile {static final int GATT=7,STATE_CONNECTED=2,STATE_DISCONNECTED=0;}
class BluetoothDevice {
    static final int TRANSPORT_LE=2,TRANSPORT_AUTO=0;
    static int opens;
    static BluetoothGatt current;
    final String address;
    BluetoothDevice(String a){address=a;}
    String getAddress(){return address;}
    BluetoothGatt connectGatt(LedService o,boolean auto,BluetoothGattCallback cb,int transport){
        assert BluetoothAdapter.instance.enabled&&address.equals("panel")&&(transport==2||transport==0);
        assert current==null||current.closed;
        opens++;current=new BluetoothGatt(cb);current.background=auto;current.transport=transport;current.device=this;return current;
    }
}
class BluetoothGattDescriptor {
    static final byte[] ENABLE_NOTIFICATION_VALUE={1,0};
    void setValue(byte[] v){}
}
class BluetoothGattCharacteristic {
    static final int PROPERTY_WRITE=8,PROPERTY_WRITE_NO_RESPONSE=4,WRITE_TYPE_NO_RESPONSE=1,WRITE_TYPE_DEFAULT=2;
    int getProperties(){return 12;}
    void setWriteType(int t){}
    byte[] data;
    void setValue(byte[] v){data=v;}
    byte[] getValue(){return data;}
    BluetoothGattDescriptor getDescriptor(String s){return new BluetoothGattDescriptor();}
}
class BluetoothGattService {
    BluetoothGattCharacteristic getCharacteristic(String s){return new BluetoothGattCharacteristic();}
}
class BluetoothGattCallback {
    public void onMtuChanged(BluetoothGatt g,int mtu,int code){}
    public void onConnectionStateChange(BluetoothGatt g,int code,int state){}
    public void onServicesDiscovered(BluetoothGatt g,int code){}
    public void onDescriptorWrite(BluetoothGatt g,BluetoothGattDescriptor d,int code){}
    public void onCharacteristicWrite(BluetoothGatt g,BluetoothGattCharacteristic c,int code){}
    public void onCharacteristicChanged(BluetoothGatt g,BluetoothGattCharacteristic c){}
}
class BluetoothGatt {
    int transport;
    BluetoothDevice device;
    BluetoothDevice getDevice(){return device;}
    final BluetoothGattCallback cb;
    boolean closed,discovery,empty,background,disconnecting;
    BluetoothGattDescriptor desc;
    BluetoothGattCharacteristic pending;
    BluetoothGatt(BluetoothGattCallback cb){this.cb=cb;}
    void disconnect(){assert !closed;disconnecting=true;}
    void close(){assert !closed;closed=true;}
    boolean discoverServices(){assert !closed&&!discovery;return discovery=true;}
    List<BluetoothGattService> getServices(){return empty?Collections.emptyList():Collections.singletonList(new BluetoothGattService());}
    BluetoothGattService getService(String id){return empty?null:new BluetoothGattService();}
    int mtuRequests;
    boolean allowMtu;
    boolean requestMtu(int mtu){assert mtu==192;mtuRequests++;return allowMtu;}
    boolean setCharacteristicNotification(BluetoothGattCharacteristic c,boolean v){return v;}
    boolean writeDescriptor(BluetoothGattDescriptor d){assert !closed;desc=d;return true;}
    boolean writeCharacteristic(BluetoothGattCharacteristic c){
        assert !closed&&pending==null&&(c.data.length<=20||allowMtu&&c.data.length==189);
        pending=c;return true;
    }
    void written(int code){
        assert pending!=null;
        BluetoothGattCharacteristic c=pending;pending=null;
        cb.onCharacteristicWrite(this,c,code);Handler.advance(0);
    }
    void ack(int cmd,int result){
        BluetoothGattCharacteristic rx=new BluetoothGattCharacteristic();
        rx.setValue(new byte[]{11,0,(byte)cmd,(byte)(cmd==7||cmd==0?1:128),(byte)result,0,0,0,0,0,0});
        cb.onCharacteristicChanged(this,rx);Handler.advance(0);
    }
}
