package fr.pixelstudio.community;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;

public class Main extends Activity {
    private WebView preview;
    private Panel panel;
    private final android.os.Handler handler = new android.os.Handler();
    private String weather = "Chargement de la météo…";
    private long weatherAt;
    private static boolean enabled(org.json.JSONObject categories,String key){
        org.json.JSONObject option=categories==null?null:categories.optJSONObject(key);
        return option==null||option.optBoolean("on",true);
    }
    private boolean visible;
    private void publish() {
        preview.evaluateJavascript("window.weatherBulletin="+org.json.JSONObject.quote(weather)+";if(window.render)render()", null);
    }
    private final Runnable refresh = new Runnable() {
        public void run() {
            handler.removeCallbacks(this);
            if(!visible)return;
            org.json.JSONObject categories=null;
            try {
                String config=getSharedPreferences("routine",0).getString("settings","{}");
                categories=new org.json.JSONObject(config).optJSONObject("categories");
            } catch(org.json.JSONException ignored){}
            long now=android.os.SystemClock.elapsedRealtime();
            if(enabled(categories,"weather") && (weatherAt==0||now-weatherAt>=900000L)){
                weatherAt=now;
                new Thread(() -> {
                    String result;
                    try { result = Weather.bulletin(Main.this); }
                    catch (Exception failure) { android.util.Log.w("PixelWeather", "Échec de la mise à jour", failure); result = Strings.tr("Météo indisponible."); }
                    final String report = result;
                    runOnUiThread(() -> {
                        if (!isDestroyed()) { weather = report; publish(); }
                    });
                }).start();
            }
            handler.postDelayed(this, 60000);
        }
    };
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Strings.init(this);
        weather=Strings.tr(weather);
        Routine.schedule(this);
        Iphone.resume(this);
        getWindow().setStatusBarColor(0xff151931);
        preview = new WebView(this);
        preview.getSettings().setJavaScriptEnabled(true);
        preview.getSettings().setDomStorageEnabled(true);
        preview.getSettings().setAllowContentAccess(false);
        panel = new Panel(this,preview);
        preview.addJavascriptInterface(panel,"Panel");
        preview.addJavascriptInterface(new Settings(), "Planning");
        preview.setWebViewClient(new android.webkit.WebViewClient(){
            @Override public void onPageFinished(WebView view, String url){ publish(); }
        });
        preview.loadUrl("file:///android_asset/index.html");
        setContentView(preview);
    }
    public final class Settings {
        @android.webkit.JavascriptInterface public String language(){return Strings.config();}
        @android.webkit.JavascriptInterface public String location(){return Weather.location(Main.this);}
        @android.webkit.JavascriptInterface public boolean languageSet(String code){
            if(!Strings.set(Main.this,code))return false;
            runOnUiThread(Main.this::recreate);
            return true;
        }
        @android.webkit.JavascriptInterface public boolean locationSet(String name,double lat,double lon){
            if(!Weather.save(Main.this,name,lat,lon))return false;
            runOnUiThread(Main.this::recreate);
            return true;
        }
        @android.webkit.JavascriptInterface public String week(int year,int month,int day){
            return SchoolWeek.at(year,month,day);
        }
        @android.webkit.JavascriptInterface public String names(String json,String week){
            try{
                org.json.JSONArray rows=new org.json.JSONArray(json);
                java.util.List<String> values=new java.util.ArrayList<>();
                for(int i=0;i<rows.length();i++)values.add(rows.getString(i));
                return new org.json.JSONArray(SchoolWeek.select(values,week)).toString();
            }catch(org.json.JSONException e){return "[]";}
        }
        @android.webkit.JavascriptInterface public boolean power(boolean enabled){return Routine.power(Main.this,enabled);}
        @android.webkit.JavascriptInterface public boolean powered(){return Routine.powered(Main.this);}
        @android.webkit.JavascriptInterface public String effective(String mode){return Routine.effective(Main.this,mode);}
        @android.webkit.JavascriptInterface public void iphone(String action) {
            runOnUiThread(()->{
                android.content.Intent i=new android.content.Intent(Main.this,Iphone.class);
                if("stop".equals(action)||"forget".equals(action)){
                    android.content.SharedPreferences.Editor edit=Iphone.prefs(Main.this).edit();
                    if("forget".equals(action)){edit.remove("peer").remove("fields");AppFilters.clear(Main.this);}
                    edit.putBoolean("auto",false).apply();stopService(i);
                }
                if("start".equals(action)&&Iphone.prefs(Main.this).contains("peer"))Iphone.prefs(Main.this).edit().putBoolean("auto",true).apply();
                if("start".equals(action)||"allow".equals(action))startService(i.setAction(action));
                if("home".equals(action)){
                    getSharedPreferences("routine",0).edit().putString("returned",Iphone.today()).apply();
                    getSystemService(android.app.NotificationManager.class).cancel(15);
                    Routine.schedule(Main.this);
                }
            });
        }
        @android.webkit.JavascriptInterface public String priorityOrder(){return Iphone.order(Main.this);}
        @android.webkit.JavascriptInterface public boolean saveOrder(String order,String events){
            if(!AlertPriority.valid(order))return false;
            synchronized(Routine.class){
                boolean ok=getSharedPreferences("routine",0).edit()
                        .putString("order",order).putString("events",events).commit();
                if(ok){
                    String previous=Iphone.mode;
                    String current=Routine.schedule(Main.this);
                    if(!current.equals(previous) && !Routine.isClock(current))
                        getSystemService(android.app.NotificationManager.class).cancel(15);
                }
                return ok;
            }
        }
        @android.webkit.JavascriptInterface public boolean deferMorning(){return Iphone.deferEnabled(Main.this);}
        @android.webkit.JavascriptInterface public boolean setDeferMorning(boolean value){
            boolean saved=Iphone.prefs(Main.this).edit().putBoolean("deferMorning",value).commit();
            Iphone.filtersChanged();
            return saved;
        }
        @android.webkit.JavascriptInterface public int notificationFields(){return Iphone.notificationFields(Main.this);}
        @android.webkit.JavascriptInterface public boolean notificationFieldsSet(int fields){return Iphone.setFields(Main.this,fields);}
        @android.webkit.JavascriptInterface public String appFilters(){return AppFilters.list(Main.this);}
        @android.webkit.JavascriptInterface public boolean filterApp(String id,boolean allow){
            return AppFilters.set(Main.this,id,allow);
        }
        @android.webkit.JavascriptInterface public String appleState() {
            return new org.json.JSONArray().put(Iphone.running).put(Iphone.confirm).put(Iphone.status).put(Iphone.label).put(Iphone.prefs(Main.this).contains("peer")).put(AppFilters.revision).put(Iphone.shownKind()).toString();
        }
        @android.webkit.JavascriptInterface public String load() {
            return getSharedPreferences("routine", MODE_PRIVATE).getString("settings", "");
        }
        @android.webkit.JavascriptInterface public boolean save(String config, String events, String subjects) {
            synchronized (Routine.class) {
                boolean saved = getSharedPreferences("routine", MODE_PRIVATE).edit()
                        .putString("settings",config).putString("events",events)
                        .putString("subjects",subjects).commit();
                if (saved) {
                    getSystemService(android.app.NotificationManager.class).cancel(15);
                    Routine.schedule(Main.this);
                    handler.post(refresh);
                }
                return saved;
            }
        }
    }
    @Override public void onActivityResult(int request,int result,android.content.Intent data) {
        super.onActivityResult(request,result,data);
        if(request==Panel.ENABLE && result==RESULT_OK) panel.begin();
    }
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] grants) {
        super.onRequestPermissionsResult(code,names,grants);
        if(code==Panel.PERMISSION) {
            if(grants.length>0 && grants[0]==0) panel.begin();
            else panel.denied();
        }
    }
    @Override public void onBackPressed(){
        preview.evaluateJavascript("typeof goBack==='function' && goBack()",result->{
            if(!"true".equals(result)&&!isFinishing())super.onBackPressed();
        });
    }
    @Override public void onDestroy() { panel.release(); super.onDestroy(); }
    @Override public void onStop() { panel.stop("Recherche interrompue"); super.onStop(); }
    @Override public void onPause() { handler.removeCallbacks(refresh); preview.onPause(); preview.pauseTimers(); visible=false; super.onPause(); }
    @Override public void onResume() { super.onResume();visible=true; preview.onResume(); preview.resumeTimers(); panel.status(); refresh.run(); }
}
