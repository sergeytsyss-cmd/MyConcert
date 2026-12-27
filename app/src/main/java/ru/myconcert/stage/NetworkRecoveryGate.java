package ru.myconcert.stage;

/** State changes only; no periodic timer and no extra request on registration. */
final class NetworkRecoveryGate {
    static final int OFFLINE=0, INTERNET_CAPABLE=1, VALIDATED=2;
    private int previous;
    private boolean pending;
    NetworkRecoveryGate(int initial){previous=initial;}
    boolean observe(int state){
        boolean changed=state!=previous;
        if(state==OFFLINE)pending=false;
        else if(changed&&(previous==OFFLINE||state==VALIDATED))pending=true;
        previous=state;
        return changed&&pending;
    }
    boolean take(){boolean fire=pending&&previous!=OFFLINE;pending=false;return fire;}
    boolean pending(){return pending;}
}
