package ru.myconcert.stage;
/** All positions use actual completed work and physical travel distance; never elapsed-time progress. */
final class CrossingPlan {
    static final int FRAMES=24;
    private static final float[] STRIDE={.7221795f,.6808333f,.6808333f,.6642949f};
    static float fraction(int percent){return Math.max(0f,Math.min(1f,(percent-22)/78f));}
    static float stripeSlant(float height){return height*.38f;}
    static float spacing(float h){return h*.64f;}
    static float start(float h){return -(3*spacing(h)+h*.58f);}
    static float end(float width,float h){return width+h*.58f;}
    static float exitStart(float h){return h*.52f;}
    static float exitDistance(float width,float h,float fraction){return Math.max(0,end(width,h)-exitStart(h))*Math.max(0f,Math.min(1f,fraction));}
    static float distance(float width,float h,float fraction){return (end(width,h)-start(h))*Math.max(0f,Math.min(1f,fraction));}
    static int frame(int i,float distance,float h){
        if(h<=0)return 0;
        double phase=Math.max(0,distance)/(STRIDE[i]*h);
        return (int)Math.floor(phase*FRAMES)%FRAMES;
    }
    // Ensure an error gesture can be seen even before a validated connection or near the right edge.
    static float errorAnchor(float first,float width,float h){
        float spread=h*.75f;
        float min=h*.44f,max=width-h*.44f-3*spread;
        if(min>max)return (width-3*spread)/2;
        return Math.max(min,Math.min(max,first));
    }
    static long duration(float start,float target,long interval){
        // Minimum distance-proportional transit time limits apparent sprite teleporting
        // during an instantaneous verified jump, without holding the network worker.
        return Math.max(Math.max(80,Math.min(420,interval)),Math.round(650*Math.max(0,target-start)));
    }
    static float interpolate(float start,float target,long elapsed,long duration){
        if(duration<=0||elapsed>=duration)return target;
        if(elapsed<=0)return start;
        return start+(target-start)*elapsed/(float)duration;
    }
}
