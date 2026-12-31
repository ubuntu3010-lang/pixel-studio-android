package fr.pixelstudio.community;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.content.Intent;
import android.webkit.WebView;

public class Main extends Activity {
    private WebView preview;
    private boolean newInstall;
    private PanelScope scope;
    private boolean reopenPanels;
    void changePanel(){
        if(isDestroyed()||reopenPanels)return;
        reopenPanels=true;
        recreate();
    }
    @Override protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);
        state.putBoolean("panels",reopenPanels);
    }
    private Panel panel;
    private BackupFiles backups;
    private final android.os.Handler handler = new android.os.Handler();
    private String weather = "Chargement de la météo…";
    private long weatherAt;
    private boolean loadingWeather;
    private static boolean enabled(org.json.JSONObject categories,String key){
        org.json.JSONObject option=categories==null?null:categories.optJSONObject(key);
        return option==null||option.optBoolean("on",true);
    }
    private boolean visible;
    private void publish() {
        preview.evaluateJavascript("window.weatherBulletin="+org.json.JSONObject.quote(weather)+";if(window.weatherChanged)weatherChanged();if(window.render)render()", null);
    }
    private void fetchWeather(){
        if(loadingWeather||isDestroyed())return;
        loadingWeather=true;
        weather=Strings.tr("Chargement de la météo…");publish();
        new Thread(()->{
            String result;
            try{result=Weather.bulletin(scope);}
            catch(Exception e){
                android.util.Log.w("PixelWeather",e.getClass().getSimpleName());
                result=Strings.tr("Météo indisponible.");
            }
            final String report=result;
            runOnUiThread(()->{
                loadingWeather=false;
                if(isDestroyed())return;
                weatherAt=report.equals(Strings.tr("Météo indisponible."))?0:android.os.SystemClock.elapsedRealtime();
                weather=report;publish();
            });
        }).start();
    }
    private final Runnable refresh = new Runnable() {
        public void run() {
            handler.removeCallbacks(this);
            if(!visible||Direct.active(scope))return;
            org.json.JSONObject categories=null;
            try {
                String config=scope.getSharedPreferences("routine",0).getString("settings","{}");
                categories=new org.json.JSONObject(config).optJSONObject("categories");
            } catch(org.json.JSONException ignored){}
            long now=android.os.SystemClock.elapsedRealtime();
            if(enabled(categories,"weather") && (weatherAt==0||now-weatherAt>=900000L))fetchWeather();
            handler.postDelayed(this, 60000);
        }
    };
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        scope=PanelScope.of(this);
        newInstall=!scope.getSharedPreferences("direct",0).contains("enabled")
            &&!scope.getSharedPreferences("routine",0).contains("routine28")
            &&!scope.getSharedPreferences("routine",0).contains("settings")
            &&new PanelStore(getSharedPreferences("panel",0)).addresses().isEmpty();
        Strings.init(this);
        weather=Strings.tr(weather);
        lastAccess=accessState();
        Routine.scheduleAll(this);
        Iphone.resume(this);
        AndroidLink.resume(this);
        getWindow().setStatusBarColor(0xff151931);
        preview = new WebView(this);
        preview.getSettings().setJavaScriptEnabled(true);
        preview.getSettings().setDomStorageEnabled(true);
        preview.getSettings().setAllowContentAccess(false);
        panel = new Panel(this,preview);
        backups=new BackupFiles(this,preview);
        preview.addJavascriptInterface(backups,"Backups");
        preview.addJavascriptInterface(panel,"Panel");
        preview.addJavascriptInterface(new Settings(), "Planning");
        final String shortcut=state==null?getIntent().getStringExtra("tool"):null;
        preview.setWebViewClient(new android.webkit.WebViewClient(){
            @Override public void onPageFinished(WebView view, String url){
                publish();
                if(shortcut!=null&&java.util.Arrays.asList(StudioWidget.TOOLS).contains(shortcut))
                    view.evaluateJavascript("if(window.widgetTool)widgetTool("+org.json.JSONObject.quote(shortcut)+")",null);
            }
        });
        preview.loadUrl("file:///android_asset/index.html"+(state!=null&&state.getBoolean("panels")?"#panels":""));
        if(Build.VERSION.SDK_INT>=35)fitSystemBars();
        setContentView(preview);
    }
    @android.annotation.TargetApi(35)
    private void fitSystemBars(){
        getWindow().getDecorView().setBackgroundColor(0xff151931);
        preview.setOnApplyWindowInsetsListener((view,insets)->{
            android.graphics.Insets edges=insets.getInsets(android.view.WindowInsets.Type.systemBars()
                    |android.view.WindowInsets.Type.displayCutout()|android.view.WindowInsets.Type.ime());
            android.view.ViewGroup.MarginLayoutParams lp=(android.view.ViewGroup.MarginLayoutParams)view.getLayoutParams();
            if(lp.leftMargin!=edges.left||lp.topMargin!=edges.top||lp.rightMargin!=edges.right||lp.bottomMargin!=edges.bottom){
                lp.setMargins(edges.left,edges.top,edges.right,edges.bottom);
                view.setLayoutParams(lp);
            }
            return android.view.WindowInsets.CONSUMED;
        });
    }
    private static final int REQUEST=72;
    private Runnable onGranted;
    private String requesting;
    private String lastAccess;
    private String accessState(){
        java.util.Map<String,Boolean> state=new java.util.LinkedHashMap<>();
        for(String action:new String[]{"scan","connect","iphone"})state.put(action,Platform.allowed(this,action));
        state.put("notifications",Platform.notifications(this));
        state.put("exact",Platform.precise(this));
        state.put("nearby",Platform.nearby());
        return new org.json.JSONObject(state).toString();
    }
    boolean ensure(String action,Runnable next){
        if(Platform.allowed(this,action))return true;
        if(requesting!=null||isFinishing()||isDestroyed())return false;
        requesting=action;
        onGranted=next;
        requestPermissions(Platform.permissions(action),REQUEST);
        return false;
    }
    private void accessChanged(){
        if(isDestroyed())return;
        String now=accessState();
        if(!now.equals(lastAccess)){
            lastAccess=now;
            Routine.scheduleAll(this);
            Iphone.resume(this);
            AndroidLink.resume(this);
        }
        panel.status();
        preview.evaluateJavascript("if(window.updateAccess)updateAccess()",null);
    }
    private void changeAccess(String action){
        if(!"scan".equals(action)&&!"connect".equals(action)&&!"notify".equals(action)&&!"alarms".equals(action))return;
        if(!"alarms".equals(action)&&!ensure(action,()->{}))return;
        String screen=android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS;
        if("alarms".equals(action)&&Platform.nearby())screen=android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM;
        boolean alerts="notify".equals(action)&&Build.VERSION.SDK_INT>=26;
        Intent intent=alerts?new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()):
                new Intent(screen,android.net.Uri.parse("package:"+getPackageName()));
        try{startActivity(intent);}catch(android.content.ActivityNotFoundException e){panel.permissions();}
    }
    public final class Settings {
        @android.webkit.JavascriptInterface public String systemAccess(){return accessState();}
        @android.webkit.JavascriptInterface public void requestAccess(String action){
            runOnUiThread(()->changeAccess(action));
        }
        @android.webkit.JavascriptInterface public boolean newInstall(){return newInstall;}
        @android.webkit.JavascriptInterface public void chooseImage(int width,int height){
            runOnUiThread(()->{
                if(picking||isDestroyed()||!Direct.active(scope))return;
                picking=true;imageW=width;imageH=height;
                Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*")
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/png","image/jpeg","image/gif","image/webp"});
                try{startActivityForResult(i,ImageImport.REQUEST);}
                catch(RuntimeException e){imageResult("null");}
            });
        }
        @android.webkit.JavascriptInterface public boolean direct(){return Direct.active(scope);}
        @android.webkit.JavascriptInterface public boolean directNotifications(){return Direct.notifications(scope);}
        @android.webkit.JavascriptInterface public boolean setDirectNotifications(boolean enabled){return Direct.setNotifications(scope,enabled);}
        @android.webkit.JavascriptInterface public boolean clockSeconds(){return Direct.seconds(scope);}
        @android.webkit.JavascriptInterface public boolean setClockSeconds(boolean enabled){return Direct.setSeconds(scope,enabled);}
        @android.webkit.JavascriptInterface public String timerSignal(){return Direct.signal(scope);}
        @android.webkit.JavascriptInterface public boolean timerSignalSet(String text){return Direct.signal(scope,text);}
        @android.webkit.JavascriptInterface public String live(){return Direct.snapshot(scope);}
        @android.webkit.JavascriptInterface public boolean command(String key,String value){
            return Direct.command(scope,key,value);
        }
        @android.webkit.JavascriptInterface public void directSet(boolean enabled){
            Direct.switchMode(scope,enabled);
            handler.post(refresh);
        }
        @android.webkit.JavascriptInterface public String language(){return Strings.config();}
        @android.webkit.JavascriptInterface public void refreshWeather(){runOnUiThread(Main.this::fetchWeather);}
        @android.webkit.JavascriptInterface public String location(){return Weather.location(scope);}
        @android.webkit.JavascriptInterface public boolean languageSet(String code){
            if(!Strings.set(Main.this,code))return false;
            StudioWidget.refresh(Main.this);
            runOnUiThread(Main.this::recreate);
            return true;
        }
        @android.webkit.JavascriptInterface public boolean locationSet(String name,double lat,double lon){
            if(!Weather.save(scope,name,lat,lon))return false;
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
        @android.webkit.JavascriptInterface public boolean power(boolean enabled){return Routine.power(scope,enabled);}
        @android.webkit.JavascriptInterface public boolean powered(){return Routine.powered(scope);}
        @android.webkit.JavascriptInterface public String effective(String mode){
            if(DisplayWindow.reminder(mode)&&!Direct.active(scope))return scope.alerts.mode;
            return Routine.effective(scope,mode);
        }
        @android.webkit.JavascriptInterface public boolean canRecoverIphone(){
            return !Iphone.running&&Iphone.bondedPhone(Main.this)!=null;
        }
        @android.webkit.JavascriptInterface public void iphone(String action) {
            runOnUiThread(()->{
                android.content.Intent i=new android.content.Intent(Main.this,Iphone.class);
                if("stop".equals(action)||"forget".equals(action)){
                    android.content.SharedPreferences.Editor edit=Iphone.prefs(Main.this).edit();
                    if("forget".equals(action)){edit.remove("peer");for(PanelScope p:PanelScope.all(Main.this))AppFilters.forgetApple(p);}
                    edit.putBoolean("auto",false).apply();stopService(i);
                }
                boolean launch="start".equals(action)||"allow".equals(action)||"recover".equals(action);
                if(launch&&!ensure("iphone",()->iphone(action)))return;
                if("start".equals(action)&&Iphone.prefs(Main.this).contains("peer"))Iphone.prefs(Main.this).edit().putBoolean("auto",true).apply();
                if(launch)Platform.launch(Main.this,i.setAction(action),"iphone");
                if("home".equals(action)){
                    scope.getSharedPreferences("routine",0).edit().putString("returned",Iphone.today()).apply();
                    getSystemService(android.app.NotificationManager.class).cancel(scope.notice());
                    Routine.schedule(scope);
                }
            });
        }
        @android.webkit.JavascriptInterface public String priorityOrder(){return Alerts.order(scope);}
        @android.webkit.JavascriptInterface public boolean saveOrder(String order,String events){
            if(!AlertPriority.valid(order))return false;
            synchronized(Routine.class){
                boolean ok=scope.getSharedPreferences("routine",0).edit()
                        .putString("order",order).putString("events",events).commit();
                if(ok){
                    String previous=scope.alerts.mode;
                    String current=Routine.schedule(scope);
                    if(!current.equals(previous) && !Routine.isClock(current))
                        getSystemService(android.app.NotificationManager.class).cancel(scope.notice());
                }
                return ok;
            }
        }
        @android.webkit.JavascriptInterface public boolean deferMorning(){return Alerts.deferEnabled(scope);}
        @android.webkit.JavascriptInterface public boolean setDeferMorning(boolean value){
            boolean saved=scope.getSharedPreferences("iphone",0).edit().putBoolean("deferMorning",value).commit();
            scope.alerts.filtersChanged(scope);
            return saved;
        }
        @android.webkit.JavascriptInterface public int notificationFields(){return Alerts.fields(scope);}
        @android.webkit.JavascriptInterface public boolean notificationFieldsSet(int fields){return Alerts.setFields(scope,fields);}
        @android.webkit.JavascriptInterface public String appFilters(boolean local){return AppFilters.list(scope,local);}
        @android.webkit.JavascriptInterface public boolean filterApp(String id,boolean allow){
            return AppFilters.set(scope,id,allow);
        }
        @android.webkit.JavascriptInterface public String relayState(){return AndroidLink.state(Main.this);}
        @android.webkit.JavascriptInterface public String pairedPhones(){return AndroidLink.list(Main.this);}
        @android.webkit.JavascriptInterface public boolean linkAndroid(String address,int flags){
            return AndroidLink.link(scope,address,flags);
        }
        @android.webkit.JavascriptInterface public boolean pauseAndroid(boolean paused){
            return AndroidLink.pause(scope,paused);
        }
        @android.webkit.JavascriptInterface public boolean forgetAndroid(){
            return AndroidLink.forget(scope);
        }
        @android.webkit.JavascriptInterface public void bluetoothSettings(){
            runOnUiThread(()->{
                try{startActivity(new android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS));}
                catch(android.content.ActivityNotFoundException e){startActivity(new android.content.Intent(android.provider.Settings.ACTION_SETTINGS));}
            });
        }
        @android.webkit.JavascriptInterface public int androidSources(){return AndroidNotifications.options(scope);}
        @android.webkit.JavascriptInterface public boolean androidSourcesSet(int flags){
            return AndroidNotifications.configure(scope,flags);
        }
        @android.webkit.JavascriptInterface public int androidAccess(){return AndroidNotifications.access(scope);}
        @android.webkit.JavascriptInterface public void androidSettings(){
            runOnUiThread(()->{
                try{startActivity(new android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));}
                catch(android.content.ActivityNotFoundException e){
                    startActivity(new android.content.Intent(android.provider.Settings.ACTION_SETTINGS));
                }
            });
        }
        @android.webkit.JavascriptInterface public String appleState() {
            AlertPriority.Alert alert=scope.alerts.visible(scope);
            return new org.json.JSONArray().put(Iphone.running).put(Iphone.confirm).put(Iphone.status).put(alert==null?"":alert.text).put(Iphone.prefs(Main.this).contains("peer")).put(AppFilters.revision).put(alert==null?"Notifications":alert.kind()).put(alert!=null&&alert.android).toString();
        }
        @android.webkit.JavascriptInterface public String load() {
            return scope.getSharedPreferences("routine", MODE_PRIVATE).getString("settings", "");
        }
        @android.webkit.JavascriptInterface public boolean save(String config, String events, String subjects) {
            synchronized (Routine.class) {
                boolean saved = scope.getSharedPreferences("routine", MODE_PRIVATE).edit()
                        .putString("settings",config).putString("events",events)
                        .putString("subjects",subjects).commit();
                if (saved) {
                    getSystemService(android.app.NotificationManager.class).cancel(scope.notice());
                    Routine.schedule(scope);
                    handler.post(refresh);
                }
                return saved;
            }
        }
    }
    private boolean picking;
    private int imageW,imageH;
    private void imageResult(String frames){
        picking=false;
        if(!isDestroyed()&&!reopenPanels&&!scope.retired)
            preview.evaluateJavascript("if(window.imageResult)imageResult("+frames+","+imageW+","+imageH+")",null);
    }
    @Override public void onActivityResult(int request,int result,android.content.Intent data) {
        super.onActivityResult(request,result,data);
        if(request==ImageImport.REQUEST&&picking){
            if(result!=RESULT_OK||data==null){imageResult("[]");return;}
            new Thread(()->{
                try{
                    String frames=ImageImport.decode(getContentResolver(),data.getData(),imageW,imageH);
                    runOnUiThread(()->imageResult(frames));
                }catch(java.io.IOException|RuntimeException|OutOfMemoryError problem){
                    runOnUiThread(()->imageResult("null"));
                }
            },"PixelImage").start();
            return;
        }
        if(request==BackupFiles.EXPORT||request==BackupFiles.IMPORT)backups.result(request,result,data);
        if(request==Panel.ENABLE){
            if(result==RESULT_OK)panel.begin();else panel.stopDisabled();
        }
    }
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] grants) {
        super.onRequestPermissionsResult(code,names,grants);
        if(code!=REQUEST)return;
        String action=requesting;
        Runnable next=onGranted;
        requesting=null;
        onGranted=null;
        if(action!=null&&next!=null){
            if(grants.length>0&&Platform.allowed(this,action))next.run();
            else{
                if("scan".equals(action))panel.denied();
                preview.evaluateJavascript("if(window.accessDenied)accessDenied("+org.json.JSONObject.quote(action)+")",null);
            }
        }
        accessChanged();
    }
    @Override public void onBackPressed(){
        preview.evaluateJavascript("typeof goBack==='function' && goBack()",result->{
            if(!"true".equals(result)&&!isFinishing())super.onBackPressed();
        });
    }
    @Override public void onDestroy() {
        panel.release();
        handler.removeCallbacksAndMessages(null);
        android.view.ViewParent parent=preview.getParent();
        if(parent instanceof android.view.ViewGroup)((android.view.ViewGroup)parent).removeView(preview);
        preview.destroy();
        super.onDestroy();
    }
    @Override public void onStop() { panel.stop("Recherche interrompue"); super.onStop(); }
    @Override public void onPause() { handler.removeCallbacks(refresh); preview.onPause(); preview.pauseTimers(); visible=false; super.onPause(); }
    @Override public void onResume() { super.onResume();visible=true; preview.onResume(); preview.resumeTimers(); preview.evaluateJavascript("if(window.restorePreview)restorePreview()",null); accessChanged(); refresh.run(); }
}
