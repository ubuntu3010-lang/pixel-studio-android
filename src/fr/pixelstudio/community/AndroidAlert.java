package fr.pixelstudio.community;

import java.util.Locale;

// Pure display policy. Only the title of a reminder is used, never its body.
final class AndroidAlert {
    static final int NOTIFICATIONS=1, REMINDERS=2;
    static boolean reminder(String pkg,String category){
        if("reminder".equals(category)||"event".equals(category))return true;
        switch(pkg.toLowerCase(Locale.ROOT)){
            case "com.android.calendar":
            case "com.google.android.calendar":
            case "com.samsung.android.calendar":
            case "com.samsung.android.app.reminder":
            case "com.google.android.apps.tasks":
            case "com.microsoft.todos":
            case "com.todoist":
            case "com.ticktick.task":
                return category==null||"status".equals(category);
            default:return false;
        }
    }
    static String clean(CharSequence input){
        if(input==null)return "";
        String s=input.subSequence(0,Math.min(input.length(),300)).toString()
            .replaceAll("[\\p{Cntrl}\\u202A-\\u202E\\u2066-\\u2069]"," ").trim();
        return s.substring(0,s.offsetByCodePoints(0,Math.min(140,s.codePointCount(0,s.length()))));
    }
    static String compose(int fields,boolean reminder,String app,CharSequence title,CharSequence body,String prefix){
        String name=clean(app);
        if(reminder){
            String topic=clean(title);
            return topic.isEmpty()?prefix:prefix+" · "+topic;
        }
        String text=(fields&Ancs.APP)!=0?name:"";
        if((fields&Ancs.TITLE)!=0)text=append(text,clean(title));
        if((fields&Ancs.MESSAGE)!=0)text=append(text,clean(body));
        return text;
    }
    private static String append(String text,String part){
        if(part.isEmpty()||text.equals(part))return text;
        return text.isEmpty()?part:text+" · "+part;
    }
}
