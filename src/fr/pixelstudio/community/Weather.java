package fr.pixelstudio.community;

import org.json.JSONObject;
import android.content.Context;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URL;
import java.text.NumberFormat;
import java.util.Locale;
import javax.net.ssl.HttpsURLConnection;

final class Weather {
    // Example location. Only city-level coordinates are needed.
    static final String CITY="Paris";
    static final double LATITUDE=48.8566, LONGITUDE=2.3522;
    static String location(Context c){
        return c.getSharedPreferences("region",0).getString("weather",new org.json.JSONArray().put(CITY).put(String.valueOf(LATITUDE)).put(String.valueOf(LONGITUDE)).toString());
    }
    static boolean save(Context c,String city,double lat,double lon){
        if(city.trim().isEmpty()||city.length()>40||!(Math.abs(lat)<=90&&Math.abs(lon)<=180))return false;
        String data=new org.json.JSONArray().put(city.trim()).put(String.valueOf(lat)).put(String.valueOf(lon)).toString();
        c.getSharedPreferences("region",0).edit().putString("weather",data).apply();
        return true;
    }
    static String bulletin(Context context) throws Exception {
        org.json.JSONArray place=new org.json.JSONArray(location(context));
        URL url = new URL("https://api.open-meteo.com/v1/forecast?latitude="+place.getDouble(1)+"&longitude="+place.getDouble(2)
                + "&current=temperature_2m,weather_code&daily=temperature_2m_min,temperature_2m_max"
                + "&timezone=auto&forecast_days=1");
        HttpsURLConnection http = (HttpsURLConnection) url.openConnection();
        http.setConnectTimeout(8000);
        http.setReadTimeout(8000);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(http.getInputStream(), "UTF-8"))) {
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) body.append(line);
            JSONObject json = new JSONObject(body.toString());
            JSONObject current = json.getJSONObject("current");
            JSONObject daily = json.getJSONObject("daily");
            NumberFormat number = NumberFormat.getNumberInstance(Strings.locale());
            String time = current.getString("time");
            return place.getString(0)+" · " + number.format(current.getDouble("temperature_2m")) + " °C · "
                    + Strings.tr(condition(current.getInt("weather_code")))
                    + " · Min " + number.format(daily.getJSONArray("temperature_2m_min").getDouble(0))
                    + " °C · Max " + number.format(daily.getJSONArray("temperature_2m_max").getDouble(0))
                    + " °C · " + time.substring(0,10) + " " + time.substring(11,16);
        } finally { http.disconnect(); }
    }

    private static String condition(int code) {
        switch (code) {
            case 0: return "Ciel dégagé";
            case 1: return "Plutôt dégagé";
            case 2: return "Partiellement nuageux";
            case 3: return "Ciel couvert";
            case 45: case 48: return "Brouillard";
            case 51: case 53: case 55: return "Bruine";
            case 56: case 57: return "Bruine verglaçante";
            case 61: case 63: case 65: return "Pluie";
            case 66: case 67: return "Pluie verglaçante";
            case 71: case 73: case 75: case 77: return "Neige";
            case 80: case 81: case 82: return "Averses";
            case 85: case 86: return "Averses de neige";
            case 95: case 97: return "Orage";
            case 96: case 99: return "Orage avec grêle";
            default: return "Conditions non précisées";
        }
    }
}
