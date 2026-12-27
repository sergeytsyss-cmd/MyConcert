package ru.myconcert.stage;
import java.util.List;
final class ListOrder {
    static <T> boolean move(List<T> list,int from,int to){
        if(from==to||from<0||to<0||from>=list.size()||to>=list.size())return false;
        list.add(to,list.remove(from));return true;
    }
}
