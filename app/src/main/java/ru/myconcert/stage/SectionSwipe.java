package ru.myconcert.stage;
/** Horizontal section selection does not also trigger the stage start action. */
final class SectionSwipe {
    static final int NONE=0,TAP=1,NEXT=2,PREVIOUS=3;
    static int classify(float dx,float dy,float threshold,float slop,boolean moved){
        float x=Math.abs(dx),y=Math.abs(dy);
        if(x>=threshold&&x>=y*1.25f)return dx<0?NEXT:PREVIOUS;
        if(!moved&&x<=slop&&y<=slop)return TAP;
        return NONE;
    }
    /** 0 undecided, 1 horizontal, 2 vertical. Lock once motion is intentional. */
    static int lock(float dx,float dy,float slop){
        float x=Math.abs(dx),y=Math.abs(dy);
        if(x>slop&&x>y*1.25f)return 1;
        if(y>slop&&y>=x)return 2;
        return 0;
    }
    static int target(int count,int current,int gesture){
        int step=gesture==NEXT?1:gesture==PREVIOUS?-1:0;
        return Math.max(0,Math.min(count-1,current+step));
    }
}
