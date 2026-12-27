package ru.myconcert.stage;
import java.util.*;
public class ServiceDataTest {
    static int checks=0;
    static void check(boolean b){if(!b)throw new AssertionError("case "+checks);checks++;}
    static SyncPlan.Rev rev(String id,String... parents){return SyncPlan.parse(SyncPlan.name(id,Arrays.asList(parents)),"");}
    public static void main(String[] args){
        String a="0000000000000001",b="0000000000000002",c="0000000000000003",d="0000000000000004";
        SyncPlan.Rev r1=rev(a),r2=rev(b,a),r3=rev(c,a),r4=rev(d,b,c);
        check(ServiceData.managed(r1.name));
        check(ServiceData.managed("my-concert-data.txt"));
        check(ServiceData.managed("my-concert-backup.json"));
        check(!ServiceData.managed("song.docx"));
        check(!ServiceData.managed("custom.json"));
        check(!ServiceData.managed("lyrics.txt"));
        check(!ServiceData.obsolete(r4.name,r4.name));
        check(!ServiceData.obsolete("my-concert-data.txt",r4.name));
        check(ServiceData.obsolete(r1.name,r4.name));
        ArrayList<SyncPlan.Rev> list=new ArrayList<>(Arrays.asList(r4,r2,r3,r1));
        List<String> order=ServiceData.removalOrder(list,d);
        check(order.size()==3);check(order.get(0).equals(r1.name));
        for(String name:order){list.removeIf(r->r.name.equals(name));check(SyncPlan.heads(list).size()==1&&SyncPlan.heads(list).get(0).id.equals(d));}
        check(list.size()==1);
        System.out.println("ServiceDataTest: "+checks+" checks passed");
    }
}
