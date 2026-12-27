package ru.myconcert.stage;
/** Stable identifiers independent of display names and Android font availability. */
final class StageFontPlan {
    static final String DEFAULT="roboto";
    static final String[] IDS={DEFAULT,"liberation-sans","liberation-serif","liberation-mono"};
    static final String[] LABELS={"Roboto","Arial","Times New Roman","Courier New"};
    static String normalize(String id){for(String valid:IDS)if(valid.equals(id))return valid;return DEFAULT;}
    static int index(String id){String valid=normalize(id);for(int i=0;i<IDS.length;i++)if(IDS[i].equals(valid))return i;return 0;}
    static String asset(String id,boolean bold,boolean italic){
        String name;
        switch(normalize(id)){
            case "liberation-sans":name="LiberationSans";break;
            case "liberation-serif":name="LiberationSerif";break;
            case "liberation-mono":name="LiberationMono";break;
            default:return null;
        }
        String style=bold?(italic?"BoldItalic":"Bold"):(italic?"Italic":"Regular");
        return "fonts/"+name+"-"+style+".ttf";
    }
    static boolean isDefault(String id,boolean bold,boolean italic){return DEFAULT.equals(normalize(id))&&!bold&&!italic;}
}
