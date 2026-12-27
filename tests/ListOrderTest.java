package ru.myconcert.stage;
import java.util.*;
public class ListOrderTest {
    static int n;
    static void ok(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
    public static void main(String[] args){
        List<String> order=new ArrayList<>(Arrays.asList("A","B","C","D"));
        ok(ListOrder.move(order,3,0));ok(order.equals(Arrays.asList("D","A","B","C")));
        ok(ListOrder.move(order,0,3));ok(order.equals(Arrays.asList("A","B","C","D")));
        ok(ListOrder.move(order,1,2));ok(order.equals(Arrays.asList("A","C","B","D")));
        ok(!ListOrder.move(order,-1,0));ok(!ListOrder.move(order,0,4));ok(!ListOrder.move(order,1,1));
        ok(order.equals(Arrays.asList("A","C","B","D")));
        ok(!ListOrder.move(Collections.emptyList(),0,1));
        List<String> duplicates=new ArrayList<>(Arrays.asList("a","b","a"));
        ok(ListOrder.move(duplicates,2,1));ok(duplicates.equals(Arrays.asList("a","a","b")));
        System.out.println("ListOrderTest: "+n+" checks passed");
    }
}
