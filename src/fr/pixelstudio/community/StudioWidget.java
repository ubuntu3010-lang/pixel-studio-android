package fr.pixelstudio.community;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;

// Shortcuts only. Tapping the widget never overrides a running tool or changes mode.
public final class StudioWidget extends AppWidgetProvider {
    static final String[] TOOLS={"timer","art","message"};
    private static final String[] LABELS={"Minuteur","Dessin","Message"};
    @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids){
        Strings.init(c);
        int[] controls={R.id.timer_tool,R.id.art_tool,R.id.message_tool};
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.studio_widget);
        for(int i=0;i<TOOLS.length;i++){
            Intent action=new Intent(c,Main.class).putExtra("tool",TOOLS[i])
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
            v.setTextViewText(controls[i],Strings.tr(LABELS[i]));
            v.setOnClickPendingIntent(controls[i],PendingIntent.getActivity(c,30+i,action,
                PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        }
        for(int id:ids)manager.updateAppWidget(id,v);
    }
    static void refresh(Context c){
        AppWidgetManager manager=AppWidgetManager.getInstance(c);
        if(manager!=null)new StudioWidget().onUpdate(c,manager,manager.getAppWidgetIds(new ComponentName(c,StudioWidget.class)));
    }
}
