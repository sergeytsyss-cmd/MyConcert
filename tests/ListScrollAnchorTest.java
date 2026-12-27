package ru.myconcert.stage;
import java.util.*;
public class ListScrollAnchorTest {
    static int n;
    static void ok(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
    public static void main(String[] args){
        List<String> old=Arrays.asList("a","b","c","d","e");
        List<Integer> tops=Arrays.asList(0,100,200,300,400), bottoms=Arrays.asList(100,200,300,400,500);
        ListScrollAnchor a=ListScrollAnchor.capture(220,old,tops,bottoms);
        // Same visible song and same partial-row offset, even when a previous row disappears.
        ok(a.target(Arrays.asList("b","c","d","e"),Arrays.asList(0,100,200,300),400,150)==120);
        // If that visible song is removed, the next surviving song occupies its place.
        ok(a.target(Arrays.asList("a","b","d","e"),Arrays.asList(0,100,200,300),400,150)==220);
        ok(a.target(old,tops,500,150)==220);
        // New rows above the anchor keep the existing song on screen.
        ok(a.target(Arrays.asList("x","a","b","c","d","e"),Arrays.asList(0,100,200,300,400,500),600,150)==320);
        // Near the end, avoid overscrolling after deleting the last row.
        ListScrollAnchor end=ListScrollAnchor.capture(350,old,tops,bottoms);
        ok(end.target(Arrays.asList("a","b","c","d"),Arrays.asList(0,100,200,300),400,150)==250);
        // Whole list now fits and/or is empty.
        ok(a.target(Collections.singletonList("a"),Collections.singletonList(0),100,150)==0);
        ok(a.target(Collections.emptyList(),Collections.emptyList(),80,150)==0);
        // At top, stay at top when a new song is inserted.
        ListScrollAnchor top=ListScrollAnchor.capture(0,old,tops,bottoms);
        ok(top.target(Arrays.asList("x","a","b","c","d","e"),Arrays.asList(0,100,200,300,400,500),600,150)==0);
        System.out.println("ListScrollAnchorTest: "+n+" checks passed");
    }
}
