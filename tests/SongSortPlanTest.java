package ru.myconcert.stage;
import java.util.*;
import java.text.Collator;
public final class SongSortPlanTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        List<String> songs=Arrays.asList("Яблоня","Ангел","Бокорезы");
        Comparator<String> cmp=Collator.getInstance(new Locale("ru"))::compare;
        check(SongSortPlan.ordered(songs,0,cmp).equals(Arrays.asList("Ангел","Бокорезы","Яблоня")));
        check(SongSortPlan.ordered(songs,1,cmp).equals(Arrays.asList("Бокорезы","Ангел","Яблоня")));
        check(SongSortPlan.ordered(songs,2,cmp).equals(Arrays.asList("Ангел","Бокорезы","Яблоня")));
        check(songs.equals(Arrays.asList("Яблоня","Ангел","Бокорезы")));
        check(SongSortPlan.normalize(99)==0);
        System.out.println("SongSortPlanTest OK");
    }
}
