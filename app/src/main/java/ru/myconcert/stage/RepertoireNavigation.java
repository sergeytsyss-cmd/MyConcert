package ru.myconcert.stage;
import java.util.*;
final class RepertoireNavigation {
    static int index(List<String> ids,String selected){return ids.indexOf(selected);}
    static int step(int count,int current,int direction){
        if(count<=0)return -1;
        return Math.max(0,Math.min(count-1,Math.max(0,Math.min(count-1,current))+Integer.signum(direction)));
    }
}
