package fr.pixelstudio.community;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Use a fixed Monday as the reference for week B.
// Count civil weeks from that Monday, including holidays and ISO week 53.
final class SchoolWeek {
    private static final long WEEK=7L*86400000;
    private static final long BASE=midnight(2000,1,3);
    private static long midnight(int year,int month,int day){
        Calendar c=new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        c.clear();
        c.set(year,month-1,day);
        return c.getTimeInMillis();
    }
    static String at(int year,int month,int day){
        long delta=midnight(year,month,day)-BASE;
        return Math.floorMod(delta,2*WEEK)<WEEK?"B":"A";
    }
    static String at(Calendar date){
        return at(date.get(Calendar.YEAR),date.get(Calendar.MONTH)+1,date.get(Calendar.DAY_OF_MONTH));
    }
    private static final String TIME="\\d{1,2}\\s*(?:[hH]\\s*(?:\\d{2})?|:\\s*\\d{2})";
    private static final Pattern START=Pattern.compile("^\\s*"+TIME+"(?:\\s*[-–—à]\\s*"+TIME+")?\\s*[-–—:·]?\\s*");
    private static final Pattern END=Pattern.compile("(?i)^fin\\s*:?\\s*"+TIME+"\\s*$");
    private static final Pattern TAG=Pattern.compile("(?i)\\(\\s*(?:semaine\\s+)?([AB])\\s*\\)");
    private static final Pattern NOTE=Pattern.compile("\\s*\\([^()]*\\)");
    private static final Pattern SPLIT=Pattern.compile("\\s*/\\s*");
    static List<String> select(Iterable<String> rows,String week){
        List<String> names=new ArrayList<>();
        for(String row:rows){
            String line=row.replace('\u00a0',' ').replace('\u202f',' ').trim();
            if(END.matcher(line).matches())continue;
            String[] options=TAG.matcher(line).find()?SPLIT.split(line):new String[]{line};
            for(String option:options){
                Matcher tag=TAG.matcher(option);
                if(tag.find()&&!tag.group(1).equalsIgnoreCase(week))continue;
                String name=START.matcher(NOTE.matcher(option).replaceAll("").trim()).replaceFirst("").trim();
                if(!name.isEmpty())names.add(name);
            }
        }
        return names;
    }
}
