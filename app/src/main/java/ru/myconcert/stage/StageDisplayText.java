package ru.myconcert.stage;

/** Screen layout only: trailing unprinted whitespace is not a glyph and must not
 * determine the lyric block width. Keep authored text/indentation intact in storage. */
final class StageDisplayText {
    static String prepare(String original){
        String source=original.replace("\r\n","\n").replace('\r','\n');
        StringBuilder display=new StringBuilder(source.length());
        int start=0;
        for(int i=0;i<=source.length();i++){
            if(i<source.length()&&source.charAt(i)!='\n')continue;
            int end=i;
            while(end>start){
                char c=source.charAt(end-1);
                if(c!='\t'&&!Character.isSpaceChar(c))break;
                end--;
            }
            display.append(source,start,end);
            if(i<source.length())display.append('\n');
            start=i+1;
        }
        return display.toString();
    }
}
