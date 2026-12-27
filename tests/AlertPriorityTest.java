package fr.pixelstudio.community;

public class AlertPriorityTest {
    public static void main(String[] args) {
        AlertPriority q=new AlertPriority();
        AlertPriority.Alert a=new AlertPriority.Alert(1,"app1","Messages",0);
        AlertPriority.Alert b=new AlertPriority.Alert(2,"app2","Rappels · Essai",60_000);
        String top="Notifications,Coucher,Météo,Emploi du temps,Lecture,Rappels Apple,Horloge";
        assert AlertPriority.upgraded(top).startsWith("Notifications,");
        top=AlertPriority.upgraded(top);
        assert AlertPriority.wins(top,"Perso#0","app1");
        assert !AlertPriority.wins(AlertPriority.DEFAULT,"Perso#0","app1");
        assert AlertPriority.valid(top) && !AlertPriority.valid(top.replace("Météo","Coucher"));
        assert AlertPriority.wins(top,"Météo","app1");
        assert !AlertPriority.wins(top,"Météo","com.apple.reminders");
        for(String quiet:new String[]{"Nuit","Éteint","Arrêt manuel","Heure seule"}){
            for(String app:new String[]{"app1","com.apple.reminders"}){
                assert !AlertPriority.wins(top,quiet,app);
            }
        }
        assert !AlertPriority.wins(top,"Cours","app1");
        assert !AlertPriority.wins(AlertPriority.DEFAULT,"Météo","app1");
        assert AlertPriority.wins(AlertPriority.DEFAULT,"Horloge","app1");
        q.defer(a);
        assert q.transition("Emploi du temps",true,120_000)==a;
        q.defer(a);
        for(String mode:new String[]{"Météo","Emploi du temps"}){
            assert q.transition(mode,false,120_000)==null && q.peek()==a;
        }
        q.defer(b);
        q.remove(1);
        assert q.transition("Maison",true,900_000)==b;
        assert q.transition("Maison",true,901_000)==null;
        q.defer(a);
        assert q.transition("Horloge",true,120_000)==a;
        for(String mode:new String[]{"Nuit","Éteint","Cours","Lecture","Coucher","Arrêt manuel","Heure seule"}){
            q.defer(a);
            assert q.transition(mode,false,120_000)==null && q.peek()==null;
        }
        q.defer(a);
        q.remove(1);
        assert q.transition("Maison",true,40_000)==null;
        q.defer(a);
        assert q.transition("Maison",true,AlertPriority.MAX_AGE)==null;
        System.out.println("OK: priority, latest only, dismissal, expiry, silence");
    }
}
