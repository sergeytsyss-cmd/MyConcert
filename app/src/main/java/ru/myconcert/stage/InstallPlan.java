package ru.myconcert.stage;
/** Without a marker, migrate installed versions only when Android reports an update.
 * On uncertain/invalid package metadata preserve local data. */
final class InstallPlan {
    static boolean fresh(long first,long updated,long marker) {
        if(first<=0||updated<first)return false;
        if(marker>0)return marker!=first;
        return first==updated;
    }
}
