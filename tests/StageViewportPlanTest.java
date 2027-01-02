package ru.myconcert.stage;
public class StageViewportPlanTest {
    static int checks;
    static void ok(boolean b){if(!b)throw new AssertionError("case "+checks);checks++;}
    public static void main(String[] args){
        StageViewportPlan.Edge square=StageViewportPlan.edges(2,16,true,0,0,0,8,2);
        ok(square.safeBottom==2&&square.innerSide==0);
        ok(StageViewportPlan.edges(4,16,true,17,29,0,20,2).safeBottom==10);
        ok(StageViewportPlan.edges(2,16,true,30,20,45,8,2).safeBottom==45);
        StageViewportPlan.Edge legacy=StageViewportPlan.edges(4,16,false,0,0,0,8,2);
        ok(legacy.safeBottom==16&&legacy.innerSide==8);
        ok(StageViewportPlan.edges(2,16,false,0,0,45,8,2).safeBottom==45);
        ok(StageViewportPlan.edges(4,16,true,2,1,0,20,2).safeBottom==4);
        ok(StageViewportPlan.edges(2,16,true,60,30,0,30,2).safeBottom==20);
        ok(StageViewportPlan.edges(2,16,true,90,30,0,8,2).safeBottom>30);
        for(int r=0;r<=150;r++)for(int x=0;x<=150;x++){
            StageViewportPlan.Edge e=StageViewportPlan.edges(2,16,true,r,r/2,0,x,2);
            ok(e.safeBottom>=Math.ceil(r/3.0));
            // Neither extreme of the lyric viewport is within the clipped circle.
            if(x<r&&e.safeBottom<r)ok(Math.pow(r-x,2)+Math.pow(r-e.safeBottom,2)<=r*r+.00001);
            // Footer gets protected horizontal space at its lower (2 px) boundary.
            int side=x+e.innerSide;
            if(side<r&&r>2)ok(Math.pow(r-side,2)+Math.pow(r-2,2)<=r*r+.00001);
        }
        ok(StageViewportPlan.bandHeight(square,false,24,17,2)==2);
        ok(StageViewportPlan.bandHeight(square,true,24,17,2)==24);
        ok(StageViewportPlan.bandHeight(legacy,false,24,17,2)==16);
        ok(StageViewportPlan.bandHeight(legacy,true,24,17,2)==24);
        ok(StageViewportPlan.bandHeight(legacy,true,24,30,2)==34);
        StageViewportPlan.Edge big=StageViewportPlan.edges(2,16,true,90,60,0,30,2);
        ok(StageViewportPlan.bandHeight(big,true,24,17,2)==big.safeBottom);
        StageViewportPlan.Edge cut=StageViewportPlan.edges(2,16,true,20,20,12,8,2);
        ok(StageViewportPlan.bandHeight(cut,true,24,17,2)==36);
        ok(StageViewportPlan.positionLabel(1,3).equals("Второе отделение / 3-я песня"));
        ok(StageViewportPlan.positionLabel(4,12).equals("Пятое отделение / 12-я песня"));
        ok(StageViewportPlan.titleSize(true,26)==17f);
        ok(Math.abs(StageViewportPlan.titleSize(false,26)-18.7f)<.001f);
        ok(Math.abs(StageViewportPlan.titleSize(false,8)-10.2f)<.001f);
        // Both controls retain their original widths; no longer share space with metadata.
        StageHeaderPlan p=StageHeaderPlan.choose(400,48,48,8,2,2,120);
        ok(p.titleLeft==140&&p.titleWidth==120);
        StageHeaderPlan q=StageHeaderPlan.choose(340,48,48,8,2,2,230);
        ok(q.titleLeft==55&&q.titleWidth==230);
        System.out.println("StageViewportPlanTest: "+checks+" checks passed");
    }
}
