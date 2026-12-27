package ru.myconcert.stage;
public class SectionSwipeTest {
    static int n;
    static void ok(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
    static int gesture(float x,float y,boolean moved){return SectionSwipe.classify(x,y,48,8,moved);}
    public static void main(String[] args){
        ok(gesture(0,0,false)==SectionSwipe.TAP);
        ok(gesture(4,-5,false)==SectionSwipe.TAP);
        ok(gesture(-50,8,true)==SectionSwipe.NEXT);
        ok(gesture(50,8,true)==SectionSwipe.PREVIOUS);
        ok(gesture(-48,0,true)==SectionSwipe.NEXT);
        ok(gesture(-40,0,true)==SectionSwipe.NONE);
        ok(gesture(-60,60,true)==SectionSwipe.NONE);
        ok(gesture(2,80,true)==SectionSwipe.NONE);
        ok(gesture(0,0,true)==SectionSwipe.NONE);
        ok(gesture(9,0,false)==SectionSwipe.NONE);
        ok(SectionSwipe.lock(3,2,8)==0);
        ok(SectionSwipe.lock(-20,5,8)==1);
        ok(SectionSwipe.lock(20,5,8)==1);
        ok(SectionSwipe.lock(2,20,8)==2);
        ok(SectionSwipe.lock(20,20,8)==2);
        ok(SectionSwipe.lock(12,10,8)==0);
        for(int count=1;count<=5;count++)for(int part=0;part<count;part++){
            ok(SectionSwipe.target(count,part,SectionSwipe.NEXT)==Math.min(count-1,part+1));
            ok(SectionSwipe.target(count,part,SectionSwipe.PREVIOUS)==Math.max(0,part-1));
            ok(SectionSwipe.target(count,part,SectionSwipe.TAP)==part);
        }
        ConcertParts p=new ConcertParts();p.resize(3);p.part(0).add("a");p.part(2).add("b");
        int part=SectionSwipe.target(3,0,SectionSwipe.NEXT);
        ok(part==1&&p.firstIn(part)==-1&&p.part(part).isEmpty());
        part=SectionSwipe.target(3,part,SectionSwipe.NEXT);
        ok(part==2&&p.firstIn(part)==1&&p.songAt(p.firstIn(part)).equals("b"));
        System.out.println("SectionSwipeTest: "+n+" checks passed");
    }
}
