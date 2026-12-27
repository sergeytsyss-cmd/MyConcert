package ru.myconcert.stage;
import java.util.*;
public final class StagePagePlanTest {
    static int n;
    static void ok(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
    static StagePageKey key(String text,boolean auto,int h,float manual,float spacing,boolean bold){
        return new StagePageKey("song",text,"roboto",auto,bold,false,800,h,12,60,manual,spacing,1.5f,0xffeeeeee,3,3);
    }
    public static void main(String[] args){
        ok(Arrays.equals(StageGapPlan.interiorBlankStarts("A\n\nB"),new int[]{2}));
        ok(Arrays.equals(StageGapPlan.interiorBlankStarts("\nA\n \n\t\nB\n\n"),new int[]{3,5}));
        ok(StageGapPlan.interiorBlankStarts("A\nB").length==0);
        ok(StageGapPlan.interiorBlankStarts("\n\n").length==0);
        ok(StageGapPlan.interiorBlankStarts("A\n\nB\nC\n\nD").length==2);
        ok(Arrays.equals(StageGapPlan.distribute(31,3),new int[]{10,10,11}));
        ok(Arrays.equals(StageGapPlan.distribute(2,4),new int[]{0,1,0,1}));
        ok(StageGapPlan.distribute(100,0).length==0);
        ok(Arrays.stream(StageGapPlan.distribute(451,7)).sum()==451);
        StagePageKey original=key("A",true,600,26,1.2f,false);
        ok(original.equals(key("A",true,600,26,1.2f,false)));
        ok(original.hashCode()==key("A",true,600,26,1.2f,false).hashCode());
        ok(!original.equals(key("B",true,600,26,1.2f,false)));
        ok(!original.equals(key("A",false,600,26,1.2f,false)));
        ok(!original.equals(key("A",true,601,26,1.2f,false)));
        ok(!original.equals(key("A",true,600,26,1.2f,true)));
        StagePageKey manual=key("A",false,600,26,1.2f,false);
        ok(!manual.equals(key("A",false,600,27,1.2f,false)));
        ok(!manual.equals(key("A",false,600,26,1.3f,false)));
        List<String> ids=new ArrayList<>();for(int i=1;i<=47;i++)ids.add("song"+i);
        int selected=RepertoireNavigation.index(ids,"song13");ok(selected==12);
        ok(ids.get(RepertoireNavigation.step(ids.size(),selected,1)).equals("song14"));
        ok(ids.get(RepertoireNavigation.step(ids.size(),selected,-1)).equals("song12"));
        ok(RepertoireNavigation.step(47,0,-1)==0&&RepertoireNavigation.step(47,46,1)==46);
        ok(RepertoireNavigation.step(1,0,-1)==0&&RepertoireNavigation.step(1,0,1)==0);
        ok(RepertoireNavigation.step(0,0,1)==-1);
        List<String> filtered=Arrays.asList("song31","song7","song22");
        ok(RepertoireNavigation.step(filtered.size(),RepertoireNavigation.index(filtered,"song7"),1)==2);
        System.out.println("StagePagePlanTest: "+n+" checks passed");
    }
}
