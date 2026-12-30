package fr.pixelstudio.community;

import java.util.Arrays;

// Layout is shared by the WebView preview, live tools and scheduled BLE output.
final class PanelLayout {
    private PanelLayout(){}
    static final int[][] SMALL={
        {14,17,17,17,17,17,14}, {4,12,4,4,4,4,14}, {14,17,1,2,4,8,31},
        {30,1,1,14,1,1,30}, {2,6,10,18,31,2,2}, {31,16,16,30,1,1,30},
        {14,16,16,30,17,17,14}, {31,1,2,4,8,8,8}, {14,17,17,14,17,17,14},
        {14,17,17,15,1,1,14}
    };
    static boolean isTime(String s){
        return (s.length()==5||s.length()==8)&&s.matches("[0-5][0-9]:[0-5][0-9](:[0-5][0-9])?");
    }
    private static void rect(int[] out,int w,int x,int y,int dx,int dy){
        for(int row=y;row<y+dy;row++)Arrays.fill(out,row*w+x,row*w+x+dx,-1);
    }
    // A digit is 5 units wide, a colon 1. Spacing is part of the measured run.
    private static int runWidth(String s,int scale,int gap){
        int units=s.length()*5-(s.indexOf(':')>=0?4:0);
        return units*scale+(s.length()-1)*gap;
    }
    // Heavy, squared strokes stay distinct from the rounded default on
    // panels that cannot use the 64 x 16 anti-aliased typeface.
    private static final int[][] PIXEL={
        {14,27,27,27,27,27,14},{6,14,6,6,6,6,15},{30,3,3,14,24,24,31},
        {30,3,3,14,3,3,30},{27,27,27,31,3,3,3},{31,24,24,30,3,3,30},
        {14,24,24,30,27,27,14},{31,3,3,6,12,12,12},{14,27,27,14,27,27,14},{14,27,27,15,3,3,14}
    };
    private static final int[][] SEGMENTS={
        {31,17,17,17,17,17,31},{1,1,1,1,1,1,1},{31,1,1,31,16,16,31},
        {31,1,1,31,1,1,31},{17,17,17,31,1,1,1},{31,16,16,31,1,1,31},
        {31,16,16,31,17,17,31},{31,1,1,1,1,1,1},{31,17,17,31,17,17,31},{31,17,17,31,1,1,31}
    };
    private static void run(int[] out,int width,String s,int x,int y,int sx,int sy,int gap,int face){
        for(int i=0;i<s.length();i++){
            char ch=s.charAt(i);
            if(ch==':'){
                rect(out,width,x,y+2*sy,sx,sy);
                rect(out,width,x,y+5*sy,sx,sy);
                x+=sx+gap;
            }else{
                int[] glyph=(face==2?SEGMENTS:face==1?PIXEL:SMALL)[ch-'0'];
                for(int r=0;r<7;r++)for(int c=0;c<5;c++)
                    if((glyph[r]&(16>>c))!=0)rect(out,width,x+c*sx,y+r*sy,sx,sy);
                x+=5*sx+gap;
            }
        }
    }
    static byte[] clock(String time,int color,int speed,PanelProfile p){
        return clock(time,color,speed,p,0,false);
    }
    static byte[] clock(String time,int color,int speed,PanelProfile p,int face,boolean timer){
        int w=p.width,h=p.rows;
        boolean seconds=time.length()==8;
        if(h==16&&w<48&&seconds)
            return PixelFrame.nativeRaster(LedFont.narrowClock(w,time,face),w,color,speed,p);
        String main=time.substring(0,5),tail=seconds?time.substring(5):"";
        int[] out=new int[w*h];
        // Stack seconds below the main figures when height is cheaper than width.
        boolean stack=h==32&&seconds&&w<=64;
        // Reserve space around countdowns. The clock still uses the full height.
        int heightScale=timer?h/16:h/7;
        int size=heightScale,small,gap,used;
        do{
            small=Math.max(1,size-1);
            gap=size;
            used=runWidth(main,size,gap);
            if(seconds&&!stack)used+=2*small+runWidth(tail,small,small);
            if(used<=w-2)break;
            size--;
        }while(size>0);
        int tall=Math.min(heightScale,size+1);
        if(stack)tall=2;
        if(size==1&&h==16&&seconds)tall=1;
        int extra=Math.min(size*2,(w-used-2)/6);
        gap+=extra;
        used+=extra*4;
        int x=(w-used)/2,y=stack?3:(h-7*tall)/2;
        run(out,w,main,x,y,size,tall,gap,face);
        if(stack){
            int sw=runWidth(tail,1,2);
            run(out,w,tail,(w-sw)/2,21,1,1,2,face);
        }else if(seconds){
            int tw=runWidth(tail,small,small);
            run(out,w,tail,x+used-tw,y+7*(tall-small),small,small,small,face);
        }
        return PixelFrame.nativeRaster(out,w,color,speed,p);
    }

    private static byte[] score(String text,int color,int speed,PanelProfile p){
        String[] sides=text.split(" - ");
        int w=p.width,h=p.rows;
        int[] out=new int[w*h];
        int size=h/7;
        while(27*size>w)size--;
        int tall=Math.min(h/7,size+1);
        int y=(h-7*tall)/2;
        // Center each team's score independently so changing one never shifts the other.
        int dash=Math.max(size*3,Math.min(w/8,5*size)),half=(w-dash)/2;
        rect(out,w,half,(h-size)/2,dash,size);
        for(int side=0;side<2;side++){
            int x=(half-runWidth(sides[side],size,size))/2;
            if(side==1)x+=half+dash;
            run(out,w,sides[side],x,y,size,tall,size,0);
        }
        return PixelFrame.nativeRaster(out,w,color,speed,p);
    }

    interface Font {int[] line(String text,int minimum,int stride,int limit);}
    private static int[] line(Font font,String s,int limit){return font.line(s,1,1,limit);}
    private static void blit(int[] dest,int width,int top,int[] src,int scaledWidth,int scaledHeight){
        int sw=src.length/16,left=(width-scaledWidth)/2;
        for(int y=0;y<scaledHeight;y++)for(int x=0;x<scaledWidth;x++)
            dest[(top+y)*width+left+x]=src[(y*16/scaledHeight)*sw+x*sw/scaledWidth];
    }
    private static boolean cjk(char c){
        return (c>=0x3040&&c<=0x9fff)||(c>=0xac00&&c<=0xd7af);
    }
    // Try balanced word boundaries only when both lines could plausibly fit.
    private static int[][] wrap(String s,Font font,int width){
        int[][] best=null;
        int difference=Integer.MAX_VALUE;
        for(int i=1;i<s.length();i++){
            char a=s.charAt(i-1),b=s.charAt(i);
            if(!Character.isWhitespace(a)&&!(cjk(a)&&cjk(b)))continue;
            String left=s.substring(0,i).trim(),right=s.substring(i).trim();
            if(left.isEmpty()||right.isEmpty())continue;
            int[] first=line(font,left,2*width+32);
            if(first.length>width*16)break;
            int[] second=line(font,right,2*width+32);
            int balance=Math.abs(first.length-second.length);
            if(second.length<=width*16&&balance<difference){
                difference=balance;best=new int[][]{first,second};
            }
        }
        return best;
    }
    static byte[] message(String s,int color,int speed,PanelProfile p,Font font){
        if(s.matches("[0-9]{1,2} - [0-9]{1,2}"))return score(s,color,speed,p);
        if(p.rows==16){
            int[] data=font.line(s,p.width,p.block,p.limit);
            return PixelFrame.nativeRaster(data,data.length/16,color,speed,p);
        }
        int w=p.width,limit=p.limit*p.scale;
        int[] source=line(font,s,limit);
        int used=source.length/16;
        if(used>w&&used<=2*w+8&&s.length()<=160){
            int[][] lines=wrap(s,font,w);
            if(lines!=null){
                int[] out=new int[w*32];
                for(int i=0;i<2;i++)blit(out,w,i*16,lines[i],lines[i].length/16,16);
                return PixelFrame.nativeRaster(out,w,color,speed,p);
            }
        }
        // Prefer a complete stationary phrase. Keep multiple letters visible on narrow marquees.
        double scale=used<=w?Math.min(2.0,(double)w/used):Math.min(2.0,w/40.0);
        scale=Math.max(1.0,scale);
        int sw=(int)Math.round(used*scale);
        if(sw>limit){
            source=line(font,s,(int)(limit/scale));
            sw=(int)Math.round(source.length/16*scale);
        }
        int sh=(int)Math.round(16*scale);
        int width=Math.max(w,((sw+p.block-1)/p.block)*p.block);
        int[] out=new int[width*32];
        blit(out,width,(32-sh)/2,source,sw,sh);
        return PixelFrame.nativeRaster(out,width,color,speed,p);
    }
}
