package ru.myconcert.stage;
public final class ThemePaletteTest {
    private static int count;
    private static void check(boolean value,String reason){count++;if(!value)throw new AssertionError(reason);}
    private static double channel(int v){double x=v/255.0;return x<=.04045?x/12.92:Math.pow((x+.055)/1.055,2.4);}
    private static double luminance(int c){return .2126*channel((c>>>16)&255)+.7152*channel((c>>>8)&255)+.0722*channel(c&255);}
    private static void readable(int fg,int bg,String title){double a=luminance(fg),b=luminance(bg);double ratio=(Math.max(a,b)+.05)/(Math.min(a,b)+.05);check(ratio>=4.5,title+" contrast "+ratio);}
    private static boolean gray(int v){return ((v>>>16)&255)==((v>>>8)&255)&&((v>>>8)&255)==(v&255);}
    public static void main(String[] args){
        check(java.util.Arrays.equals(ThemePalette.LABELS,new String[]{"Морская","Кофейная","Оливковая","Серая","Коралловая"}),"five approved labels");
        check(ThemePalette.normalize(-1)==ThemePalette.BLUE&&ThemePalette.normalize(9)==ThemePalette.BLUE,"safe fallback");
        for(boolean light:new boolean[]{false,true}){
            ThemePalette original=ThemePalette.of(light), marine=ThemePalette.of(light,ThemePalette.BLUE);
            check(original.background==marine.background&&original.panel==marine.panel&&original.foreground==marine.foreground,"marine original");
            check(original.background==(light?0xffffffff:0xff080909),"original marine UI background");
            check(original.panel==(light?0xfff3f3f3:0xff1d2429),"original marine panels");
            for(int i=0;i<ThemePalette.LABELS.length;i++){
                ThemePalette p=ThemePalette.of(light,i);String name=ThemePalette.LABELS[i]+"/"+light;
                check(p.family==i&&p.light==light,name+" selection");
                readable(p.foreground,p.background,name+" main");readable(p.foreground,p.panel,name+" lyrics");readable(p.foreground,p.dialogBackground,name+" dialog");
                readable(p.muted,p.background,name+" muted");readable(p.primaryText,p.primary,name+" primary");
                readable(p.secondaryText,p.secondaryButton,name+" secondary");readable(p.selectedTabText,p.selectedTab,name+" selected tab");readable(p.unselectedTabText,p.unselectedTab,name+" unselected tab");
                readable(p.editorNote,p.panel,name+" note");readable(p.radioChecked,p.dialogBackground,name+" radio");
                if(i==ThemePalette.MONO){for(int c:new int[]{p.background,p.panel,p.border,p.foreground,p.muted,p.drag,p.primary,p.primaryText,p.dialogBackground,p.editorMenu,p.editorNote,p.radioChecked})check(gray(c),name+" neutral grayscale");}
                check(p.appStyle()!=null&&p.editorStyle()!=null,name+" styles");
                int[] dark={0xff18232b,0xff40332b,0xff30382a,0xff141414,0xff542d36};
                int[] pale={0xfff1f4f6,0xfff4ece3,0xfff0f2e9,0xfff7f7f7,0xfffff2e8};
                ThemePalette.StageColors stage=ThemePalette.stageColors(light,i);
                check(stage.background==(light?pale[i]:dark[i])&&stage.foreground==(light?dark[i]:pale[i]),name+" exact stage endpoints");
                readable(stage.foreground,stage.background,name+" stage lyrics");
                readable(stage.muted,stage.background,name+" stage secondary");
                readable(stage.note,stage.background,name+" stage note");
                double backL=luminance(stage.back),bgL=luminance(stage.background);check((Math.max(backL,bgL)+.05)/(Math.min(backL,bgL)+.05)>=3.0,name+" stage back contrast");
            }
        }
        for(boolean light:new boolean[]{false,true})for(int ui=0;ui<5;ui++)for(int stage=0;stage<5;stage++)for(int font=0;font<5;font++){
            ThemePalette app=ThemePalette.of(light,ui);String label=light+"/"+ui+"/"+stage+"/"+font;
            int[] swatches=ThemePalette.samples(font,true),ends=ThemePalette.samples(font,false);
            check(swatches.length==4&&ends.length==2&&ends[0]==swatches[0]&&ends[1]==swatches[3],label+" swatches");
            ThemePalette.StageColors sc=ThemePalette.stageColors(light,stage,font);
            int fg=ThemePalette.fontColor(light,font);
            check(sc.background==ThemePalette.samples(stage,true)[light?3:0]&&sc.foreground==fg,label+" independent choices");
            for(int surface:new int[]{app.background,app.panel,app.dialogBackground,app.editorMenu})readable(fg,surface,label+" UI font");
            for(int surface:new int[]{app.primary,app.secondaryButton,app.selectedTab,app.unselectedTab})readable(ThemePalette.readableText(surface,light,font),surface,label+" button");
            readable(sc.foreground,sc.background,label+" stage");readable(sc.muted,sc.background,label+" stage muted");readable(sc.note,sc.background,label+" stage note");
            check(ThemePalette.contrast(sc.back,sc.background)>=3,label+" back");
        }
        check(ThemePalette.of(false,ThemePalette.DAWN).panel==0xff542d36,"dawn approved rose panel");
        System.out.println("ThemePaletteTest: "+count+" checks passed");
    }
}
