package ru.myconcert.stage;
/** Five app color families, each with a light/dark scheme. BLUE is the exact original palette. */
final class ThemePalette {
    static final int BUTTON_PRIMARY=0xff91b9c9, BUTTON_PRIMARY_TEXT=0xff0d1b20,
        BUTTON_SECONDARY=0xff1d2429, BUTTON_SECONDARY_TEXT=0xfff0f3f4,
        BUTTON_SECONDARY_MUTED=0xffa4adb3, BUTTON_BORDER=0xff303a40;
    static final int BLUE=0, COFFEE=1, OLIVE=2, MONO=3, DAWN=4;
    static final String[] LABELS={"Морская","Кофейная","Оливковая","Серая","Коралловая"};
    final int family;final boolean light;
    final int primary,primaryText,dialogBackground,editorMenu,editorNote;
    final int background,panel,border,foreground,muted,drag;
    final int radioChecked,radioUnchecked;
    final int secondaryButton,secondaryText,secondaryBorder,selectedTab,selectedTabText,selectedTabBorder,unselectedTab,unselectedTabText,unselectedTabBorder;
    private ThemePalette(boolean light){
        this.light=light;family=BLUE;
        primary=BUTTON_PRIMARY;primaryText=BUTTON_PRIMARY_TEXT;
        dialogBackground=light?0xfffafafa:0xff424242;
        editorMenu=light?0xfff3f3f3:0xff404040;
        editorNote=light?0xff386e84:0xff9bc4d5;
        radioChecked=light?0xff32677c:0xff9ed4e8;
        radioUnchecked=light?0xff646b70:0xffa4adb3;
        background=light?0xffffffff:0xff080909;
        foreground=light?0xff151515:0xfff7f7f7;
        muted=light?0xff626262:0xffa4adb3;
        panel=light?0xfff3f3f3:0xff1d2429;
        border=light?0xffd0d0d0:0xff303a40;
        drag=light?0xffd7e8ef:0xff304852;
        secondaryButton=light?0xfff3f3f3:BUTTON_SECONDARY;
        secondaryText=light?0xff151515:BUTTON_SECONDARY_TEXT;
        secondaryBorder=light?0xffd0d0d0:BUTTON_BORDER;
        selectedTab=light?0xffe1e4e6:BUTTON_PRIMARY;
        selectedTabText=light?0xff151515:BUTTON_PRIMARY_TEXT;
        selectedTabBorder=light?0xffa4aaae:BUTTON_PRIMARY;
        unselectedTab=light?0xffffffff:BUTTON_SECONDARY;
        unselectedTabText=light?0xff626262:BUTTON_SECONDARY_MUTED;
        unselectedTabBorder=light?0xffd0d0d0:BUTTON_SECONDARY;
    }
    private ThemePalette(boolean light,int family){
        this.light=light;this.family=family;
        int[] c;
        switch(family){
            case COFFEE:c=light?new int[]{0xfffcf8f3,0xfff4ece3,0xffcdbba8,0xff251c17,0xff69584a,0xffead9c6,0xffd5c2ac,0xff271b13,0xfffcf8f3,0xfff4ece3,0xff79543c,0xff79543c,0xffe8d9ca,0xffad907b}:
                new int[]{0xff201a17,0xff40332b,0xff655044,0xfff7f3ee,0xffd0bead,0xff5a4537,0xffd5c2ac,0xff271b13,0xff483a31,0xff3a2d25,0xffe2c59d,0xffe2c59d,0xffd5c2ac,0xffd5c2ac};break;
            case OLIVE:c=light?new int[]{0xfff9faf5,0xfff0f2e9,0xffbcc5ac,0xff20261b,0xff545e49,0xffdce3d0,0xffcdd4be,0xff202719,0xfff9faf5,0xfff0f2e9,0xff53633e,0xff53633e,0xffdde4d2,0xff95a184}:
                new int[]{0xff1b2018,0xff30382a,0xff515f43,0xfff4f7ef,0xffc0c9b2,0xff45513a,0xffcdd4be,0xff202719,0xff3c4433,0xff343d2f,0xffcddab0,0xffcddab0,0xffcdd4be,0xffcdd4be};break;
            case MONO:c=light?new int[]{0xffffffff,0xfff3f3f3,0xffd0d0d0,0xff151515,0xff626262,0xffdddddd,0xffcccccc,0xff141414,0xfffafafa,0xfff3f3f3,0xff555555,0xff444444,0xffe1e1e1,0xffaaaaaa}:
                new int[]{0xff101010,0xff282828,0xff505050,0xfff7f7f7,0xffbebebe,0xff404040,0xffcccccc,0xff141414,0xff424242,0xff404040,0xffe0e0e0,0xffe0e0e0,0xffcccccc,0xffcccccc};break;
            case DAWN:c=light?new int[]{0xfffff8f4,0xfffff2e8,0xffe6b1a6,0xff352327,0xff805956,0xfff2d2c9,0xfff2bfb3,0xff391d22,0xfffff8f4,0xfffbe9e1,0xff9f514a,0xff9f514a,0xfff2cec5,0xffc57269}:
                new int[]{0xff24191b,0xff542d36,0xff815059,0xfffff3ee,0xffe1b9b7,0xff70434a,0xfff2bfb3,0xff391d22,0xff56363d,0xff492e34,0xfff2bfb3,0xfff2bfb3,0xfff2bfb3,0xfff2bfb3};break;
            default:throw new AssertionError("Unknown palette");
        }
        background=c[0];
        panel=c[1];
        border=c[2];
        foreground=c[3];
        muted=c[4];
        drag=c[5];
        primary=c[6];
        primaryText=c[7];
        dialogBackground=c[8];
        editorMenu=c[9];
        editorNote=c[10];
        radioChecked=c[11];
        selectedTab=c[12];
        selectedTabBorder=c[13];
        radioUnchecked=muted;
        secondaryButton=panel;secondaryText=foreground;secondaryBorder=border;
        selectedTabText=light?foreground:primaryText;
        unselectedTab=light?background:panel;unselectedTabText=muted;unselectedTabBorder=light?border:panel;
    }
    /** The five approved swatches are shown unchanged in the color picker. */
    private static final int[][] PALETTES={
        {0xff18232b,0xff344957,0xffd0dce4,0xfff1f4f6},
        {0xff40332b,0xff78604f,0xffd5c2ac,0xfff4ece3},
        {0xff30382a,0xff687658,0xffcdd4be,0xfff0f2e9},
        {0xff141414,0xff505050,0xffcccccc,0xfff7f7f7},
        {0xff542d36,0xffc57269,0xfff2bfb3,0xfffff2e8}
    };
    static int[] samples(int family,boolean full){int[] colors=PALETTES[normalize(family)];return full?colors.clone():new int[]{colors[0],colors[3]};}
    static int fontColor(boolean light,int fontFamily){return PALETTES[normalize(fontFamily)][light?0:3];}
    private static double channel(int x){double c=x/255d;return c<=.04045?c/12.92:Math.pow((c+.055)/1.055,2.4);}
    private static double luminance(int c){return .2126*channel((c>>>16)&255)+.7152*channel((c>>>8)&255)+.0722*channel(c&255);}
    static double contrast(int a,int b){double x=luminance(a),y=luminance(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
    static int readableText(int background,boolean light,int fontFamily){
        int requested=fontColor(light,fontFamily),other=fontColor(!light,fontFamily);
        if(contrast(requested,background)>=4.5)return requested;
        if(contrast(other,background)>=4.5)return other;
        return contrast(0xff000000,background)>=contrast(0xffffffff,background)?0xff000000:0xffffffff;
    }
    private static int mix(int a,int b,double weight){
        int r=(int)Math.round(((a>>>16)&255)*(1-weight)+((b>>>16)&255)*weight);
        int g=(int)Math.round(((a>>>8)&255)*(1-weight)+((b>>>8)&255)*weight);
        int c=(int)Math.round((a&255)*(1-weight)+(b&255)*weight);
        return 0xff000000|(r<<16)|(g<<8)|c;
    }
    static int subdued(int background,int foreground,double weight,double min){
        for(double w=weight;w<1;w+=.025){int c=mix(background,foreground,w);if(contrast(c,background)>=min)return c;}
        return foreground;
    }
    /** Stage background and global font now have separate, independently chosen families. */
    static final class StageColors {
        final int background,foreground,muted,back,note;
        StageColors(boolean light,int backgroundFamily,int fontFamily){
            background=PALETTES[normalize(backgroundFamily)][light?3:0];
            foreground=fontColor(light,fontFamily);
            muted=subdued(background,foreground,.82,4.5);back=subdued(background,foreground,.62,3);note=foreground;
        }
    }
    static StageColors stageColors(boolean light,int family){return stageColors(light,family,family);}
    static StageColors stageColors(boolean light,int backgroundFamily,int fontFamily){return new StageColors(light,backgroundFamily,fontFamily);}
    static String fontStyle(boolean light,int family){return "FontPalette"+normalize(family)+(light?"Light":"Dark");}
    static int normalize(int value){return value>=BLUE&&value<=DAWN?value:BLUE;}
    static ThemePalette of(boolean light){return new ThemePalette(light);}
    static ThemePalette of(boolean light,int value){int f=normalize(value);return f==BLUE?of(light):new ThemePalette(light,f);}
    private String suffix(){switch(family){case COFFEE:return "Coffee";case OLIVE:return "Olive";case MONO:return "Mono";case DAWN:return "Dawn";default:return "";}}
    String appStyle(){return family==BLUE?(light?"AppThemeLight":"AppTheme"):"AppTheme"+suffix()+(light?"Light":"Dark");}
    String editorStyle(){return "EditorDialog"+suffix()+(light?"Light":"Dark");}
}
