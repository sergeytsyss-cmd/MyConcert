package ru.myconcert.stage;
final class StageHeaderPlanTest {
    private static int checks=0;
    private static void check(boolean ok,String msg){checks++;if(!ok)throw new AssertionError(msg);}
    private static StageHeaderPlan at(int width,int left,int right,int desired){return StageHeaderPlan.choose(width,left,right,20,2,2,desired);}
    public static void main(String[] args){
        StageHeaderPlan p=at(600,120,48,100);
        check(p.titleLeft==250&&p.titleWidth==100&&p.edge==20,"short title centred on screen");
        p=at(320,120,48,70);
        check(p.titleLeft==125&&p.titleWidth==70&&p.edge==2,"reduced sides allow exact centering");
        p=at(320,120,48,100);
        check(p.titleLeft==142&&p.titleWidth==100&&p.edge==20,"one line shifts just enough");
        p=at(320,120,48,140);
        check(p.titleLeft==124&&p.titleWidth==140&&p.edge==2,"reduce sides before wrapping");
        p=at(320,120,48,400);
        check(p.titleLeft==124&&p.titleWidth==144&&p.edge==2,"wrap only in full safe title area");
        p=at(320,48,48,100);
        check(p.titleLeft==110&&p.titleWidth==100,"standalone screen centred");
        p=at(320,120,48,0);
        check(p.titleWidth==0&&p.edge==20,"hidden title consumes no width");
        for(int w:new int[]{320,360,411,600,800,1024,1280})
            for(int left:new int[]{48,75,120,155})
                for(int right:new int[]{48,60})
                    for(int desired=1;desired<=2*w;desired+=7){
                        p=at(w,left,right,desired);
                        check(p.titleLeft>=p.edge+left+2&&p.titleLeft+p.titleWidth<=w-p.edge-right-2,"no overlap");
                        check(p.titleWidth<=desired&&p.titleWidth>=0,"bounded title");
                        if((w-desired)/2>=2+left+2&&(w-desired)/2+desired<=w-2-right-2)
                            check(Math.abs(2*p.titleLeft+p.titleWidth-w)<=1&&p.titleWidth==desired,"true centre whenever possible");
                        int max=w-2*2-left-right-2*2;
                        if(desired<=max)check(p.titleWidth==desired,"no premature wrap");
                        else check(p.titleWidth==max,"all safe available width used");
                    }
        // A two-line title wraps in an asymmetric safe area, but the
        // longest printed line can still be physically centered.
        p=at(600,120,48,650);
        StageHeaderPlan centered=StageHeaderPlan.positionWrapped(600,120,48,2,2,p,240);
        check(centered.titleWidth==p.titleWidth,"retain exact wrap width");
        check(Math.abs(2*centered.titleLeft+centered.titleWidth-600)<=1,"wrapped block is screen centered");
        for(int w:new int[]{320,360,411,600,800,1024,1280})
            for(int left:new int[]{48,75,120,155})
                for(int right:new int[]{48,60}){
                    p=at(w,left,right,2*w);
                    for(int visible=1;visible<=p.titleWidth;visible+=5){
                        centered=StageHeaderPlan.positionWrapped(w,left,right,2,2,p,visible);
                        int glyphLeft2=2*centered.titleLeft+centered.titleWidth-visible;
                        int glyphRight2=glyphLeft2+2*visible;
                        check(centered.titleWidth==p.titleWidth,"no rewrap");
                        check(glyphLeft2>=2*(centered.edge+left+2)-1&&glyphRight2<=2*(w-centered.edge-right-2)+2,"printed glyphs clear controls");
                        if((w-visible)/2>=2+left+2&&(w-visible)/2+visible<=w-2-right-2)
                            check(Math.abs(2*centered.titleLeft+centered.titleWidth-w)<=2,"wrapped block true center whenever possible");
                    }
                }
        System.out.println("StageHeaderPlanTest passed "+checks+" checks");
    }
}
