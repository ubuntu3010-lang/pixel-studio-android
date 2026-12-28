package fr.pixelstudio.community;

import android.content.Context;
import java.io.*;
import java.util.*;
import org.json.JSONObject;

// French keys are presentation strings only. Alarm and BLE identifiers stay stable.
final class Strings {
    private static volatile JSONObject values=new JSONObject();
    private static String choice="",tag="";
    private static final String[] languages="fr en zh ja ko es de it pt ru".split(" ");
    private static boolean supported(String code){return Arrays.asList(languages).contains(code);}
    static synchronized void init(Context c){
        choice=c.getApplicationContext().getSharedPreferences("region",0).getString("language","auto");
        String next=supported(choice)?choice:Locale.getDefault().getLanguage();
        if(!supported(next))next="en";
        if(next.equals(tag))return;
        int column=Arrays.asList(languages).indexOf(next);
        Map<String,String> words=new HashMap<>();
        try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getAssets().open("languages.txt"),"UTF-8"))){
            String line;
            while((line=r.readLine())!=null){
                String[] row=line.split("[|]",-1);
                if(row.length==languages.length)words.put(row[0],row[column]);
            }
        } catch(IOException e){throw new IllegalStateException(e);}
        values=new JSONObject(words);
        tag=next;
    }
    static synchronized boolean set(Context c,String code){
        if(!supported(code)&&!"auto".equals(code))return false;
        c.getApplicationContext().getSharedPreferences("region",0).edit().putString("language",code).apply();
        init(c);
        return true;
    }
    static synchronized String config(){
        return new org.json.JSONArray().put(tag).put(choice).put(values).toString();
    }
    static synchronized Locale locale(){return Locale.forLanguageTag(tag);}
    static String tr(String key){return values.optString(key,key);}
    static String example(String line){
        for(String word:new String[]{"Atelier","Projet","Design","Langues","Sciences","Dessin","Musique"})
            line=line.replace(word,tr(word));
        return line.replace("9h00","09:00").replace("13h00","13:00");
    }
}
