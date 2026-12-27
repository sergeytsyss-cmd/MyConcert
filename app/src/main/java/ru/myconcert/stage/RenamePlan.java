package ru.myconcert.stage;

import java.util.Locale;

/** Pure decisions for an in-place document rename and its interrupted recovery. */
final class RenamePlan {
    static String extension(String file){
        int dot=file.lastIndexOf('.');
        return dot<0?"":file.substring(dot);
    }
    static String target(String sanitizedTitle,String source){return sanitizedTitle+extension(source);}
    static boolean requested(String recordedTitle,String currentTitle){return recordedTitle!=null&&!recordedTitle.equals(currentTitle);}
    static boolean occupied(String source,String target,Iterable<String> names){
        for(String name:names)if(!name.equals(source)&&name.equalsIgnoreCase(target))return true;
        return false;
    }
    static boolean identity(String expected,String actual){return expected!=null&&!expected.isEmpty()&&expected.equals(actual);}
    static boolean confirmed(String original,String target,boolean sourceExists,boolean targetExists,String expectedRaw,String actualRaw,String expectedId,String actualId){
        return !original.equals(target)&&!sourceExists&&targetExists&&
            ((expectedRaw!=null&&!expectedRaw.isEmpty()&&expectedRaw.equals(actualRaw))||identity(expectedId,actualId));
    }
}
