package fr.pixelstudio.community;
public class AndroidAlertTest {
    public static void main(String[] args){
        for(int fields=1;fields<=7;fields++){
            String text=AndroidAlert.compose(fields,false,"Chat","Alex","Bonjour","Rappels");
            assert text.contains("Chat")==((fields&1)!=0);
            assert text.contains("Alex")==((fields&2)!=0);
            assert text.contains("Bonjour")==((fields&4)!=0);
            assert AndroidAlert.compose(fields,true,"Tasks","Lire","secret","Rappels").equals("Rappels · Lire");
        }
        assert AndroidAlert.reminder("x","reminder");
        assert AndroidAlert.reminder("x","event");
        assert AndroidAlert.reminder("com.google.android.calendar",null);
        assert AndroidAlert.reminder("com.samsung.android.app.reminder",null);
        assert AndroidAlert.reminder("com.google.android.apps.tasks",null);
        assert !AndroidAlert.reminder("com.google.android.apps.tasks","msg");
        assert !AndroidAlert.reminder("chat",null);
        assert AndroidAlert.compose(2,false,"App",null,"secret","Rappels").isEmpty();
        assert AndroidAlert.clean("a\nb\u202ec").equals("a b c");
        AlertPriority.Alert a=new AlertPriority.Alert(true,"1","android:tasks","com.apple.reminders","Lire",0);
        AlertPriority.Alert b=new AlertPriority.Alert(1,"com.apple.reminders","Lire",0);
        assert a.kind().equals(b.kind());
        assert a.matches(true,"1")&&!a.matches(false,"1")&&!b.matches(true,"1");
        assert !AlertPriority.wins(AlertPriority.DEFAULT,"Nuit",a.rank);
        System.out.println("OK: Android sources, fields, titles, cross-source IDs and reminder priority");
    }
}
