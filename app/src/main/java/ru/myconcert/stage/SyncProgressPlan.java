package ru.myconcert.stage;
/** Work-based progress: weighted verified phases, not guessed elapsed time. */
final class SyncProgressPlan {
    private int percent;
    synchronized void reset(){percent=0;}
    synchronized int get(){return percent;}
    synchronized boolean advance(int value){int next=Math.max(percent,Math.min(99,Math.max(0,value)));if(next==percent)return false;percent=next;return true;}
    synchronized void complete(){percent=100;}
    static int documents(int checked,int total){return 35+(total<=0?40:(int)(40L*Math.max(0,Math.min(total,checked))/total));}
}
