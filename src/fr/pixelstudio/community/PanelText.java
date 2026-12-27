package fr.pixelstudio.community;

import android.content.Context;
import android.graphics.*;

public final class PanelText {

    public PanelText(Context context){
        digit.setAntiAlias(true);
        digit.setColor(Color.WHITE);
        digit.setTypeface(Typeface.createFromAsset(context.getAssets(),"Lato-Bold.ttf"));
        digit.setTextSize(13);
        digit.setTextAlign(Paint.Align.CENTER);
        dots.setColor(Color.WHITE);
    }
    private final Paint digit=new Paint();
    private final Paint dots=new Paint();
    private static final int[] CENTERS={14,24,40,50}, WITH_SECONDS={5,14,30,39};
    // Five by seven numerals, baseline aligned with the larger HH:mm figures.
    private static final int[][] SMALL={
        {14,17,17,17,17,17,14}, {4,12,4,4,4,4,14}, {14,17,1,2,4,8,31},
        {30,1,1,14,1,1,30}, {2,6,10,18,31,2,2}, {31,16,16,30,1,1,30},
        {14,16,16,30,17,17,14}, {31,1,2,4,8,8,8}, {14,17,17,14,17,17,14},
        {14,17,17,15,1,1,14}
    };
    private void colon(Canvas canvas,int x){
        canvas.drawRect(x,5,x+2,7,dots);
        canvas.drawRect(x,9,x+2,11,dots);
    }
    private void clock(Canvas canvas,String time){
        int[] centers=time.length()==8?WITH_SECONDS:CENTERS;
        for(int i=0;i<4;i++){
            int k=i<2?i:i+1,x=centers[i];
            canvas.save();
            canvas.clipRect(x-4,0,x+4,16);
            canvas.drawText(time,k,k+1,x,12,digit);
            canvas.restore();
        }
        if(time.length()==5){colon(canvas,31);return;}
        colon(canvas,21);
        // The small separator shares the seven-row seconds grid, with a lower centre.
        canvas.drawRect(47,7,48,8,dots);
        canvas.drawRect(47,10,48,11,dots);
        for(int i=0;i<2;i++){
            int[] mask=SMALL[time.charAt(6+i)-'0'];
            for(int y=0;y<7;y++)for(int x=0;x<5;x++)
                if((mask[y]&(16>>x))!=0)canvas.drawRect(51+i*6+x,5+y,52+i*6+x,6+y,dots);
        }
    }
    private static final int[][] TINY={
        {7,5,5,5,7},{2,6,2,2,7},{7,1,7,4,7},{7,1,7,1,7},{5,5,7,1,1},
        {7,4,7,1,7},{7,4,7,5,7},{7,1,2,2,2},{7,5,7,5,7},{7,5,7,1,7}
    };
    // 32 columns cannot fit the full-size clock. Keep all six digits stationary.
    private void narrow(Canvas canvas,String time){
        int left=time.length()==8?2:7;
        for(int i=0;i<time.length();i++){
            int x=left+4*i;
            if(time.charAt(i)==':'){
                canvas.drawRect(x+1,i==2?6:8,x+2,i==2?7:9,dots);
                canvas.drawRect(x+1,10,x+2,11,dots);
                continue;
            }
            int[] mask=TINY[time.charAt(i)-'0'];
            int h=i<5?7:5;
            for(int y=0;y<h;y++)for(int k=0;k<3;k++){
                if((mask[(y*4+(h-1)/2)/(h-1)]&(4>>k))!=0)
                    canvas.drawRect(x+k,12-h+y,x+k+1,13-h+y,dots);
            }
        }
    }
    // Use Android's fallback fonts for CJK, Cyrillic and mixed scripts.
    private static int[] raster(String text,PanelProfile profile){
        if(text.matches("[\\x00-\\xFF•–—’…]*"))return LedFont.raster(text,profile);
        android.text.TextPaint paint=new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextLocale(Strings.locale());
        paint.setColor(Color.WHITE);
        paint.setTextSize(14);
        Rect bounds=new Rect();
        paint.getTextBounds(text,0,text.length(),bounds);
        if(bounds.height()>16){
            paint.setTextSize(14f*16/bounds.height());
            paint.getTextBounds(text,0,text.length(),bounds);
        }
        String line=android.text.TextUtils.ellipsize(text,paint,profile.limit-4,android.text.TextUtils.TruncateAt.END).toString();
        int stride=profile.block/profile.scale;
        int used=(int)Math.ceil(paint.measureText(line))+4;
        int width=Math.min(profile.limit,Math.max(profile.logicalWidth,(used+stride-1)/stride*stride));
        Bitmap bitmap=Bitmap.createBitmap(width,16,Bitmap.Config.ARGB_8888);
        new Canvas(bitmap).drawText(line,2+Math.max(0,(width-used)/2),8-bounds.centerY(),paint);
        int[] pixels=new int[width*16];
        bitmap.getPixels(pixels,0,width,0,0,width,16);
        bitmap.recycle();
        return pixels;
    }
    public byte[] message(String text,int color,int speed){
        return message(text,color,speed,PanelProfile.DEFAULT);
    }
    byte[] message(String text,int color,int speed,PanelProfile profile){
        text=text.replace("\n","  •  ").trim();
        if((text.length()!=5 && text.length()!=8) || !text.matches("[0-2][0-9]:[0-5][0-9](:[0-5][0-9])?")){
            int[] mask=raster(text,profile);
            return PixelFrame.text(mask,mask.length/16,color,speed,profile);
        }
        int width=profile.logicalWidth;
        Bitmap bitmap=Bitmap.createBitmap(width,16,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bitmap);
        if(width==32)narrow(canvas,text);
        else {
            canvas.translate((width-64)/2,0);
            clock(canvas,text);
        }
        int[] pixels=new int[width*16];
        bitmap.getPixels(pixels,0,width,0,0,width,16);
        bitmap.recycle();
        return PixelFrame.text(pixels,width,color,speed,profile);
    }
}
