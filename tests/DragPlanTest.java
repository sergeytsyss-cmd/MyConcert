package ru.myconcert.stage;
public final class DragPlanTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  check(DragPlan.destination(0,new float[]{10,30},new int[]{0,1},1)==0);
  check(DragPlan.destination(-100,new float[]{10,30,50},new int[]{0,1,2},2)==0);
  check(DragPlan.destination(200,new float[]{10,30,50},new int[]{0,1,2},0)==2);
  check(DragPlan.translation(50,60,100,130)==40);
  check(DragPlan.scrollStep(0,400,80,15)==-15);
  check(DragPlan.scrollStep(400,400,80,15)==15);
  check(DragPlan.scrollStep(200,400,80,15)==0);
  java.util.ArrayList<String> two=new java.util.ArrayList<>(java.util.Arrays.asList("A","B"));
  int first=DragPlan.destination(-20,new float[]{10,30},new int[]{0,1},1);
  check(ListOrder.move(two,1,first)&&two.equals(java.util.Arrays.asList("B","A")));
  java.util.ArrayList<String> three=new java.util.ArrayList<>(java.util.Arrays.asList("A","B","C"));
  first=DragPlan.destination(10,new float[]{10,30,50},new int[]{0,1,2},2);
  check(ListOrder.move(three,2,first)&&three.equals(java.util.Arrays.asList("C","A","B")));
  check(DragPlan.translation(300,30,180,60)==-390);
  check(DragPlan.shift(2,0,0,55)==55&&DragPlan.shift(2,0,1,55)==55);
  check(DragPlan.shift(0,2,1,55)==-55&&DragPlan.shift(0,2,2,55)==-55);
  check(DragPlan.shift(2,2,0,55)==0&&DragPlan.shift(1,2,0,55)==0);
  System.out.println("DragPlanTest OK");
 }
}
