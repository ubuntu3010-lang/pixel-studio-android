package fr.pixelstudio.community;

import android.app.Activity;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import org.json.JSONObject;
import org.json.JSONArray;
import java.util.*;

final class Panel {
    static final int ENABLE = 71;
    private final Main host;
    private final PanelScope scope;
    private final WebView view;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
    private final SharedPreferences prefs;
    private final PanelStore store;
    private final Map<String,Integer> found = new HashMap<>();
    private BluetoothLeScanner scanner;
    private ScanCallback scan;
    private final Runnable finishScan = () -> stop("Recherche terminée");
    Panel(Main host, WebView view) {
        this.host = host;
        this.view = view;
        scope=PanelScope.of(host);
        prefs=scope.getSharedPreferences("panel",0);
        store=new PanelStore(host.getSharedPreferences("panel",0));
    }

    private void emit(String event, String... values) {
        if (host.isDestroyed()) return;
        StringBuilder call = new StringBuilder("window.panelEvent && panelEvent(");
        call.append(JSONObject.quote(event));
        for (String value : values) call.append(",").append(JSONObject.quote(value));
        view.evaluateJavascript(call.append(")").toString(), null);
    }

    private boolean locationOn() {
        return Settings.Secure.getInt(host.getContentResolver(), Settings.Secure.LOCATION_MODE, 0) != 0;
    }

    @JavascriptInterface public int storageId(){return scope.id;}
    private String previousFleet,previousSelection,previousReport;
    @JavascriptInterface public void status(){publish(true);}
    @JavascriptInterface public void poll(){publish(false);}
    private void publish(boolean force){
        main.post(()->{
            if(host.isDestroyed())return;
            JSONArray devices=new JSONArray();
            String current=store.selected();
            for(String a:store.addresses()){
                PanelScope target=PanelScope.forAddress(host,a);
                PanelLink link=LedService.link(a);
                PanelProfile p=PanelProfile.stored(store.type(a));
                String error=LedService.error(a);
                String state=link!=null?link.status:error!=null?error:!store.enabled(a)?"En pause":Platform.allowed(host,"connect")?"Connexion…":"Accès requis";
                devices.put(new JSONArray().put(a).put(store.name(a)).put(p==null?"iPixel":p.family())
                    .put(p==null?"":p.size()).put(store.enabled(a)).put(link!=null&&link.ready)
                    .put(!Routine.powered(target)).put(state).put(Direct.active(target)).put(target.id+1));
            }
            PanelLink selected=LedService.link(current);
            String data=devices.toString(),report=selected==null?"":selected.report;
            if(!force&&data.equals(previousFleet)&&current.equals(previousSelection)&&report.equals(previousReport))return;
            previousFleet=data;
            previousSelection=current;
            previousReport=report;
            emit("fleet",data,current,report);
        });
    }
    @JavascriptInterface public void selectPanel(String address){
        main.post(()->{
            if(host.isDestroyed()||!store.addresses().contains(address))return;
            store.select(address);
            if(scope!=PanelScope.of(host))host.changePanel();else status();
        });
    }
    @JavascriptInterface public void renamePanel(String address,String name){
        main.post(()->{store.rename(address,name);status();});
    }
    @JavascriptInterface public void mutePanel(String address,boolean muted){
        main.post(()->{
            if(!store.addresses().contains(address))return;
            Routine.power(PanelScope.forAddress(host,address),!muted);
            status();
        });
    }
    @JavascriptInterface public void setConnection(String address,boolean on){
        main.post(()->{
            if(on&&!host.ensure("connect",()->setConnection(address,true)))return;
            store.enable(address,on);
            LedService.configure(host,address);
            status();
        });
    }
    @JavascriptInterface public void forget(String address){
        main.post(()->{
            if(!store.addresses().contains(address))return;
            PanelScope old=PanelScope.forAddress(host,address);
            store.forget(address);
            old.getSharedPreferences("diagnostics",0).edit().clear().apply();
            old.getSharedPreferences("weatherCache",0).edit().clear().apply();
            LedService.configure(host,address);
            PanelScope current=PanelScope.of(host);
            if(old!=current)PanelScope.retire(old);
            if(scope!=current)host.changePanel();else status();
        });
    }
    @JavascriptInterface public void diagnostics(boolean run){
        main.post(()->{
            if(host.isDestroyed()||scope!=PanelScope.of(host))return;
            String address=store.selected();
            PanelLink p=LedService.link(address);
            boolean allowed=Platform.allowed(host,"connect");
            boolean radio=allowed&&adapter!=null&&adapter.isEnabled();
            boolean ready=radio&&p!=null&&p.ready;
            if(run&&ready&&("ok".equals(p.displayState())||"transport".equals(p.displayState())))p.checkPanel();
            PanelHealth h=p==null?new PanelHealth(scope.getSharedPreferences("diagnostics",0)):p.health;
            long now=SystemClock.elapsedRealtime();
            String state=address.isEmpty()?"empty":!allowed?"denied":!radio?"off":
                !store.enabled(address)?"paused":!ready?"waiting":p.displayState();
            Map<String,Object> fields=new LinkedHashMap<>();
            fields.put("state",state);
            fields.put("canDisplayTest",ready&&p.canDisplayTest());
            fields.put("alert",ready&&scope.alerts.visible(scope)!=null);
            fields.put("scroll",ready?p.scrollSeconds():0);
            fields.put("night",ready?p.nightTestSeconds():0);
            fields.put("iphone",Iphone.diagnosticState(host));
            fields.put("latency",ready?h.latency:-1);
            fields.put("since",ready&&h.since>=0?now-h.since:-1);
            fields.put("loss",h.lastLoss);
            fields.put("outage",p==null?-1:p.outage());
            fields.put("prolonged",p!=null&&p.prolonged);
            fields.put("count",h.recoveries);
            fields.put("recoveryMs",h.lastRecoveryMs);
            fields.put("events",h.events);
            fields.put("test",h.test);
            fields.put("testMs",h.testMs);
            fields.put("testAt",h.testAt);
            emit("health",new JSONObject(fields).toString());
        });
    }
    @JavascriptInterface public void test(String address){
        main.post(()->{
            if(!store.selected().equals(address))return;
            PanelLink p=LedService.link(address);
            if(p!=null)p.test();
            diagnostics(false);
        });
    }
    @JavascriptInterface public void location() {
        main.post(() -> host.startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)));
    }
    @JavascriptInterface public void permissions() {
        main.post(() -> host.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.parse("package:"+host.getPackageName()))));
    }
    @JavascriptInterface public void search() { main.post(this::begin); }
    @JavascriptInterface public void cancel() { main.post(() -> stop("Recherche arrêtée")); }
    private PanelText renderer;
    private PanelProfile previewProfile=PanelProfile.DEFAULT;
    @JavascriptInterface public boolean blockColors(){return previewProfile!=PanelProfile.IDOT;}
    @JavascriptInterface public String dimensions(){
        PanelProfile p=PanelProfile.stored(store.type(store.selected()));
        previewProfile=p==null?PanelProfile.DEFAULT:p;
        return previewProfile.width+"x"+previewProfile.height;
    }
    // A format sample never changes previewProfile, preferences or the radio.
    @JavascriptInterface public String example(int type,String label){
        PanelProfile p=PanelProfile.stored(type);
        if(p==null)return "";
        if(renderer==null)renderer=new PanelText(host);
        return android.util.Base64.encodeToString(renderer.message(label,0xffffff,40,p),android.util.Base64.NO_WRAP);
    }
    @JavascriptInterface public String fitArt(String bits){
        PanelArt art=PanelArt.read(bits);
        return art==null?"":art.fit(previewProfile);
    }
    @JavascriptInterface public String previewArt(String bits){
        PanelArt art=PanelArt.read(bits);
        if(art==null)return "";
        return android.util.Base64.encodeToString(art.frame(0xffffff,40,previewProfile),android.util.Base64.NO_WRAP);
    }
    @JavascriptInterface public String clockOptions(){
        return new JSONArray().put(prefs.getInt("face",0)).put(prefs.getInt("twelve",0)).put(prefs.getInt("clockTint",0)).toString();
    }
    @JavascriptInterface public boolean setClockOptions(int face,int twelve,int tint){
        if(face<0||face>2||twelve<0||twelve>1||tint<0||tint>0xffffff)return false;
        if(!prefs.edit().putInt("face",face).putInt("twelve",twelve).putInt("clockTint",tint).commit())return false;
        LedService.changed();return true;
    }
    @JavascriptInterface public String styledPreview(String text,int face,boolean timer){
        if(renderer==null)renderer=new PanelText(host);
        return android.util.Base64.encodeToString(renderer.message(text,0xffffff,50,previewProfile,face,timer),android.util.Base64.NO_WRAP);
    }
    @JavascriptInterface public String preview(String text){
        if(renderer==null)renderer=new PanelText(host);
        return android.util.Base64.encodeToString(renderer.message(text,0xffffff,50,previewProfile),android.util.Base64.NO_WRAP);
    }
    @JavascriptInterface public int speed(){return prefs.getInt("speed",40);}
    static double nightLevel(SharedPreferences prefs){
        return NightLight.level(prefs.getInt("night",1),prefs.getInt("nightDivisor",NightLight.DEFAULT_DIVISOR));
    }
    static SharedPreferences.Editor nightSettings(SharedPreferences.Editor editor,double level){
        return editor.putInt("night",Math.max(1,(int)level)).putInt("nightDivisor",NightLight.divisor(level));
    }
    @JavascriptInterface public double nightLevel(){return nightLevel(prefs);}
    @JavascriptInterface public void nightTest(boolean start,boolean compare){
        String address=store.selected();
        main.post(()->{PanelLink p=LedService.link(address);if(p!=null)p.nightTest(start,compare);});
    }
    @JavascriptInterface public int nightTestSeconds(){
        PanelLink p=LedService.link(store.selected());
        return p==null?0:p.nightTestSeconds();
    }
    @JavascriptInterface public void display(String color,int day,double night,double speed){
        if(!color.matches("#[a-fA-F0-9]{6}")||day<1||day>100||!NightLight.valid(night))return;
        nightSettings(prefs.edit(),night).putInt("color",android.graphics.Color.parseColor(color)).putInt("day",day)
            .putInt("speed",Math.max(1,Math.min(100,(int)Math.round(50*speed)))).apply();
        LedService.changed();
    }
    void stopDisabled(){emit("idle","Bluetooth désactivé");}
    void denied() { emit("denied",Platform.nearby()?"Accès requis":"Autorise la localisation pour la recherche BLE dans les permissions de Pixel Studio."); }

    void begin() {
        if (scan != null || host.isDestroyed()) return;
        if (adapter == null) { emit("idle","Bluetooth LE indisponible"); return; }
        if(!host.ensure("scan",this::begin))return;
        try{beginScan();}catch(SecurityException denied){denied();}
    }
    private void beginScan(){
        if (!adapter.isEnabled()) {
            host.startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),ENABLE);
            return;
        }
        if (!Platform.nearby()&&!locationOn()) { emit("location","Active la localisation Android pour détecter les appareils BLE."); return; }
        scanner = adapter.getBluetoothLeScanner();
        if (scanner == null) { emit("idle","Scanner indisponible. Réessaie dans un instant."); return; }
        found.clear();
        emit("search");
        scan = new ScanCallback() {
            @Override public void onScanFailed(int code) {
                if (scan == this) stop("Échec du scan BLE ("+code+")");
            }
            @Override public void onScanResult(int type, ScanResult result) {
                if (scan != this) return;
                BluetoothDevice device = result.getDevice();
                String address = device.getAddress();
                if(store.addresses().contains(address))return;
                ScanRecord record = result.getScanRecord();
                String name = record == null ? null : record.getDeviceName();
                if (name == null)try{name=device.getName();}catch(SecurityException denied){stop("Accès requis");denied();return;}
                if (name == null && found.containsKey(address)) return;
                PanelProfile candidate=PanelProfile.candidate(name,null);
                if(record!=null && candidate==null){
                    android.util.SparseArray<byte[]> data=record.getManufacturerSpecificData();
                    for(int i=0;data!=null&&i<data.size()&&candidate==null;i++)
                        candidate=PanelProfile.candidate(name,data.valueAt(i));
                }
                boolean cool=name!=null&&name.startsWith("CoolLEDX");
                if(cool && candidate==null && found.containsKey(address)&&found.get(address)>0)return;
                boolean service = record != null && record.getServiceUuids() != null &&
                        record.getServiceUuids().contains(new ParcelUuid(uuid("00fa")));
                // Never send an iPixel handshake to an unrecognized BLE peripheral.
                boolean ipixel=name!=null&&name.matches("(?i).*(LED_BLE|ipixel|ACT1033).*");
                int key=candidate!=null?candidate.type:!cool&&(ipixel||service)?0:-1;
                found.put(address,key);
                emit("device",address,name==null?"Sans nom":name,String.valueOf(result.getRssi()),
                        String.valueOf(service),String.valueOf(key),candidate==null?"":candidate.family()+" · "+candidate.size());
            }
        };
        try {
            scanner.startScan(null,new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),scan);
            main.postDelayed(finishScan,15000);
        } catch (RuntimeException e) { stop("Recherche impossible. Vérifie les autorisations Bluetooth."); }
    }

    void stop(String message) {
        if (scan == null) return;
        main.removeCallbacks(finishScan);
        ScanCallback old = scan;
        scan = null;
        try { scanner.stopScan(old); } catch (RuntimeException ignored) { /* Radio coupée */ }
        emit("idle",message+" · "+found.size()+" appareil(s)");
    }
    static UUID uuid(String id) {
        return UUID.fromString("0000"+id+"-0000-1000-8000-00805f9b34fb");
    }
    @JavascriptInterface public void connect(String address,int key) {
        main.post(() -> {
            if (store.addresses().contains(address) || host.isDestroyed() || key<0 || !Integer.valueOf(key).equals(found.get(address))) return;
            stop("Recherche terminée");
            store.add(address,key);
            PanelScope current=PanelScope.of(host);
            Routine.schedule(current);
            LedService.configure(host,address);
            if(scope!=current){host.changePanel();return;}
            emit("added",address);
            status();
        });
    }
    static boolean matches(BluetoothGattService service) {
        if (service == null || !uuid("00fa").equals(service.getUuid())) return false;
        BluetoothGattCharacteristic tx = service.getCharacteristic(uuid("fa02"));
        BluetoothGattCharacteristic rx = service.getCharacteristic(uuid("fa03"));
        int writes = BluetoothGattCharacteristic.PROPERTY_WRITE | BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE;
        return tx != null && rx != null && (tx.getProperties() & writes)!=0 &&
                (rx.getProperties() & BluetoothGattCharacteristic.PROPERTY_NOTIFY)!=0;
    }
    static String inventory(List<BluetoothGattService> services) {
        StringBuilder report = new StringBuilder();
        for (BluetoothGattService service : services) {
            report.append("Service ").append(service.getUuid()).append("\n");
            for (BluetoothGattCharacteristic c : service.getCharacteristics()) {
                report.append("  ").append(c.getUuid()).append(" · propriétés 0x")
                        .append(Integer.toHexString(c.getProperties())).append("\n");
            }
        }
        return report.toString();
    }
    void release(){
        stop("Recherche arrêtée");
        main.removeCallbacksAndMessages(null);
    }
}
