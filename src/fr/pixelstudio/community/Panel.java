package fr.pixelstudio.community;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.provider.Settings;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import org.json.JSONObject;
import java.util.*;

final class Panel {
    static final int ENABLE = 71, PERMISSION = 72;
    private static final String LOCATION = Manifest.permission.ACCESS_COARSE_LOCATION;
    private final Activity host;
    private final WebView view;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
    private final SharedPreferences prefs;
    private final Map<String,BluetoothDevice> found = new HashMap<>();
    private BluetoothLeScanner scanner;
    private ScanCallback scan;
    private final Runnable finishScan = () -> stop("Recherche terminée");
    Panel(Activity host, WebView view) {
        this.host = host;
        this.view = view;
        prefs = host.getSharedPreferences("panel", Context.MODE_PRIVATE);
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

    @JavascriptInterface public void status() {
        main.post(() -> {
            if(scan!=null)return;
            String address=prefs.getString("address","");
            emit("saved",address);
            if(LedService.automatic(host)){
                if(LedService.ready)emit("connected",LedService.status,address,LedService.report);
                else emit("busy",LedService.status);
                return;
            }
            if(!address.isEmpty()){emit("idle","Reconnexion suspendue");return;}
            if(LedService.status.startsWith("Panneau incompatible")){emit("idle",LedService.status);return;}
            if (adapter == null || !host.getPackageManager().hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE))
                emit("idle","Bluetooth LE indisponible");
            else if (!adapter.isEnabled()) emit("idle","Bluetooth désactivé");
            else if (!locationOn()) emit("location","Active la localisation Android pour détecter les appareils BLE.");
            else emit("idle","Prêt à rechercher");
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
    @JavascriptInterface public void disconnect(){main.post(()->{LedService.pause(host,false);status();});}
    @JavascriptInterface public void forget(){main.post(()->{LedService.pause(host,true);status();});}
    @JavascriptInterface public void resume(){
        main.post(()->{String a=prefs.getString("address","");if(!a.isEmpty()){stop("Recherche terminée");LedService.select(host,a);status();}});
    }
    @JavascriptInterface public void test(){LedService.test();}
    private PanelText renderer;
    private PanelProfile previewProfile=PanelProfile.DEFAULT;
    @JavascriptInterface public String dimensions(){
        PanelProfile p=PanelProfile.identify(prefs.getInt("type",PanelProfile.DEFAULT.type));
        previewProfile=p==null?PanelProfile.DEFAULT:p;
        return previewProfile.width+"x"+previewProfile.height;
    }
    @JavascriptInterface public String preview(String text){
        if(renderer==null)renderer=new PanelText(host);
        return android.util.Base64.encodeToString(renderer.message(text,0xffffff,50,previewProfile),android.util.Base64.NO_WRAP);
    }
    @JavascriptInterface public int speed(){return prefs.getInt("speed",40);}
    @JavascriptInterface public int nightLevel(){return prefs.getInt("night",1);}
    @JavascriptInterface public void display(String color,int day,int night,double speed){
        if(!color.matches("#[a-fA-F0-9]{6}")||day<1||day>100||night<1||night>100)return;
        prefs.edit().putInt("color",android.graphics.Color.parseColor(color)).putInt("day",day)
            .putInt("night",night).putInt("speed",Math.max(1,Math.min(100,(int)Math.round(50*speed)))).apply();
        LedService.changed();
    }
    void denied() { emit("denied","Autorise la localisation pour la recherche BLE dans les permissions de Pixel Studio."); }

    void begin() {
        if (scan != null || LedService.automatic(host) || host.isDestroyed()) return;
        if (adapter == null) { status(); return; }
        if (!adapter.isEnabled()) {
            host.startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),ENABLE);
            return;
        }
        if (host.checkSelfPermission(LOCATION) != PackageManager.PERMISSION_GRANTED) {
            host.requestPermissions(new String[]{LOCATION},PERMISSION);
            return;
        }
        if (!locationOn()) { status(); return; }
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
                ScanRecord record = result.getScanRecord();
                String name = record == null ? null : record.getDeviceName();
                if (name == null) name = device.getName();
                if (name == null && found.containsKey(address)) return;
                found.put(address,device);
                boolean service = record != null && record.getServiceUuids() != null &&
                        record.getServiceUuids().contains(new ParcelUuid(uuid("00fa")));
                emit("device",address,name==null?"Sans nom":name,String.valueOf(result.getRssi()),String.valueOf(service));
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
    @JavascriptInterface public void connect(String address) {
        main.post(() -> {
            if (LedService.automatic(host) || host.isDestroyed() || !found.containsKey(address)) return;
            stop("Recherche terminée");
            LedService.select(host,address);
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
