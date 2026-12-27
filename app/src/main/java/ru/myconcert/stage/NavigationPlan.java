package ru.myconcert.stage;
final class NavigationPlan {
    static String repertoireLabel(int n){return "Песни ("+n+")";}
    static String concertsLabel(int n){return "Концерты ("+n+")";}
    static String songCount(int n){
        int last=n%10, lastTwo=n%100;
        String word=lastTwo>=11&&lastTwo<=14?"песен":last==1?"песня":last>=2&&last<=4?"песни":"песен";
        return n+" "+word;
    }
    static String sectionName(int index){
        String[] ordinal={"Первое","Второе","Третье","Четвёртое","Пятое"};
        return ordinal[index]+" отделение";
    }
    static String sectionLabel(int index,int songs){return sectionName(index)+" ("+songCount(songs)+")";}
    static String startLabel(int count,int section){
        if(count==1)return "Начать концерт";
        String[] ordinal={"первого","второго","третьего","четвёртого","пятого"};
        return "Начать "+(section==1?"со ":"с ")+ordinal[section]+" отделения";
    }
    static int clampScroll(int position,int contentHeight,int viewportHeight){return Math.max(0,Math.min(position,Math.max(0,contentHeight-viewportHeight)));}
    static String stageReturn(String page){return "repertoire".equals(page)||"programs".equals(page)||"program".equals(page)?page:"program";}
    static String back(String page,String returnPage){
        if("stage".equals(page))return stageReturn(returnPage);
        if("program".equals(page))return "programs";
        if("programs".equals(page))return "repertoire";
        return null;
    }
}
