package ru.myconcert.stage;
public final class CrossingPlanTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        check(CrossingPlan.fraction(0)==0&&CrossingPlan.fraction(22)==0);
        check(CrossingPlan.fraction(99)<1&&CrossingPlan.fraction(100)==1);
        float w=360,h=54;
        check(CrossingPlan.start(h)+3*CrossingPlan.spacing(h)+h*.5f<0);
        check(CrossingPlan.end(w,h)-h*.5f>w);
        check(CrossingPlan.exitStart(h)>0&&CrossingPlan.exitDistance(w,h,0)==0);
        check(Math.abs(CrossingPlan.exitStart(h)+CrossingPlan.exitDistance(w,h,1)-CrossingPlan.end(w,h))<.01f);
        check(CrossingPlan.exitDistance(w,h,.5f)==CrossingPlan.exitDistance(w,h,1)/2);
        float end=CrossingPlan.distance(w,h,1);
        check(end>0&&CrossingPlan.distance(w,h,.5f)==end/2);
        for(int i=0;i<4;i++){check(CrossingPlan.frame(i,0,h)==0);for(float d=0;d<end;d+=.3f){int f=CrossingPlan.frame(i,d,h);check(f>=0&&f<CrossingPlan.FRAMES);}}
        check(CrossingPlan.interpolate(0,1,100,200)==.5f&&CrossingPlan.interpolate(.1f,.6f,800,400)==.6f);
        float a=CrossingPlan.errorAnchor(-200,w,h),b=CrossingPlan.errorAnchor(400,w,h);
        check(a>=0&&b+3*h*.75f+h*.44f<=w+.01f);
        check(CrossingPlan.duration(0,1,1)>=650&&CrossingPlan.duration(.9f,1,1)>=80);
        check(CrossingPlan.stripeSlant(10)>0&&CrossingPlan.stripeSlant(10)<5);
        System.out.println("CrossingPlanTest OK");
    }
}
