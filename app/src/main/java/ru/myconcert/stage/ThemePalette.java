package ru.myconcert.stage;
/** Global two-tone UI. Primary action accent stays constant; secondary controls follow the theme. */
final class ThemePalette {
    static final int BUTTON_PRIMARY=0xff91b9c9, BUTTON_PRIMARY_TEXT=0xff0d1b20,
        BUTTON_SECONDARY=0xff1d2429, BUTTON_SECONDARY_TEXT=0xfff0f3f4,
        BUTTON_SECONDARY_MUTED=0xffa4adb3, BUTTON_BORDER=0xff303a40;
    final int background,panel,border,foreground,muted,drag;
    final int radioChecked,radioUnchecked;
    final int secondaryButton,secondaryText,secondaryBorder,selectedTab,selectedTabText,selectedTabBorder,unselectedTab,unselectedTabText,unselectedTabBorder;
    private ThemePalette(boolean light){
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
    static ThemePalette of(boolean light){return new ThemePalette(light);}
}
