package ru.myconcert.stage;
/** UI-only batch state. No animation transition can trigger or delay a network operation. */
final class SyncVisualPlan {
    enum Phase { IDLE, PREPARING, EXCHANGE, WAITING, COMPLETE, FAILED }
    static final class Snapshot {
        final long ticket; final boolean first,started,folderReady,manual,folderSearch; final Phase phase; final int percent;
        Snapshot(long ticket,boolean first,boolean started,boolean folderReady,boolean manual,boolean folderSearch,Phase phase,int percent){
            this.ticket=ticket;this.first=first;this.started=started;this.folderReady=folderReady;this.manual=manual;this.folderSearch=folderSearch;this.phase=phase;this.percent=percent;
        }
        boolean searchingFolder(){return folderSearch&&!folderReady;}
    }
    private long ticket;
    private Phase phase=Phase.IDLE;
    private boolean first,started,folderReady,manual,folderSearch;
    private int percent;
    synchronized void prepare(boolean initial){prepare(initial,false);}
    synchronized void prepare(boolean initial,boolean manual){ticket++;first=initial;started=false;folderReady=false;folderSearch=initial;this.manual=manual;percent=0;phase=Phase.PREPARING;}
    synchronized void markFolderSearch(){if(!folderReady&&(phase==Phase.PREPARING||phase==Phase.EXCHANGE))folderSearch=true;}
    synchronized void markManual(){if(phase!=Phase.IDLE)manual=true;}
    synchronized boolean folderReady(){
        if(folderReady||phase!=Phase.PREPARING&&phase!=Phase.EXCHANGE)return false;
        folderReady=true;return true;
    }
    synchronized boolean ensurePrepared(boolean initial){
        if(phase==Phase.PREPARING||phase==Phase.EXCHANGE)return false;
        prepare(initial);return true;
    }
    synchronized void advance(int value){
        if(phase!=Phase.PREPARING&&phase!=Phase.EXCHANGE||!folderReady)return;
        percent=Math.max(percent,Math.min(99,Math.max(0,value)));
        // Successful project metadata preparation proves the exchange has begun.
        if(percent>=22){started=true;phase=Phase.EXCHANGE;}
    }
    synchronized void finish(long expected,boolean success,boolean waiting){
        if(expected!=ticket)return;
        if(phase!=Phase.PREPARING&&phase!=Phase.EXCHANGE)return;
        if(success){folderReady=true;started=true;percent=100;phase=Phase.COMPLETE;}
        else phase=waiting?Phase.WAITING:Phase.FAILED;
    }
    synchronized void reset(){ticket++;phase=Phase.IDLE;first=false;started=false;folderReady=false;manual=false;folderSearch=false;percent=0;}
    synchronized Snapshot snapshot(){return new Snapshot(ticket,first,started,folderReady,manual,folderSearch,phase,percent);}
}
