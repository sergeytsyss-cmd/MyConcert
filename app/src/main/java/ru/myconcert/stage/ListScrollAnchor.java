package ru.myconcert.stage;
import java.util.*;
/** Restore a surviving visible row rather than just an obsolete pixel offset. */
final class ListScrollAnchor {
    final int oldY,first,relativeTop;
    final ArrayList<String> keys;
    private ListScrollAnchor(int y,int i,int top,List<String> keys){oldY=y;first=i;relativeTop=top;this.keys=new ArrayList<>(keys);}
    static ListScrollAnchor capture(int y,List<String> keys,List<Integer> tops,List<Integer> bottoms){
        int i=0;while(i<keys.size()&&bottoms.get(i)<=y)i++;
        if(i==keys.size())i=keys.isEmpty()?-1:keys.size()-1;
        return new ListScrollAnchor(y,i,i<0?0:tops.get(i)-y,keys);
    }
    int target(List<String> newKeys,List<Integer> newTops,int contentHeight,int viewportHeight){
        if(oldY==0)return 0;
        if(first>=0){
            for(int i=first;i<keys.size();i++){int j=newKeys.indexOf(keys.get(i));if(j>=0)return NavigationPlan.clampScroll(newTops.get(j)-relativeTop,contentHeight,viewportHeight);}
            for(int i=first-1;i>=0;i--){int j=newKeys.indexOf(keys.get(i));if(j>=0)return NavigationPlan.clampScroll(newTops.get(j)-relativeTop,contentHeight,viewportHeight);}
        }
        return NavigationPlan.clampScroll(oldY,contentHeight,viewportHeight);
    }
}
