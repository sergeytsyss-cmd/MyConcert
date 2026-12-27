package ru.myconcert.stage;
public final class InstallPlanTest {
    static int n;
    static void ok(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
    public static void main(String[] args){
        ok(InstallPlan.fresh(100,100,0));       // clean install, even with unexpected old data
        ok(!InstallPlan.fresh(100,200,0));      // first update from 1.7.3: preserve data
        ok(!InstallPlan.fresh(100,200,100));    // ordinary update with installation marker
        ok(!InstallPlan.fresh(100,100,100));    // another launch of the same installed version
        ok(InstallPlan.fresh(300,300,100));     // reinstall, stale marker
        ok(!InstallPlan.fresh(0,0,0));         // unreliable package metadata, preserve data
        ok(!InstallPlan.fresh(200,100,0));
        System.out.println("InstallPlanTest: "+n+" checks passed");
    }
}
