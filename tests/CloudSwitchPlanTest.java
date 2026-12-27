package ru.myconcert.stage;
import java.util.*;
public class CloudSwitchPlanTest {
    static int checks;
    static void check(boolean b){if(!b)throw new AssertionError("case "+checks);checks++;}
    public static void main(String[] args){
        check(CloudSwitchPlan.replaces("yandex",false,"dropbox"));
        check(CloudSwitchPlan.replaces("dropbox",false,"yandex"));
        check(!CloudSwitchPlan.replaces("yandex",false,"yandex"));
        check(!CloudSwitchPlan.replaces("",false,"dropbox"));
        check(CloudSwitchPlan.replaces("dropbox",true,"dropbox"));
        check(CloudSwitchPlan.replaces("dropbox",true,"yandex"));
        check(CloudSwitchPlan.replaces("",true,"yandex"));
        check(CloudSwitchPlan.latest(Collections.emptyList())==null);
        SyncPlan.Rev a=new SyncPlan.Rev("a","",Collections.emptyList(),"2026-01-01");
        SyncPlan.Rev b=new SyncPlan.Rev("b","",Collections.emptyList(),"2026-01-02");
        check(CloudSwitchPlan.latest(Arrays.asList(a,b))==b);
        check(CloudSwitchPlan.latest(Arrays.asList(b,a))==b);
        System.out.println("CloudSwitchPlanTest: "+checks+" checks passed");
    }
}
