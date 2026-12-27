package ru.myconcert.stage;

final class StageBlockPlanTest {
    private static int n;
    private static void check(boolean ok,String msg){n++;if(!ok)throw new AssertionError(msg);}
    private static void near(float a,float b,String text){check(Math.abs(a-b)<.001f,text+": "+a+" != "+b);}
    public static void main(String[] args){
        // Narrow lyrics in a wide manual viewport, or an auto layout rebuilt
        // at full viewport width after a wrap/shaping fallback.
        StageBlockPlan p=new StageBlockPlan();p.include(0,185.5f);p.include(0,320.25f);p.include(0,89);
        near(p.offset(800),239.875f,"centre rendered block, not viewport");
        // Source leading spaces/tabs are part of the measured lines. One offset
        // applies to every line, so relative positions and indentation survive.
        p=new StageBlockPlan();p.include(0,280);p.include(65,400);p.include(105,175);
        float x=p.offset(800);near(x,200,"preserve left margin of block");
        near((65+x)-(0+x),65,"indent relative to first line");
        near((105+x)-(65+x),40,"relative indentation");
        // Compact auto-fit layout with a safety guard: exact rendered bounds win.
        p=new StageBlockPlan();p.include(0,292);near(p.offset(800),254,"ignore unused guard");
        // Right-aligned/BiDi text can require a negative translation.
        p=new StageBlockPlan();p.include(500,800);p.include(620,800);near(p.offset(800),-250,"right aligned narrow block");
        p=new StageBlockPlan();p.include(0,800);near(p.offset(800),0,"full viewport");
        p=new StageBlockPlan();p.include(-4,805);near(p.offset(800),0,"oversize fallback retains scrolling layout");
        p=new StageBlockPlan();near(p.offset(800),0,"only blank lines");
        p.include(Float.NaN,90);p.include(0,Float.POSITIVE_INFINITY);near(p.offset(800),0,"ignore invalid bounds");
        check(!StageBlockPlan.visible(" \t\r\n\u00a0",0,5),"blank lines ignore spaces and tabs");
        check(StageBlockPlan.visible("  Песня  ",0,9),"visible title");
        check(!StageBlockPlan.visible("A\n\nB",2,3),"empty stanza line");
        for(int w:new int[]{240,320,480,600,800,1024,1440,2560})
            for(int left=0;left<w;left+=17)
                for(int right=left;right<=w;right+=31){
                    p=new StageBlockPlan();p.include(left,right);
                    float dx=p.offset(w);
                    near(left+dx,w-right-dx,"equal left/right free space");
                    check(left+dx>=-.001f&&right+dx<=w+.001f,"no edge clipping");
                }
        System.out.println("StageBlockPlanTest passed "+n+" checks");
    }
}
