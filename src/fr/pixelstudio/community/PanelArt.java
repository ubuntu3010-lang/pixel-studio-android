package fr.pixelstudio.community;

// Legacy drafts are untagged 64x16. Other sizes carry their own dimensions,
// independent of the last panel that happened to be connected.
final class PanelArt {
    private final String data;
    private final int width,height;
    private PanelArt(String data,int w,int h){this.data=data;width=w;height=h;}
    static PanelArt read(String encoded){
        if(encoded==null||encoded.length()>448*32+8)return null;
        int split=encoded.indexOf(':'),w=64,h=16;
        if(split>=0){
            String size=encoded.substring(0,split);
            if(!size.matches("[1-9][0-9]{1,2}x(16|32)"))return null;
            w=Integer.parseInt(size.substring(0,size.indexOf('x')));
            h=Integer.parseInt(size.substring(size.length()-2));
            if(w<32||w>448||w%8!=0)return null;
            encoded=encoded.substring(split+1);
        }
        if(encoded.length()!=w*h||!encoded.matches("[01]+"))return null;
        return new PanelArt(encoded,w,h);
    }
    boolean empty(){return data.indexOf('1')<0;}
    String fit(PanelProfile p){
        if(width==p.width&&height==p.rows)return data;
        // Project each lit source cell to at least one LED, including thin strokes.
        double scale=Math.min((double)p.width/width,(double)p.rows/height);
        int w=Math.max(1,(int)Math.round(width*scale)),h=Math.max(1,(int)Math.round(height*scale));
        int left=(p.width-w)/2,top=(p.rows-h)/2;
        char[] result=new char[p.width*p.rows];
        java.util.Arrays.fill(result,'0');
        for(int i=0;i<data.length();i++){
            if(data.charAt(i)!='1')continue;
            int x=i%width,y=i/width;
            int x0=x*w/width,y0=y*h/height;
            int x1=Math.max(x0+1,(x+1)*w/width),y1=Math.max(y0+1,(y+1)*h/height);
            for(int j=y0;j<y1;j++)for(int k=x0;k<x1;k++)result[(top+j)*p.width+left+k]='1';
        }
        return new String(result);
    }
    byte[] frame(int color,int speed,PanelProfile p){
        String fitted=fit(p);
        int[] pixels=new int[fitted.length()];
        for(int i=0;i<pixels.length;i++)if(fitted.charAt(i)=='1')pixels[i]=-1;
        return PixelFrame.nativeRaster(pixels,p.width,color,speed,p);
    }
}
