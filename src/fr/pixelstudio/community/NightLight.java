package fr.pixelstudio.community;

// The panel's global brightness command stops at 1. Below that, dim the
// RGB values in each text block without changing the clock or its refresh rate.
final class NightLight {
    static final int DEFAULT_DIVISOR=8;
    static boolean valid(double level){
        return (level>=1 && level<=100 && level==Math.floor(level))||
            level==1.0/2||level==1.0/4||level==1.0/8||level==1.0/16||level==1.0/32;
    }
    static int divisor(double level){
        return level<1&&valid(level)?(int)Math.round(1/level):1;
    }
    static double level(int hardware,int divisor){
        if(hardware!=1)return hardware;
        // The background service can read old preferences before the UI starts.
        if(divisor==48||divisor==64)return 1.0/32;
        return valid(1.0/divisor)?1.0/divisor:1;
    }
    static int rgb(int color,int divisor){
        if(divisor<=1)return color;
        int result=0;
        for(int shift=0;shift<=16;shift+=8){
            int channel=(color>>shift)&255;
            result|=((channel+divisor/2)/divisor)<<shift;
        }
        // Even a very dark custom color must not turn a nonzero clock black.
        if(result==0&&(color&0xffffff)!=0){
            int best=0;
            for(int shift=8;shift<=16;shift+=8)
                if(((color>>shift)&255)>((color>>best)&255))best=shift;
            return 1<<best;
        }
        return result;
    }
    static boolean dim(String mode){
        return "Nuit".equals(mode)||"Heure seule".equals(mode)||"Coucher".equals(mode);
    }
}
