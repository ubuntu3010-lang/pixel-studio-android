package fr.pixelstudio.community;

// One pending alert in RAM, never carried across a silent period or a disconnect.
final class AlertPriority {
    static final String DEFAULT="Coucher,Météo,Emploi du temps,Lecture,Personnalisé,Rappels Apple,Notifications,Horloge";
    static String upgraded(String order){
        if(valid(order))return order;
        if(order==null||order.contains("Personnalisé"))return DEFAULT;
        String next=order.replace("Rappels Apple","Personnalisé,Rappels Apple");
        return valid(next)?next:DEFAULT;
    }
    static boolean valid(String order){
        if(order==null)return false;
        java.util.List<String> values=java.util.Arrays.asList(order.split(",",-1));
        String[] keys=DEFAULT.split(",");
        return values.size()==keys.length && values.containsAll(java.util.Arrays.asList(keys));
    }
    static String kind(String app){
        return "com.apple.reminders".equalsIgnoreCase(app)?"Rappels Apple":"Notifications";
    }
    static boolean wins(String order,String mode,String app){
        if("Maison".equals(mode))return true;
        java.util.List<String> keys=java.util.Arrays.asList(order.split(","));
        if(mode!=null&&mode.startsWith("Perso#"))mode="Personnalisé";
        int rank=keys.indexOf(kind(app));
        return rank>=0 && rank<keys.indexOf(mode);
    }
    static final long MAX_AGE = 20 * 60_000L;
    static final class Alert {
        final int id;
        final String app, text;
        final long received;
        Alert(int id, String app, String text, long received) {
            this.id=id;
            this.app=app;
            this.text=text;
            this.received=received;
        }
    }
    private Alert pending;
    static boolean protectedMode(String mode) {
        return "Météo".equals(mode) || "Emploi du temps".equals(mode);
    }
    void defer(Alert alert) { pending=alert; }
    void clear() { pending=null; }
    void remove(int id) { if(pending!=null && pending.id==id)clear(); }
    Alert peek() { return pending; }
    Alert transition(String mode, boolean allowed, long now) {
        if(pending==null)return null;
        if(now-pending.received>=MAX_AGE){clear();return null;}
        if(!allowed && protectedMode(mode))return null;
        Alert next=pending;
        clear();
        return allowed?next:null;
    }
}
