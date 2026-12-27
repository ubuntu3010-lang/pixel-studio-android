package fr.pixelstudio.community;
import java.util.*;

public final class SchoolWeekTest {
    public static void main(String[] args) {
        List<String> rows=Arrays.asList("9h00 Dessin (A) / Musique (B)", "13h00 Atelier", "Fin 16:00");
        assert SchoolWeek.select(rows,SchoolWeek.at(2000,1,3)).equals(Arrays.asList("Musique","Atelier"));
        assert SchoolWeek.select(rows,SchoolWeek.at(2000,1,10)).equals(Arrays.asList("Dessin","Atelier"));
        assert SchoolWeek.at(2027,1,3).equals(SchoolWeek.at(2026,12,28));
        assert !SchoolWeek.at(2027,1,4).equals(SchoolWeek.at(2027,1,3));
        assert SchoolWeek.at(2027,3,28).equals(SchoolWeek.at(2027,3,22));
        assert !SchoolWeek.at(2027,3,28).equals(SchoolWeek.at(2027,3,29));
        List<String> custom=Arrays.asList("08:00 – 09:00 Anglais (B) / Maths (A)","11h50 SVT (B)","Histoire-géo","Sciences (salle 1)","9 h 30 TP");
        assert SchoolWeek.select(custom,"A").equals(Arrays.asList("Maths","Histoire-géo","Sciences","TP"));
        assert SchoolWeek.select(custom,"B").equals(Arrays.asList("Anglais","SVT","Histoire-géo","Sciences","TP"));
        System.out.println("OK: subjects only, Friday A/B, holidays, week 53, DST and custom lessons");
    }
}
