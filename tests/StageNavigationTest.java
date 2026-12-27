package ru.myconcert.stage;
import java.util.*;
public final class StageNavigationTest {
    private static int n;
    private static void ok(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
    public static void main(String[] args){
        ConcertParts p=ConcertParts.fromFlat(Arrays.asList("a","b","a","c","d","e"),Arrays.asList(2,2,2));
        int all=StageNavigation.ALL_SECTIONS;
        // Enter from the second song in the first part, walk to third and back.
        int at=p.flatIndex(0,1);
        for(int i=at;i<p.total();i++){
            ok(StageNavigation.clamp(p,all,i)==i);
            ok(StageNavigation.step(p,all,i,1)==Math.min(i+1,p.total()-1));
        }
        for(int i=p.total()-1;i>=0;i--)ok(StageNavigation.step(p,all,i,-1)==Math.max(0,i-1));
        ok(p.positionLabel(StageNavigation.step(p,all,1,1)).equals("2 отд / 1"));
        ok(p.positionLabel(StageNavigation.step(p,all,3,1)).equals("3 отд / 1"));
        ok(p.positionLabel(StageNavigation.step(p,all,2,-1)).equals("1 отд / 2"));
        // Enter through start button: both directions stop at the current part.
        for(int section=0;section<p.count();section++){
            int first=p.firstIn(section),last=first+p.part(section).size()-1;
            ok(StageNavigation.step(p,section,first,-1)==first);
            ok(StageNavigation.step(p,section,last,1)==last);
            ok(StageNavigation.step(p,section,first,1)==first+1);
            ok(StageNavigation.step(p,section,last,-1)==last-1);
        }
        // A whole-concert cursor skips empty parts; section-only stays locked.
        ConcertParts gap=ConcertParts.fromFlat(Arrays.asList("x","y"),Arrays.asList(1,0,1,0,0));
        ok(StageNavigation.step(gap,all,0,1)==1&&gap.positionLabel(1).equals("3 отд / 1"));
        ok(StageNavigation.step(gap,all,1,-1)==0);
        ok(StageNavigation.step(gap,0,0,1)==0&&StageNavigation.step(gap,2,1,-1)==1);
        ok(StageNavigation.restoredScope(gap,1,1)==2);
        ok(StageNavigation.clamp(p,1,99)==3&&StageNavigation.clamp(p,1,-1)==2);
        ok(StageNavigation.restoredScope(p,all,4)==all);
        ok(RepertoireNavigation.step(47,12,1)==13&&RepertoireNavigation.step(47,12,-1)==11);
        ConcertParts one=ConcertParts.fromFlat(Arrays.asList("a"),null);
        ok(StageNavigation.step(one,0,0,-1)==0&&StageNavigation.step(one,0,0,1)==0);
        ConcertParts remove=ConcertParts.fromFlat(Arrays.asList("a","b","a","c"),Arrays.asList(2,2));
        remove.part(0).remove(0);
        ok(StageNavigation.afterRemoval(remove,all,0)==0&&remove.songAt(0).equals("b")&&remove.songAt(1).equals("a"));
        remove.part(0).remove(0);
        ok(StageNavigation.afterRemoval(remove,0,0)==-1&&StageNavigation.afterRemoval(remove,all,0)==0);
        remove.part(1).remove(1);
        ok(StageNavigation.afterRemoval(remove,1,1)==0);
        remove.part(1).remove(0);
        ok(StageNavigation.afterRemoval(remove,all,0)==-1);
        System.out.println("StageNavigationTest: "+n+" checks passed");
    }
}
