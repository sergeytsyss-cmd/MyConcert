package ru.myconcert.stage;
import java.util.*;
public class RevisionMergeTest {
    static int n;
    static void ok(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
    static LinkedHashMap<String,String> m(String... pairs){LinkedHashMap<String,String> map=new LinkedHashMap<>();for(int i=0;i<pairs.length;i+=2)map.put(pairs[i],pairs[i+1]);return map;}
    static void collision(Runnable test){try{test.run();throw new AssertionError("expected conflict");}catch(RevisionMerge.Collision expected){n++;}}
    public static void main(String[] args){
        Map<String,String> base=m("song1","old1","song2","old2","concert","old3");
        Map<String,String> phone=m("song1","new1","song2","old2","concert","old3");
        Map<String,String> tablet=m("song1","old1","song2","new2","concert","edited");
        ok(RevisionMerge.records(base,phone,tablet).equals(m("song1","new1","song2","new2","concert","edited")));
        ok(RevisionMerge.records(base,base,tablet).equals(tablet));
        ok(RevisionMerge.records(base,phone,base).equals(phone));
        ok(RevisionMerge.records(base,phone,phone).equals(phone));
        ok(RevisionMerge.records(base,m("song1","old1","song2","old2","concert","old3","phone-add","a"),m("song1","old1","song2","old2","concert","old3","tablet-add","b")).size()==5);
        ok(!RevisionMerge.records(base,m("song2","old2","concert","old3"),tablet).containsKey("song1"));
        collision(()->RevisionMerge.records(base,phone,m("song1","different","song2","old2","concert","old3")));
        collision(()->RevisionMerge.records(base,m("song2","old2","concert","old3"),phone));
        Map<String,String> reorder=m("concert","old3","song1","old1","song2","old2");
        ok(new ArrayList<>(RevisionMerge.records(base,reorder,tablet).keySet()).equals(new ArrayList<>(reorder.keySet())));
        collision(()->RevisionMerge.records(base,reorder,m("song2","old2","song1","old1","concert","old3")));
        ok(RevisionMerge.choose("base","base","cloud").equals("cloud"));
        ok(RevisionMerge.choose("base","local","base").equals("local"));
        // Smartphone -> tablet and tablet -> smartphone: the ordered concert
        // object is retained exactly (including part boundaries and song count).
        Map<String,String> before=m("concert","part1:a,b,c;part2:d,e");
        Map<String,String> fromPhone=m("concert","part1:c,a,b;part2:d,e");
        Map<String,String> fromTablet=m("concert","part1:c,a;part2:e,d,b");
        ok(RevisionMerge.records(before,before,fromPhone).equals(fromPhone));
        ok(RevisionMerge.records(fromPhone,fromPhone,fromTablet).equals(fromTablet));
        ok(RevisionMerge.records(fromPhone,fromTablet,fromPhone).equals(fromTablet));
        // A genuine collision always accepts the newest cloud record; independent local
        // changes remain. Delete/edit and order collisions are also deterministic.
        ok(RevisionMerge.records(base,phone,m("song1","cloud","song2","new2","concert","old3"),true).equals(m("song1","cloud","song2","new2","concert","old3")));
        ok(RevisionMerge.records(base,m("song1","local","song2","local2","concert","old3"),m("song1","cloud","song2","old2","concert","old3"),true).equals(m("song1","cloud","song2","local2","concert","old3")));
        ok(!RevisionMerge.records(base,phone,m("song2","old2","concert","old3"),true).containsKey("song1"));
        ok(RevisionMerge.records(before,fromPhone,fromTablet,true).equals(fromTablet));
        ok(new ArrayList<>(RevisionMerge.records(base,reorder,m("song2","old2","song1","old1","concert","old3"),true).keySet()).equals(Arrays.asList("song2","song1","concert")));
        System.out.println("RevisionMergeTest: "+n+" checks passed");
    }
}
