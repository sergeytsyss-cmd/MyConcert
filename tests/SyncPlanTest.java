package ru.myconcert.stage;
import java.util.*;
public class SyncPlanTest {
    static final String A="aaaaaaaaaaaaaaaa",B="bbbbbbbbbbbbbbbb",C="cccccccccccccccc",D="dddddddddddddddd";
    static SyncPlan.Rev rev(String id,String... parents){return SyncPlan.parse(SyncPlan.name(id,Arrays.asList(parents)),"");}
    static void same(Object expected,Object actual,String msg){if(!expected.equals(actual))throw new AssertionError(msg+": expected "+expected+" got "+actual);System.out.println("PASS "+msg);}
    static List<String> heads(SyncPlan.Rev... r){ArrayList<String> ids=new ArrayList<>();for(SyncPlan.Rev x:SyncPlan.heads(Arrays.asList(r)))ids.add(x.id);Collections.sort(ids);return ids;}
    public static void main(String[] args){
        SyncPlan.Rev a=rev(A),b=rev(B,A),c=rev(C,A),d=rev(D,B,C);
        same("mc1_"+B+"_"+A+".json",b.name,"immutable revision naming");
        same(Arrays.asList(A),heads(a),"single root");
        same(Arrays.asList(B),heads(a,b),"new descendant");
        same(Arrays.asList(B,C),heads(a,b,c),"concurrent descendants preserved");
        same(Arrays.asList(D),heads(a,b,c,d),"merge resolves both branches");
        same(Arrays.asList(B,C),heads(b,c),"missing historical parent safe");
        same(SyncPlan.Action.PUSH,SyncPlan.decide("","","local",false,null,"",0),"initial cloud backup");
        same(SyncPlan.Action.PULL,SyncPlan.decide("","","empty",true,a,"remote",1),"initial empty device restores cloud");
        same(SyncPlan.Action.CONFLICT,SyncPlan.decide("","","local",false,a,"remote",1),"initial different nonempty data protected");
        same(SyncPlan.Action.ACK,SyncPlan.decide("","","same",false,a,"same",1),"identical data no upload");
        same(SyncPlan.Action.PUSH,SyncPlan.decide(A,"old","new",false,a,"old",1),"local changes uploaded");
        same(SyncPlan.Action.PULL,SyncPlan.decide(A,"old","old",false,b,"new",1),"remote changes downloaded");
        same(SyncPlan.Action.CONFLICT,SyncPlan.decide(A,"old","new-local",false,b,"new-remote",1),"both changed conflict");
        same(SyncPlan.Action.ACK,SyncPlan.decide(A,"old","new",false,b,"new",1),"independent identical edits");
        same(SyncPlan.Action.CONFLICT,SyncPlan.decide(A,"old","old",false,null,"",2),"branch conflict");
        same("true",String.valueOf(SyncPlan.parse("other-backup.json","")==null),"ignore unrelated files");
    }
}
