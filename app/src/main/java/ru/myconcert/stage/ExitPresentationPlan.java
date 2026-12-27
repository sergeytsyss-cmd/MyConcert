package ru.myconcert.stage;
/** Closing is controlled by confirmed cloud state, not by an animation or a modal dialog. */
final class ExitPresentationPlan {
    enum Next { WAIT, COMPLETE, RETRY_SAFE, CLOSE_LOCAL }
    static Next next(boolean online,boolean active,boolean confirmed,boolean waitingForSafeApply,boolean decision,boolean canRetry){
        if(!online)return Next.CLOSE_LOCAL;
        if(active)return Next.WAIT;
        if(confirmed)return Next.COMPLETE;
        if(waitingForSafeApply&&!decision&&canRetry)return Next.RETRY_SAFE;
        return Next.CLOSE_LOCAL;
    }
}
