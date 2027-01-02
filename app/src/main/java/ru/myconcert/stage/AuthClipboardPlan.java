package ru.myconcert.stage;
/** A conservative filter for optional clipboard autofill, never for manual input or token exchange. */
final class AuthClipboardPlan {
    static String candidate(CharSequence raw){
        if(raw==null||raw.length()>1024)return null;
        String s=raw.toString().trim();if(s.length()<4||s.length()>512)return null;
        boolean meaningful=false,digit=false;
        for(int i=0;i<s.length();i++){
            char c=s.charAt(i);boolean number=c>='0'&&c<='9',letter=c>='a'&&c<='z'||c>='A'&&c<='Z';
            if(!number&&!letter&&"._~+/-".indexOf(c)<0)return null;
            meaningful|=number||letter;digit|=number;
        }
        // Short everyday words are not guessed to be authorization codes.
        return meaningful&&(digit||s.length()>=16)?s:null;
    }
    static long signature(String code){return code==null?Long.MIN_VALUE:((long)code.hashCode()<<32)|(code.length()&0xffffffffL);}
    static boolean acceptAutomatic(boolean returned,boolean empty,long previous,String candidate){
        return returned&&empty&&candidate!=null&&signature(candidate)!=previous;
    }
}
