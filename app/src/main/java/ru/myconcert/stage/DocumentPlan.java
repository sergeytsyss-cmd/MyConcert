package ru.myconcert.stage;
/** Three-way comparison; absence is distinct from an empty document. */
final class DocumentPlan {
    enum Action { SAME, LOCAL_EDIT, REMOTE_EDIT, LOCAL_MISSING, REMOTE_MISSING, BOTH_MISSING, CONFLICT }
    static Action decide(String base,String local,String remote){
        if(local==null&&remote==null)return Action.BOTH_MISSING;
        if(local==null)return Action.LOCAL_MISSING;
        if(remote==null)return Action.REMOTE_MISSING;
        if(local.equals(remote))return Action.SAME;
        if(local.equals(base))return Action.REMOTE_EDIT;
        if(remote.equals(base))return Action.LOCAL_EDIT;
        return Action.CONFLICT;
    }
}
