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
        final String key,rank;
        final boolean android;
        final String app, text;
        final long received;
        Alert(int id, String app, String text, long received) {
            this(false,String.valueOf(id),app,app,text,received);
        }
        Alert(boolean android,String key,String app,String rank,String text,long received){
            this.android=android;
            this.key=key;
            this.rank=rank;
            this.app=app;
            this.text=text;
            this.received=received;
        }
        String kind(){return AlertPriority.kind(rank);}
        boolean matches(boolean local,String token){
            return android==local&&(token==null||key.equals(token));
        }
    }
    private Alert pending;
    static boolean protectedMode(String mode) {
        return "Météo".equals(mode) || "Emploi du temps".equals(mode);
    }
    void defer(Alert alert) { pending=alert; }
    void clear() { pending=null; }
    void remove(int id) { if(pending!=null && pending.matches(false,String.valueOf(id)))clear(); }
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
