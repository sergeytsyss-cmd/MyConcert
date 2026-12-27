package ru.myconcert.stage;
import java.util.*;
public final class FreeSongOrderTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  List<String> alpha=Arrays.asList("A","B","C");
  ArrayList<String> order=FreeSongOrder.reconcile(null,alpha);
  check(order.equals(alpha));check(FreeSongOrder.moveVisible(order,alpha,2,0));check(order.equals(Arrays.asList("C","A","B")));
  check(FreeSongOrder.reconcile(order,Arrays.asList("B","A","C","D")).equals(Arrays.asList("C","A","B","D")));
  check(FreeSongOrder.reconcile(order,Arrays.asList("B","A")).equals(Arrays.asList("A","B")));
  check(FreeSongOrder.moveVisible(order,Arrays.asList("C","B"),1,0));check(order.equals(Arrays.asList("B","A","C")));
  check(FreeSongOrder.moveVisible(order,order,0,2));check(order.equals(Arrays.asList("A","C","B")));
  System.out.println("FreeSongOrderTest OK");
 }
}
