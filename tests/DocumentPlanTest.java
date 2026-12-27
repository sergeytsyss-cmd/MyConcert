package ru.myconcert.stage;
public class DocumentPlanTest {
    static int n;
    static void t(String b,String l,String r,DocumentPlan.Action e){
        if(DocumentPlan.decide(b,l,r)!=e)throw new AssertionError(b+"/"+l+"/"+r+" expected "+e);n++;
    }
    public static void main(String[] args)throws Exception{
        t("a","a","a",DocumentPlan.Action.SAME);
        t("a","b","b",DocumentPlan.Action.SAME);
        t("a","b","a",DocumentPlan.Action.LOCAL_EDIT);
        t("a","a","b",DocumentPlan.Action.REMOTE_EDIT);
        t("a","b","c",DocumentPlan.Action.CONFLICT);
        t("a",null,"a",DocumentPlan.Action.LOCAL_MISSING);
        t("a",null,"b",DocumentPlan.Action.LOCAL_MISSING);
        t("a","a",null,DocumentPlan.Action.REMOTE_MISSING);
        t("a","b",null,DocumentPlan.Action.REMOTE_MISSING);
        t("a",null,null,DocumentPlan.Action.BOTH_MISSING);
        t("a","","a",DocumentPlan.Action.LOCAL_EDIT);
        t("a","a","",DocumentPlan.Action.REMOTE_EDIT);
        System.out.println("DocumentPlanTest: "+n+" cases passed");
    }
}
