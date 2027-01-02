package ru.myconcert.stage;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Display only: a single authored lyric line, shortened at whole-word boundaries. */
final class SongPreviewPlan {
    interface Width {float measure(String text);}
    private static final Set<String> DANGLING=new HashSet<>(Arrays.asList(
        "а","и","но","или","либо","да","зато","однако","что","чтоб","чтобы","если","хотя","будто","словно","когда","как",
        "в","во","на","с","со","к","ко","о","об","обо","у","из","изо","от","ото","до","за","по","под","подо","над","перед","передо","при","для","без","безо","через","сквозь","между","около","вокруг","вдоль","вне","внутри","вместо","после","кроме","среди","против","насчет","насчёт","вследствие","благодаря","ввиду","из-за","из-под"
    ));
    private static boolean lineBreak(char c){return c=='\n'||c=='\r'||c=='\u0085'||c=='\u2028'||c=='\u2029'||c=='\u000b'||c=='\f';}
    private static boolean space(char c){return Character.isWhitespace(c)||Character.isSpaceChar(c);}
    /** Ignore empty leading lines and preview-only whitespace; never concatenate lyric lines. */
    static String firstLine(String source){
        if(source==null||source.isEmpty())return "";
        StringBuilder out=new StringBuilder();boolean pending=false;
        for(int i=0;i<source.length();i++){
            char c=source.charAt(i);
            if(lineBreak(c)){if(out.length()>0)break;pending=false;continue;}
            if(c=='\ufeff'&&i==0)continue;
            if(space(c)){if(out.length()>0)pending=true;continue;}
            if(pending){out.append(' ');pending=false;}
            out.append(c);
        }
        return trimTail(out.toString());
    }
    /** Display-only trailing whitespace and Unicode punctuation, never interior punctuation. */
    private static String trimTail(String text){
        int end=text.length();
        while(end>0){
            int cp=text.codePointBefore(end);
            int type=Character.getType(cp);
            if(!(Character.isWhitespace(cp)||Character.isSpaceChar(cp)
                ||type==Character.CONNECTOR_PUNCTUATION||type==Character.DASH_PUNCTUATION
                ||type==Character.START_PUNCTUATION||type==Character.END_PUNCTUATION
                ||type==Character.INITIAL_QUOTE_PUNCTUATION||type==Character.FINAL_QUOTE_PUNCTUATION
                ||type==Character.OTHER_PUNCTUATION))break;
            end-=Character.charCount(cp);
        }
        return text.substring(0,end);
    }
    private static boolean dangling(String token){
        int a=0,b=token.length();
        while(a<b&&!Character.isLetterOrDigit(token.codePointAt(a)))a+=Character.charCount(token.codePointAt(a));
        while(b>a&&!Character.isLetterOrDigit(token.codePointBefore(b)))b-=Character.charCount(token.codePointBefore(b));
        return a==b||DANGLING.contains(token.substring(a,b).toLowerCase(Locale.ROOT));
    }
    static String fit(String line,float available,Width width){
        line=trimTail(line);
        if(line.isEmpty()||available<=0)return "";
        // Keep the entire first line if it fits after removing ending punctuation.
        if(width.measure(line)<=available)return line;
        int last=0;
        for(int i=0;i<=line.length();i++)if(i==line.length()||line.charAt(i)==' '){
            if(width.measure(trimTail(line.substring(0,i)))>available)break;
            last=i;
        }
        // Remove only dangling prepositions/conjunctions made incomplete by shortening.
        while(last>0){
            int start=line.lastIndexOf(' ',last-1)+1;
            if(!dangling(line.substring(start,last)))return trimTail(line.substring(0,last));
            last=Math.max(0,start-1);
        }
        return "";
    }
}
