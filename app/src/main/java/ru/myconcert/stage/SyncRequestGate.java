package ru.myconcert.stage;
/** Coalesces queued requests, never invalidates an already running pass. */
final class SyncRequestGate {
    private long generation=0;private boolean queued;
    synchronized long enqueue(){queued=true;return ++generation;}
    synchronized boolean begin(long ticket){if(ticket!=generation||!queued)return false;queued=false;return true;}
    synchronized void cancel(){generation++;queued=false;}
    synchronized boolean queued(){return queued;}
}
