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
            int[] mask=PanelLayout.SMALL[time.charAt(6+i)-'0'];
            for(int y=0;y<7;y++)for(int x=0;x<5;x++)
                if((mask[y]&(16>>x))!=0)canvas.drawRect(51+i*6+x,5+y,52+i*6+x,6+y,dots);
        }
    }
    // Use Android's fallback fonts for CJK, Cyrillic and mixed scripts.
    private static int[] raster(String text,int minimum,int stride,int limit){
        if(text.matches("[\\x00-\\xFF•–—’…]*"))return LedFont.raster(text,minimum,stride,limit);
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
        String line=android.text.TextUtils.ellipsize(text,paint,limit-4,android.text.TextUtils.TruncateAt.END).toString();
        int used=(int)Math.ceil(paint.measureText(line))+4;
        int width=Math.min(limit,Math.max(minimum,(used+stride-1)/stride*stride));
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
        return message(text,color,speed,profile,0,false);
    }
    byte[] message(String text,int color,int speed,PanelProfile profile,int face,boolean timer){
        text=text.replace("\n","  •  ").trim();
        if(!PanelLayout.isTime(text))
            return PanelLayout.message(text,color,speed,profile,PanelText::raster);
        // Keep the original Lato clock on the tested 64-column controller.
        if(profile.width!=64||profile.rows!=16||face!=0)
            return PanelLayout.clock(text,color,speed,profile,face,timer);
        int width=profile.width;
        Bitmap bitmap=Bitmap.createBitmap(width,16,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bitmap);
        clock(canvas,text);
        int[] pixels=new int[width*16];
        bitmap.getPixels(pixels,0,width,0,0,width,16);
        bitmap.recycle();
        // Use the same centered digits throughout a countdown, including zero.
        return PixelFrame.text(pixels,width,color,speed,profile);
    }
}
