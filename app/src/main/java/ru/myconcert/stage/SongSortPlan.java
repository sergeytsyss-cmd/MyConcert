package ru.myconcert.stage;

import java.util.*;

final class SongSortPlan {
    static final int ALPHABETICAL=0, NEWEST=1, FREE=2;
    static final String[] LABELS={"По алфавиту","По новизне","Свободный порядок"};
    static int normalize(int mode){return mode>=0&&mode<LABELS.length?mode:ALPHABETICAL;}
    static <T> ArrayList<T> ordered(List<T> source,int mode,Comparator<T> titleOrder){
        ArrayList<T> result=new ArrayList<>(source);
        switch(normalize(mode)){
            case NEWEST: Collections.reverse(result);break;
            case FREE: Collections.sort(result,titleOrder);break;
            default: Collections.sort(result,titleOrder);break;
        }
        return result;
    }
}
