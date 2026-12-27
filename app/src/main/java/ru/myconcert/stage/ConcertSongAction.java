package ru.myconcert.stage;

enum ConcertSongAction {
    EDIT("Редактировать текст"), SYNC("Синхронизировать"), REMOVE("Убрать из концерта"), MOVE("Перенести в другое отделение");
    final String label;
    ConcertSongAction(String label){this.label=label;}
    static ConcertSongAction[] forSections(int count){
        return count>1?new ConcertSongAction[]{EDIT,SYNC,REMOVE,MOVE}:new ConcertSongAction[]{EDIT,SYNC,REMOVE};
    }
}
