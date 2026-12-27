package ru.myconcert.stage;
public final class SyncVisualPlanTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        SyncVisualPlan p=new SyncVisualPlan();
        p.prepare(true);long first=p.snapshot().ticket;
        check(p.snapshot().searchingFolder()&&p.snapshot().first&&p.snapshot().phase==SyncVisualPlan.Phase.PREPARING&&!p.snapshot().started);
        p.advance(2);check(!p.snapshot().folderReady&&p.snapshot().percent==0&&!p.snapshot().started);
        p.advance(22);check(!p.snapshot().started&&p.snapshot().percent==0);
        check(p.folderReady()&&p.snapshot().folderReady&&!p.snapshot().searchingFolder()&&p.snapshot().percent==0);
        check(!p.folderReady());
        p.advance(12);check(!p.snapshot().started);
        p.advance(22);check(p.snapshot().started&&p.snapshot().phase==SyncVisualPlan.Phase.EXCHANGE);
        p.advance(8);check(p.snapshot().percent==22);
        p.advance(100);check(p.snapshot().percent==99);
        p.finish(first,true,false);check(p.snapshot().phase==SyncVisualPlan.Phase.COMPLETE&&p.snapshot().percent==100&&p.snapshot().first);
        p.prepare(false);long second=p.snapshot().ticket;check(!p.snapshot().manual&&!p.snapshot().searchingFolder()&&!p.snapshot().folderReady);p.markManual();check(p.snapshot().manual&&p.snapshot().ticket==second);
        p.finish(first,true,false);check(p.snapshot().phase==SyncVisualPlan.Phase.PREPARING&&!p.snapshot().first);
        p.finish(second,false,false);check(p.snapshot().phase==SyncVisualPlan.Phase.FAILED&&!p.snapshot().started);
        check(p.ensurePrepared(false));long third=p.snapshot().ticket;
        p.folderReady();p.advance(52);p.finish(third,false,true);check(p.snapshot().phase==SyncVisualPlan.Phase.WAITING&&p.snapshot().percent==52);
        check(p.ensurePrepared(false));p.folderReady();p.advance(22);check(!p.ensurePrepared(false)&&!p.snapshot().manual);
        p.prepare(false,true);check(p.snapshot().manual);long cancelled=p.snapshot().ticket;p.reset();p.finish(cancelled,true,false);check(p.snapshot().phase==SyncVisualPlan.Phase.IDLE&&!p.snapshot().manual&&!p.snapshot().folderReady);
        p.prepare(false);check(!p.snapshot().searchingFolder());
        p.markFolderSearch();check(p.snapshot().searchingFolder()&&!p.snapshot().first);
        check(CloudUiPlan.showSearch(true,true,false)&&!CloudUiPlan.showSearch(true,false,false)&&!CloudUiPlan.showSearch(true,true,true)&&!CloudUiPlan.showSearch(false,true,false));
        check(!CloudUiPlan.showExchange(false,false,true,false)&&CloudUiPlan.showExchange(false,false,false,false));
        check(CloudUiPlan.showExchange(false,false,true,true)&&!CloudUiPlan.showExchange(true,false,false,false)&&CloudUiPlan.showExchange(true,true,false,false));
        check(p.folderReady()&&!p.snapshot().searchingFolder());
        p.markFolderSearch();check(!p.snapshot().searchingFolder());
        check(CloudUiPlan.changedFolder("s","/old","s","/new")&&!CloudUiPlan.changedFolder("s","/old","s","/old")&&!CloudUiPlan.changedFolder("","","s","/new"));
        check(ThemePalette.of(true).radioChecked==0xff32677c&&ThemePalette.of(true).radioUnchecked==0xff646b70);
        check(ThemePalette.of(false).radioChecked!=ThemePalette.of(false).radioUnchecked);
        System.out.println("SyncVisualPlanTest OK");
    }
}
