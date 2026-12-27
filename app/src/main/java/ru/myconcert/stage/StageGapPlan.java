package ru.myconcert.stage;
import java.util.*;
/** Only blank source lines between nonblank stanzas absorb spare vertical space. */
final class StageGapPlan {
    static int[] interiorBlankStarts(String text){
        ArrayList<Integer> starts=new ArrayList<>();ArrayList<Boolean> blank=new ArrayList<>();
        int start=0;
        for(int i=0;i<=text.length();i++)if(i==text.length()||text.charAt(i)=='\n'){
            boolean empty=true;for(int j=start;j<i;j++)if(!Character.isWhitespace(text.charAt(j))&&!Character.isSpaceChar(text.charAt(j))){empty=false;break;}
            starts.add(start);blank.add(empty);start=i+1;
        }
        int first=0,last=blank.size()-1;
        while(first<=last&&blank.get(first))first++;
        while(last>=first&&blank.get(last))last--;
        ArrayList<Integer> result=new ArrayList<>();
        for(int i=first+1;i<last;i++)if(blank.get(i))result.add(starts.get(i));
        int[] out=new int[result.size()];for(int i=0;i<out.length;i++)out[i]=result.get(i);return out;
    }
    static int[] distribute(int spare,int count){
        if(count<=0)return new int[0];spare=Math.max(0,spare);
        int[] result=new int[count];for(int i=0;i<count;i++)result[i]=(int)(((long)(i+1)*spare)/count-((long)i*spare)/count);
        return result;
    }
}
