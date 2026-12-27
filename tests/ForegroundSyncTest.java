package ru.myconcert.stage;
public class ForegroundSyncTest {
    static int n;
    static void ok(boolean b){if(!b)throw new AssertionError("case "+n);n++;}
    public static void main(String[] args){
        SyncRequestGate g=new SyncRequestGate();
        long launch=g.enqueue(),focus=g.enqueue();
        ok(g.queued());ok(!g.begin(launch));ok(g.begin(focus));ok(!g.queued());
        long during=g.enqueue();ok(g.queued());ok(g.begin(during));ok(!g.queued());
        long stale=g.enqueue();g.cancel();ok(!g.begin(stale));ok(!g.queued());
        ok(!ExitSyncPlan.needed("a",false,"a","a",true));
        ok(ExitSyncPlan.needed("b",false,"a","a",true));
        ok(ExitSyncPlan.needed("b",false,"b","a",true)); // metadata ACK is not full exchange
        ok(!ExitSyncPlan.needed("a",false,"a","",true)); // old release already synced
        ok(ExitSyncPlan.needed("a",false,"a","",false));
        ok(!ExitSyncPlan.needed("a",true,"","",false));
        ok(ExitSyncPlan.needed("a",false,"","",false));
        ok(ExitSyncPlan.retryHttp(429)&&ExitSyncPlan.retryHttp(500)&&ExitSyncPlan.retryHttp(408));
        ok(!ExitSyncPlan.retryHttp(401)&&!ExitSyncPlan.retryHttp(403)&&!ExitSyncPlan.retryHttp(404));
        ok("repertoire".equals(NavigationPlan.back("stage","repertoire")));
        ok("programs".equals(NavigationPlan.back("stage","programs")));
        ok("program".equals(NavigationPlan.back("stage","program")));
        ok("programs".equals(NavigationPlan.back("program","repertoire")));
        ok("repertoire".equals(NavigationPlan.back("programs","program")));
        ok(NavigationPlan.back("repertoire","program")==null);
        ok(NavigationPlan.clampScroll(600,1800,500)==600);
        ok(NavigationPlan.clampScroll(1300,1740,500)==1240);
        ok(NavigationPlan.clampScroll(400,200,500)==0);
        ok(NavigationPlan.clampScroll(0,1800,500)==0);
        ok(NavigationPlan.clampScroll(-15,1800,500)==0);
        ok("yandex".equals(CloudUiPlan.provider(0)));
        ok("dropbox".equals(CloudUiPlan.provider(1)));
        ok(CloudUiPlan.supported("yandex")&&CloudUiPlan.supported("dropbox"));
        ok(!CloudUiPlan.supported("saf")&&!CloudUiPlan.supported(""));
        try{CloudUiPlan.provider(2);throw new AssertionError("Unexpected provider");}catch(IllegalArgumentException expected){n++;}
        ok(CloudUiPlan.initialComplete(false,false,"Синхронизировано 24.12.2026 15:00"));
        ok(!CloudUiPlan.initialComplete(true,false,"Синхронизировано 24.12.2026 15:00"));
        ok(!CloudUiPlan.initialComplete(false,true,"Ошибка HTTP 500"));
        ok(!CloudUiPlan.initialComplete(false,false,"Ошибка HTTP 500"));
        ok(CloudUiPlan.initialSearch(true,false)&&!CloudUiPlan.initialProgress(true,false));
        ok(!CloudUiPlan.initialSearch(true,true)&&CloudUiPlan.initialProgress(true,true));
        ok(!CloudUiPlan.initialSearch(false,false)&&!CloudUiPlan.initialProgress(false,true));
        ok(!CloudUiPlan.showCrossing(true,false,true)&&CloudUiPlan.showCrossing(true,true,true));
        ok(!CloudUiPlan.showCrossing(true,true,false)&&CloudUiPlan.showCrossing(false,false,true));
        ok(!CloudUiPlan.showCrossing(false,false,false));
        for(int mask=0;mask<8;mask++){boolean airplane=(mask&1)!=0,internet=(mask&2)!=0,validated=(mask&4)!=0;ok(OfflinePolicy.allowsCloud(internet,validated)==((mask&6)==6));}
        ok(ExitPresentationPlan.next(true,true,false,false,false,false)==ExitPresentationPlan.Next.WAIT);
        ok(ExitPresentationPlan.next(true,false,true,false,false,false)==ExitPresentationPlan.Next.COMPLETE);
        ok(ExitPresentationPlan.next(false,true,false,false,false,false)==ExitPresentationPlan.Next.CLOSE_LOCAL);
        ok(ExitPresentationPlan.next(true,false,false,true,false,true)==ExitPresentationPlan.Next.RETRY_SAFE);
        ok(ExitPresentationPlan.next(true,false,false,true,false,false)==ExitPresentationPlan.Next.CLOSE_LOCAL);
        ok(ExitPresentationPlan.next(true,false,false,true,true,true)==ExitPresentationPlan.Next.CLOSE_LOCAL);
        ok(ExitPresentationPlan.next(true,false,false,false,false,true)==ExitPresentationPlan.Next.CLOSE_LOCAL);


        ok("Песни (47)".equals(NavigationPlan.repertoireLabel(47)));
        ok("Песни (0)".equals(NavigationPlan.repertoireLabel(0)));
        ok("Песни (1)".equals(NavigationPlan.repertoireLabel(1)));
        ok("Песни (1000)".equals(NavigationPlan.repertoireLabel(1000)));
        ok("Концерты (1)".equals(NavigationPlan.concertsLabel(1)));
        ok("Концерты (0)".equals(NavigationPlan.concertsLabel(0)));
        ok("Концерты (5)".equals(NavigationPlan.concertsLabel(5)));
        ThemePalette dark=ThemePalette.of(false), light=ThemePalette.of(true);
        ok(dark.background==0xff080909&&dark.foreground==0xfff7f7f7);
        ok(light.background==0xffffffff&&light.foreground==0xff151515);
        ok(light.panel!=dark.panel&&light.border!=dark.border&&light.muted!=dark.muted);
        ok(ThemePalette.BUTTON_PRIMARY==0xff91b9c9&&ThemePalette.BUTTON_PRIMARY_TEXT==0xff0d1b20);
        ok(ThemePalette.BUTTON_SECONDARY==0xff1d2429&&ThemePalette.BUTTON_SECONDARY_TEXT==0xfff0f3f4);
        ok(ThemePalette.BUTTON_SECONDARY_MUTED==0xffa4adb3&&ThemePalette.BUTTON_BORDER==0xff303a40);
        ok(dark.selectedTab==ThemePalette.BUTTON_PRIMARY&&dark.selectedTabText==ThemePalette.BUTTON_PRIMARY_TEXT);
        ok(dark.unselectedTab==ThemePalette.BUTTON_SECONDARY&&dark.unselectedTabText==ThemePalette.BUTTON_SECONDARY_MUTED);
        ok(dark.secondaryButton==ThemePalette.BUTTON_SECONDARY&&dark.secondaryText==ThemePalette.BUTTON_SECONDARY_TEXT&&dark.secondaryBorder==ThemePalette.BUTTON_BORDER);
        ok(light.selectedTab==0xffe1e4e6&&light.selectedTabText==0xff151515&&light.selectedTabBorder==0xffa4aaae);
        ok(light.unselectedTab==0xffffffff&&light.unselectedTabText==0xff626262&&light.unselectedTabBorder==0xffd0d0d0);
        ok(light.secondaryButton==0xfff3f3f3&&light.secondaryText==0xff151515&&light.secondaryBorder==0xffd0d0d0);
        System.out.println("ForegroundSyncTest: "+n+" cases passed");
    }
}
