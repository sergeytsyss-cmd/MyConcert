package ru.myconcert.stage;
import java.io.File;
public class StageFontPlanTest{
    static int n;
    static void ok(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
    public static void main(String[] args){
        ok(StageFontPlan.DEFAULT.equals(StageFontPlan.normalize(null)));
        ok(StageFontPlan.DEFAULT.equals(StageFontPlan.normalize("unknown")));
        ok(StageFontPlan.index("unknown")==0);
        ok(StageFontPlan.isDefault("roboto",false,false));
        ok(!StageFontPlan.isDefault("roboto",true,false));
        ok(!StageFontPlan.isDefault("roboto",false,true));
        ok(!StageFontPlan.isDefault("liberation-serif",false,false));
        ok(StageFontPlan.asset("roboto",true,true)==null);
        ok(java.util.Arrays.equals(StageFontPlan.LABELS,new String[]{"Roboto","Arial","Times New Roman","Courier New"}));
        for(int i=1;i<StageFontPlan.IDS.length;i++){
            ok(StageFontPlan.index(StageFontPlan.IDS[i])==i);
            java.util.Set<String> paths=new java.util.HashSet<>();
            for(boolean b:new boolean[]{false,true})for(boolean it:new boolean[]{false,true}){
                String path=StageFontPlan.asset(StageFontPlan.IDS[i],b,it);ok(paths.add(path));ok(new File("app/src/main/assets",path).isFile());
            }
        }
        System.out.println("StageFontPlanTest: "+n+" checks passed");
    }
}
