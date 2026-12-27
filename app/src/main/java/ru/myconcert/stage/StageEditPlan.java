package ru.myconcert.stage;
/** Compare three versions without converting a conflict into an automatic write. */
final class StageEditPlan {
    enum Action { WRITE, ACK, DEFER }
    static Action decide(String base,String local,String remote,String previousText,String currentText){
        if(base==null||local==null||remote==null)return Action.DEFER;
        if(!remote.equals(base))return remote.equals(local)?Action.ACK:Action.DEFER;
        if(!local.equals(base)||previousText==null||!previousText.equals(currentText))return Action.WRITE;
        return Action.ACK;
    }
}
