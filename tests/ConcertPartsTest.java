package ru.myconcert.stage;
import java.util.*;
public class ConcertPartsTest {
    static int n;
    static void ok(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
    static void reject(Runnable r){try{r.run();throw new AssertionError("accepted invalid concert");}catch(IllegalArgumentException ex){n++;}}
    public static void main(String[] args){
        ConcertParts p=ConcertParts.fromFlat(Arrays.asList("a","b","c"),null);
        ok(p.count()==1&&p.total()==3&&p.partAt(2)==0);
        p.resize(3);p.part(1).add("d");p.part(2).add("e");p.part(2).add("a");
        ok(p.sizes().equals(Arrays.asList(3,1,2)));ok(p.flat().equals(Arrays.asList("a","b","c","d","e","a")));
        ok(p.partAt(2)==0&&p.partAt(3)==1&&p.partAt(4)==2&&p.partAt(5)==2);
        ok(p.numberInPart(0)==1&&p.numberInPart(2)==3);
        ok(p.numberInPart(3)==1&&p.numberInPart(4)==1&&p.numberInPart(5)==2);
        ok(p.positionLabel(2).equals("1 отд / 3")&&p.positionLabel(3).equals("2 отд / 1")&&p.positionLabel(4).equals("3 отд / 1"));
        ok(p.offset(2)==4&&p.songAt(3).equals("d")&&p.firstAtOrAfter(2)==4);
        ok(p.flatIndex(0,2)==2&&p.flatIndex(1,0)==3&&p.flatIndex(2,1)==5);
        ok(p.songAt(p.flatIndex(2,1)).equals("a")&&p.positionLabel(p.flatIndex(2,1)).equals("3 отд / 2"));
        for(int i=0;i<p.total();i++)ok(p.flatIndex(p.partAt(i),p.numberInPart(i)-1)==i);
        ok(p.positionLabel(p.flatIndex(1,0)-1).equals("1 отд / 3"));
        ok(p.positionLabel(p.flatIndex(0,2)+1).equals("2 отд / 1"));
        ConcertParts round=ConcertParts.fromFlat(p.flat(),p.sizes());ok(round.sizes().equals(p.sizes())&&round.flat().equals(p.flat()));
        p.move(0,1,2);ok(p.sizes().equals(Arrays.asList(2,1,3))&&p.songAt(5).equals("b"));
        ok(p.numberInPart(2)==1&&p.numberInPart(3)==1&&p.numberInPart(5)==3);
        p.removeEvery("a");ok(p.sizes().equals(Arrays.asList(1,1,2))&&!p.flat().contains("a"));
        ok(p.numberInPart(2)==1&&p.numberInPart(3)==2);
        p.resize(1);ok(p.count()==1&&p.flat().equals(Arrays.asList("c","d","e","b")));
        p.resize(5);ok(p.count()==5&&p.total()==4&&p.firstAtOrAfter(1)==-1);
        p.part(4).add("f");ok(p.firstAtOrAfter(1)==4&&p.partAt(4)==4&&p.songAt(4).equals("f"));
        ConcertParts empty=ConcertParts.fromFlat(Arrays.asList("a","b"),Arrays.asList(0,1,0,1,0));
        ok(empty.firstAtOrAfter(0)==0&&empty.partAt(0)==1&&empty.partAt(1)==3&&empty.firstAtOrAfter(4)==-1);
        ok(empty.numberInPart(0)==1&&empty.numberInPart(1)==1&&empty.positionLabel(1).equals("4 отд / 1"));
        ok(empty.firstIn(0)==-1&&empty.firstIn(1)==0&&empty.firstIn(2)==-1&&empty.firstIn(3)==1&&empty.firstIn(4)==-1);
        ok(NavigationPlan.sectionLabel(0,8).equals("Первое отделение (8 песен)"));
        ok(NavigationPlan.sectionLabel(1,4).equals("Второе отделение (4 песни)"));
        ok(NavigationPlan.sectionLabel(2,1).equals("Третье отделение (1 песня)"));
        ok(NavigationPlan.sectionLabel(3,0).equals("Четвёртое отделение (0 песен)"));
        ok(NavigationPlan.sectionLabel(4,21).equals("Пятое отделение (21 песня)"));
        int[] counts={0,1,2,3,4,5,8,11,12,13,14,20,21,22,25,101,111,114,124};
        String[] words={"песен","песня","песни","песни","песни","песен","песен","песен","песен","песен","песен","песен","песня","песни","песен","песня","песен","песен","песни"};
        for(int i=0;i<counts.length;i++)ok(NavigationPlan.songCount(counts[i]).equals(counts[i]+" "+words[i]));
        ok(NavigationPlan.startLabel(1,0).equals("Начать концерт"));
        String[] ordinal={"первого","второго","третьего","четвёртого","пятого"};
        for(int i=0;i<5;i++)ok(NavigationPlan.startLabel(5,i).equals("Начать "+(i==1?"со ":"с ")+ordinal[i]+" отделения"));
        ok(NavigationPlan.startLabel(2,0).equals("Начать с первого отделения"));
        ok(NavigationPlan.startLabel(2,1).equals("Начать со второго отделения"));
        reject(()->p.resize(0));reject(()->p.resize(6));
        reject(()->ConcertParts.fromFlat(Arrays.asList("a"),Arrays.asList(0)));
        reject(()->ConcertParts.fromFlat(Arrays.asList("a"),Arrays.asList(-1,2)));
        reject(()->ConcertParts.fromFlat(Arrays.asList("a"),Arrays.asList(2)));
        reject(()->ConcertParts.fromFlat(Arrays.asList("a"),Arrays.asList(1,0,0,0,0,0)));
        ok(StageEditPlan.decide("a","b","a","old","new")==StageEditPlan.Action.WRITE);
        ok(StageEditPlan.decide("a","a","a","old","old")==StageEditPlan.Action.ACK);
        ok(StageEditPlan.decide("a","a","a","old","old ")==StageEditPlan.Action.WRITE);
        ok(StageEditPlan.decide("a","b","c","old","new")==StageEditPlan.Action.DEFER);
        ok(StageEditPlan.decide("a","b","b","old","new")==StageEditPlan.Action.ACK);
        ok(Arrays.equals(ConcertSongAction.forSections(1),new ConcertSongAction[]{ConcertSongAction.EDIT,ConcertSongAction.SYNC,ConcertSongAction.REMOVE}));
        for(int sections=2;sections<=5;sections++)ok(Arrays.equals(ConcertSongAction.forSections(sections),new ConcertSongAction[]{ConcertSongAction.EDIT,ConcertSongAction.SYNC,ConcertSongAction.REMOVE,ConcertSongAction.MOVE}));
        ok(ConcertSongAction.EDIT.label.equals("Редактировать текст"));
        System.out.println("ConcertPartsTest: "+n+" checks passed");
    }
}
