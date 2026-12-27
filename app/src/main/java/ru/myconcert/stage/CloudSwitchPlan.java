package ru.myconcert.stage;
import java.util.*;
final class CloudSwitchPlan {
    static boolean replaces(String old,boolean pending,String next){return pending||(!old.isEmpty()&&!old.equals(next));}
    static SyncPlan.Rev latest(List<SyncPlan.Rev> heads){
        if(heads.isEmpty())return null;
        return Collections.max(heads,Comparator.comparing((SyncPlan.Rev r)->r.modified).thenComparing(r->r.id));
    }
}
