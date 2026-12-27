package ru.myconcert.stage;
public final class SyncProgressPlanTest {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
  SyncProgressPlan p=new SyncProgressPlan();
  check(p.get()==0);check(p.advance(22));check(!p.advance(2));check(p.get()==22);
  p.advance(120);check(p.get()==99);p.complete();check(p.get()==100);p.reset();check(p.get()==0);
  check(SyncProgressPlan.documents(0,47)==35);check(SyncProgressPlan.documents(47,47)==75);
  check(SyncProgressPlan.documents(24,47)>SyncProgressPlan.documents(23,47));
  System.out.println("SyncProgressPlanTest OK");
 }
}
