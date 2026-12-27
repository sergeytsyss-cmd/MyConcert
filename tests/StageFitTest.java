package ru.myconcert.stage;
public class StageFitTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        StageFit.Result shortSong=StageFit.choose(8,72,(p,s)->p*s<=60);
        StageFit.Result longSong=StageFit.choose(8,72,(p,s)->p*s<=23);
        check(shortSong.px==60&&shortSong.fits);
        check(longSong.px==23&&longSong.fits);
        check(longSong.px<shortSong.px);
        StageFit.Result massive=StageFit.choose(8,72,(p,s)->false);
        check(massive.px==8&&!massive.fits);
        StageFit.Result roomy=StageFit.choose(8,72,(p,s)->p*s<=100);
        check(roomy.px==72&&roomy.spacing==1.2f);
        StageFit.Result compact=StageFit.choose(8,72,(p,s)->p*s<=72);
        check(compact.px==72&&compact.spacing==1f);
        check(StageFit.choose(8,72,(p,s)->p<=8).px==8);
        check(StageFit.blockWidth(120.2f,400)==121);
        check(StageFit.blockWidth(600f,400)==400);
        check(StageFit.blockWidth(400f,400)==400);
        check(StageFit.blockWidth(0,400)==1);
        check(StageFit.blockWidth(Float.NaN,400)==1);
        check(StageFit.blockWidth(33.3f,100)==34);
        // A wider/bolder font must reduce the size instead of wrapping a long verse.
        StageFit.Result narrow=StageFit.chooseUnwrapped(8,72,p->p*8<=400,(p,s)->p*s<=60);
        StageFit.Result wide=StageFit.chooseUnwrapped(8,72,p->p*12<=400,(p,s)->p*s<=60);
        check(narrow.px==50&&narrow.fits);
        check(wide.px==33&&wide.fits);
        check(wide.px<narrow.px);
        StageFit.Result longLine=StageFit.chooseUnwrapped(8,72,p->p*80<=400,(p,s)->true);
        check(longLine.px==5&&longLine.fits);
        StageFit.Result tooTall=StageFit.chooseUnwrapped(8,72,p->p*10<=400,(p,s)->false);
        check(tooTall.px==8&&!tooTall.fits);
        StageFit.Result both=StageFit.chooseUnwrapped(8,72,p->p*90<=400,(p,s)->false);
        check(both.px==4&&!both.fits);
        check(StageFit.sourceLines("one\ntwo\n\nthree")==4);
        check(StageFit.sourceLines("one\n")==2);
        check(StageFit.sourceLines("")==1);
        System.out.println("StageFitTest: 22 checks passed");
    }
}
