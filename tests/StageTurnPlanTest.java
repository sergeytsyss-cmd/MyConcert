package ru.myconcert.stage;

final class StageTurnPlanTest {
    private static int n;
    private static void ok(boolean v){n++;if(!v)throw new AssertionError("case "+n);}
    public static void main(String[] args){
        ok(StageTurnPlan.progress(-200,1,400)==.5f);
        ok(StageTurnPlan.progress(200,-1,400)==.5f);
        ok(StageTurnPlan.progress(200,1,400)==0);
        ok(StageTurnPlan.progress(-1000,1,400)==.995f);
        ok(StageTurnPlan.progress(20,0,400)==0);
        ok(StageTurnPlan.progress(20,1,0)==0);
        ok(StageTurnPlan.progress(Float.NaN,1,400)==0);
        ok(!StageTurnPlan.commits(56,0,56));
        ok(StageTurnPlan.commits(57,0,56));
        ok(StageTurnPlan.commits(-57,0,56));
        ok(!StageTurnPlan.commits(100,100,56));
        ok(!StageTurnPlan.commits(0,200,56));
        // The reveal follows the gesture in both directions, with stationary pages.
        for(int w=240;w<=3200;w+=160){
            ok(StageTurnPlan.boundary(w,1,0)==w);
            ok(StageTurnPlan.boundary(w,1,1)==0);
            ok(StageTurnPlan.boundary(w,-1,0)==0);
            ok(StageTurnPlan.boundary(w,-1,1)==w);
            for(int step=0;step<=100;step++){
                float fraction=step/100f;
                float left=StageTurnPlan.boundary(w,1,fraction);
                float right=StageTurnPlan.boundary(w,-1,fraction);
                ok(left>=0&&left<=w&&right>=0&&right<=w);
                ok(Math.abs(left+right-w)<.001f);
                ok(Math.abs(right-w*fraction)<.001f);
                if(step>0)ok(left<=StageTurnPlan.boundary(w,1,(step-1)/100f)
                    &&right>=StageTurnPlan.boundary(w,-1,(step-1)/100f));
            }
        }
        ok(StageTurnPlan.snapshotSize(800,1280,2_000_000)==null);
        int[] old=StageTurnPlan.snapshotSize(800,1280,64_000_000);
        ok(old[0]==800&&old[1]==1280);
        for(int w=240;w<=3200;w+=160)for(int h=240;h<=3200;h+=160)
            for(long memory=2_000_000;memory<=65_000_000;memory+=3_000_000){
                int[] pair=StageTurnPlan.snapshotSize(w,h,memory);
                if(pair==null){ok(memory/24<Math.min((long)w*h,StageTurnPlan.MIN_PIXELS));continue;}
                long pixels=(long)pair[0]*pair[1];
                ok(pair[0]>0&&pair[1]>0&&pair[0]<=w&&pair[1]<=h);
                ok(pixels<=StageTurnPlan.MAX_PIXELS&&pixels*24<=memory);
                ok(Math.abs((double)pair[0]/w-(double)pair[1]/h)<=1d/Math.min(w,h));
            }
        System.out.println("StageTurnPlanTest: "+n+" checks passed");
    }
}
