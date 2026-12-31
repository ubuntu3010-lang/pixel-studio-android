package fr.pixelstudio.community;

import android.content.ContentResolver;
import android.graphics.*;
import android.net.Uri;
import java.io.*;
import org.json.JSONArray;

// Never expose the source URL, file name or original bytes to the WebView.
final class ImageImport {
    static final int REQUEST=524;
    static String decode(ContentResolver resolver,Uri uri,int w,int h) throws IOException {
        if(uri==null||!"content".equals(uri.getScheme()))throw new IOException();
        try(InputStream input=resolver.openInputStream(uri)){
            if(input==null)throw new IOException();
            return convert(input,w,h);
        }
    }
    @SuppressWarnings("deprecation") // Movie supports GIFs on Android 7 through 8 as well.
    static String convert(InputStream input,int w,int h) throws IOException {
        if(w<32||w>448||w%8!=0||(h!=16&&h!=32))throw new IOException();
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        byte[] chunk=new byte[16384];
        for(int n;(n=input.read(chunk))!=-1;){
            if(data.size()+n>4194304)throw new IOException();
            data.write(chunk,0,n);
        }
        byte[] raw=data.toByteArray();
        BitmapFactory.Options opts=new BitmapFactory.Options();
        opts.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(raw,0,raw.length,opts);
        int x=opts.outWidth,y=opts.outHeight;
        if(x<1||y<1||x>8192||y>8192||(long)x*y>24000000)throw new IOException();
        boolean gif="image/gif".equals(opts.outMimeType);
        if(gif&&(long)x*y>1048576)throw new IOException();
        Movie movie=gif?Movie.decodeByteArray(raw,0,raw.length):null;
        if(gif&&movie==null)throw new IOException();
        opts.inJustDecodeBounds=false;
        for(opts.inSampleSize=1;Math.max(x,y)/opts.inSampleSize>1024;opts.inSampleSize*=2){}
        Bitmap still=gif?null:BitmapFactory.decodeByteArray(raw,0,raw.length,opts);
        if(!gif&&still==null)throw new IOException();
        int duration=gif?Math.max(0,Math.min(8000,movie.duration())):0;
        int count=duration==0?1:Math.max(2,(duration+499)/500);
        Bitmap small=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        try{
            Canvas c=new Canvas(small);
            Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
            float scale=Math.min((float)w/x,(float)h/y);
            c.translate((w-x*scale)/2,(h-y*scale)/2);
            c.scale(scale,scale);
            int[] pixels=new int[w*h];
            JSONArray rows=new JSONArray();
            for(int i=0;i<count;i++){
                small.eraseColor(Color.TRANSPARENT);
                if(gif){movie.setTime((2*i+1)*duration/(2*count));movie.draw(c,0,0,paint);}
                else c.drawBitmap(still,null,new Rect(0,0,x,y),paint);
                small.getPixels(pixels,0,w,0,0,w,h);
                StringBuilder image=new StringBuilder(w*h);
                for(int p:pixels){
                    int lum=(54*Color.red(p)+183*Color.green(p)+19*Color.blue(p))>>8;
                    image.append(Color.alpha(p)<80?'_':"0123456789abcdef".charAt(lum>>4));
                }
                rows.put(image.toString());
            }
            return rows.toString();
        }finally{
            small.recycle();
            if(still!=null)still.recycle();
        }
    }
}
