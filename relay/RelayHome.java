package fr.pixelstudio.community;

import android.app.Activity;
import android.bluetooth.*;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class RelayHome extends Activity {
    private final Handler ui=new Handler(Looper.getMainLooper());
    private LinearLayout group;
    private String selected="";
    private boolean notices=true,reminders=false,titles=false,messages=false;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private static String tr(String s){return Strings.tr(s);}
    private <T extends TextView> T row(T t,String label,int color,int bg,int size){
        t.setText(label);t.setTextColor(color);t.setTextSize(size);t.setAllCaps(false);
        t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        t.setPadding(dp(14),dp(10),dp(14),dp(10));
        if(bg!=0){
            GradientDrawable box=new GradientDrawable();box.setColor(bg);box.setCornerRadius(dp(14));
            t.setBackground(box);t.setMinHeight(dp(48));
        }
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(6);
        group.addView(t,lp);return t;
    }
    private void note(String text){row(new TextView(this),text,0xff484853,0,15);}
    private Button action(String s,boolean primary,Runnable task){
        Button b=row(new Button(this),s,primary?0xffffffff:0xff0063cd,primary?0xff0063cd:0xffffffff,16);
        b.setOnClickListener(v->task.run());return b;
    }
    private void toggle(String s,boolean value,java.util.function.Consumer<Boolean> action){
        Switch b=row(new Switch(this),s,0xff171721,0xffffffff,16);
        b.setChecked(value);b.setOnCheckedChangeListener((v,on)->{action.accept(on);show();});
    }
    private final Runnable update=new Runnable(){
        public void run(){
            if(status!=null)status.setText(tr(RelayListener.connected()?"Connecté":RelayListener.live==null?"Accès requis":"Connexion…"));
            ui.postDelayed(this,1000);
        }
    };
    private TextView status;
    @Override public void onCreate(Bundle b){
        super.onCreate(b);Strings.init(this);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(0xfff2f2f7);
        group=new LinearLayout(this);group.setOrientation(LinearLayout.VERTICAL);
        group.setPadding(dp(16),dp(20),dp(16),dp(32));scroll.addView(group);
        if(Build.VERSION.SDK_INT>=35)scroll.setOnApplyWindowInsetsListener((v,i)->{
            android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(a.left,a.top,a.right,a.bottom);return i;
        });
        setContentView(scroll);
    }
    @Override public void onResume(){super.onResume();show();ui.post(update);}
    @Override public void onPause(){ui.removeCallbacks(update);super.onPause();}
    @Override public void onRequestPermissionsResult(int code,String[] p,int[] g){show();}
    private void settings(String screen){
        try{startActivity(new Intent(screen));}
        catch(ActivityNotFoundException e){startActivity(new Intent(Settings.ACTION_SETTINGS));}
    }
    private void show(){
        status=null;group.removeAllViews();
        row(new TextView(this),"Pixel Relay",0xff171721,0,30);
        SharedPreferences p=getSharedPreferences("relay",0);
        boolean active=p.contains("peer");
        if(active){
            note(p.getString("name","Android"));
            status=row(new TextView(this),tr("Connexion…"),0xff0063cd,0xffffffff,17);
            action(tr("Arrêter"),true,()->{p.edit().clear().apply();RelayListener.refresh();selected="";show();});
        }else note(tr("Dans Pixel Studio, ouvre Réglages → Android → Autre téléphone → Relier un Android."));
        if(Build.VERSION.SDK_INT>=31&&checkSelfPermission("android.permission.BLUETOOTH_CONNECT")!=0){
            action(tr("Autoriser le Bluetooth"),true,()->requestPermissions(new String[]{"android.permission.BLUETOOTH_CONNECT"},1));
            return;
        }
        action(tr("Accès aux notifications"),false,()->settings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        if(active)return;
        action(tr("Réglages Bluetooth"),false,()->settings(Settings.ACTION_BLUETOOTH_SETTINGS));
        note(tr("Téléphones jumelés"));
        BluetoothAdapter radio=BluetoothAdapter.getDefaultAdapter();
        String name=null;
        try{
            if(radio==null||!radio.isEnabled()){note(tr("Bluetooth désactivé"));return;}
            int count=0;
            for(BluetoothDevice d:radio.getBondedDevices()){
                if(d.getType()==BluetoothDevice.DEVICE_TYPE_LE||!RelayEvent.possiblePhone(d.getName()))continue;
                String addr=d.getAddress(),label=AndroidAlert.clean(d.getName());
                if(label.isEmpty())label="Android";
                boolean chosen=addr.equals(selected);
                if(chosen)name=label;
                action(label+" · "+addr.substring(12)+(chosen?"  ✓":""),chosen,()->{selected=addr;show();});count++;
            }
            if(count==0)note(tr("Aucun Android jumelé."));
        }catch(SecurityException denied){note(tr("Accès requis"));return;}
        if(name==null)return;
        final String peerName=name;
        note(tr("Ce téléphone partage l’identité de l’app, les champs sélectionnés et le titre des rappels. Choisis un appareil de confiance."));
        toggle(tr("Notifications"),notices,v->notices=v);
        if(notices){
            toggle(tr("Titre"),titles,v->titles=v);
            toggle(tr("Message"),messages,v->messages=v);
        }
        toggle(tr("Rappels"),reminders,v->reminders=v);
        if(!notices&&!reminders)return;
        action(tr("Partager les alertes"),true,()->{
            if(RelayListener.live==null){settings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);return;}
            p.edit().putString("peer",selected).putString("name",peerName)
                .putInt("flags",(notices?1:0)|(reminders?2:0))
                .putBoolean("title",notices&&titles).putBoolean("body",notices&&messages).apply();
            RelayListener.refresh();show();
        });
    }
}
