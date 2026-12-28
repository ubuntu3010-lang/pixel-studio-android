package fr.pixelstudio.community;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

// Only the document chosen in Android's picker is read or written.
final class BackupFiles {
    static final int EXPORT=501, IMPORT=502;
    static final int LIMIT=512*1024;
    private final Main host;
    private final PanelScope scope;
    private final WebView view;
    private byte[] outgoing;
    private volatile String incoming;
    private boolean busy;
    BackupFiles(Main host,WebView view){this.host=host;scope=PanelScope.of(host);this.view=view;}

    @JavascriptInterface public void exportFile(String data){
        host.runOnUiThread(()->pick(EXPORT,data));
    }
    @JavascriptInterface public void importFile(){
        host.runOnUiThread(()->pick(IMPORT,null));
    }
    @JavascriptInterface public String take(){
        String value=incoming;
        incoming=null;
        return value;
    }
    @JavascriptInterface public boolean restore(String settings,String events,String subjects){
        return BackupStore.restore(scope,settings,events,subjects);
    }
    @JavascriptInterface public void reload(){
        host.runOnUiThread(host::recreate);
    }
    private void pick(int request,String data){
        if(busy||host.isDestroyed())return;
        busy=true;
        boolean write=request==EXPORT;
        Intent picker=new Intent(write?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT);
        picker.addCategory(Intent.CATEGORY_OPENABLE);
        if(write){
            outgoing=data.getBytes(StandardCharsets.UTF_8);
            if(outgoing.length>LIMIT){finish("error",null);return;}
            picker.setType("application/json");
            picker.putExtra(Intent.EXTRA_TITLE,"Pixel-Studio-"+Iphone.today()+".json");
        }else picker.setType("*/*");
        try{host.startActivityForResult(picker,request);}
        catch(RuntimeException e){finish("error",null);}
    }
    private void finish(String state,String data){
        busy=false;
        outgoing=null;
        incoming=data;
        if(!host.isDestroyed())view.evaluateJavascript("window.backupResult && backupResult('"+state+"')",null);
    }
    static byte[] read(InputStream input)throws IOException{
        if(input==null)throw new IOException();
        try(InputStream stream=input; ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
            byte[] buf=new byte[8192];
            int n;
            while((n=stream.read(buf))!=-1){
                if(n==0||bytes.size()+n>LIMIT)throw new IOException();
                bytes.write(buf,0,n);
            }
            return bytes.toByteArray();
        }
    }
    void result(int request,int result,Intent intent){
        if(result!=Activity.RESULT_OK){finish("cancel",null);return;}
        Uri uri=intent==null?null:intent.getData();
        if(uri==null||!"content".equals(uri.getScheme())){finish("error",null);return;}
        byte[] bytes=outgoing;
        new Thread(()->{
            try{
                if(request==EXPORT){
                    if(bytes==null)throw new IOException();
                    try(OutputStream stream=host.getContentResolver().openOutputStream(uri,"wt")){
                        if(stream==null)throw new IOException();
                        stream.write(bytes);
                    }
                    if(!Arrays.equals(bytes,read(host.getContentResolver().openInputStream(uri))))throw new IOException();
                    host.runOnUiThread(()->finish("saved",null));
                }else{
                    byte[] raw=read(host.getContentResolver().openInputStream(uri));
                    String text=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(raw)).toString();
                    host.runOnUiThread(()->finish("loaded",text));
                }
            }catch(IOException|RuntimeException e){host.runOnUiThread(()->finish("error",null));}
        },"PixelBackup").start();
    }
}
