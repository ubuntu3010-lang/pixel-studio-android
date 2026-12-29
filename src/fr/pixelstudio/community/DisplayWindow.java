package fr.pixelstudio.community;

// A reminder is a brief overlay, even on legacy plans with a 15-minute reading slot.
final class DisplayWindow {
    static final long BRIEF_MS=30_000L;
    static boolean reminder(String mode){
        return "Lecture".equals(mode)||"Coucher".equals(mode);
    }
    static long until(String mode,long start,long next){
        return reminder(mode)?Math.min(next,start+BRIEF_MS):next;
    }
    static String after(String mode,boolean automaticNight){
        return "Coucher".equals(mode)&&automaticNight?"Nuit":"Maison";
    }
    static long remaining(long end,long now){
        return Math.max(1,Math.min(60_000L,end-now));
    }
}
