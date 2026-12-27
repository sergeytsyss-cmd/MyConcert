package ru.myconcert.stage;
/** A successful full exchange, not merely a JSON upload, clears the pending local revision. */
final class ExitSyncPlan {
    static boolean needed(String localHash,boolean empty,String baseHash,String completedHash,boolean legacySuccess){
        if(localHash.equals(completedHash)&&!completedHash.isEmpty())return false;
        if(!completedHash.isEmpty())return true;
        if(baseHash.isEmpty())return !empty;
        return !legacySuccess||!localHash.equals(baseHash);
    }
    static boolean retryHttp(int status){return status==408||status==429||status>=500;}
}
