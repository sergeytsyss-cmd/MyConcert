package ru.myconcert.stage;

/** Horizontal placement in screen coordinates. Prefer exact screen centering;
 * sacrifice symmetry only when that is necessary to fit the title. */
final class StageHeaderPlan {
    final int edge,titleLeft,titleWidth;
    private StageHeaderPlan(int edge,int titleLeft,int titleWidth){
        this.edge=edge;this.titleLeft=titleLeft;this.titleWidth=titleWidth;
    }
    static StageHeaderPlan choose(int width,int left,int right,int preferredEdge,int minimumEdge,int gap,int desired){
        int normal=Math.max(0,preferredEdge),tight=Math.max(0,Math.min(normal,minimumEdge));
        int normalLeft=normal+left+gap,normalRight=width-normal-right-gap;
        int tightLeft=tight+left+gap,tightRight=width-tight-right-gap;
        int centre=(width-desired)/2;
        if(desired==0)return new StageHeaderPlan(normal,Math.max(0,normalLeft),0);
        if(centre>=normalLeft&&centre+desired<=normalRight)return new StageHeaderPlan(normal,centre,desired);
        if(centre>=tightLeft&&centre+desired<=tightRight)return new StageHeaderPlan(tight,centre,desired);
        boolean normalFits=desired<=normalRight-normalLeft;
        int edge=normalFits?normal:tight;
        int start=normalFits?normalLeft:tightLeft,end=normalFits?normalRight:tightRight;
        int available=Math.max(0,end-start);
        int actual=Math.min(desired,available);
        // Keep the title as close to the screen centre as the controls permit.
        int x=Math.max(start,Math.min((width-actual)/2,end-actual));
        return new StageHeaderPlan(edge,x,actual);
    }
    /** Preserve the already chosen wrapping width; position the visible title block
     * rather than the asymmetric space used to measure it. Controls stay clear of glyphs. */
    static StageHeaderPlan positionWrapped(int width,int left,int right,int minimumEdge,int gap,StageHeaderPlan wrapped,int visible){
        int actual=Math.min(wrapped.titleWidth,Math.max(0,visible));
        StageHeaderPlan placement=choose(width,left,right,wrapped.edge,minimumEdge,gap,actual);
        int x=placement.titleLeft+(placement.titleWidth-wrapped.titleWidth)/2;
        return new StageHeaderPlan(placement.edge,x,wrapped.titleWidth);
    }
}
