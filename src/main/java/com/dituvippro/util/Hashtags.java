package com.dituvippro.util;
import java.util.*;
import java.util.regex.*;
import java.text.Normalizer;

public final class Hashtags {
    private static final Pattern TAG=Pattern.compile("(?<![\\p{L}\\p{N}_#])#[\\p{L}\\p{N}_][\\p{L}\\p{M}\\p{N}_]{0,63}(?![\\p{L}\\p{N}\\p{M}_])");
    public static Set<String> parse(String text){
        Set<String> tags=new LinkedHashSet<>();
        var matcher=TAG.matcher(Normalizer.normalize(Objects.toString(text,""),Normalizer.Form.NFC));
        while(matcher.find())tags.add(matcher.group().toLowerCase(Locale.ROOT));
        return tags;
    }
    public static String append(String text,String field){
        Set<String> tags=new LinkedHashSet<>();
        for(String word:field.strip().split("[,\\s]+")){
            if(word.isBlank())continue;
            String tag=Normalizer.normalize(word.startsWith("#")?word:"#"+word,Normalizer.Form.NFC);
            if(!TAG.matcher(tag).matches())throw new IllegalArgumentException("Hashtag chỉ gồm chữ, số hoặc dấu gạch dưới, tối đa 64 ký tự.");
            tags.add(tag.toLowerCase(Locale.ROOT));
        }
        tags.removeAll(parse(text));
        return Normalizer.normalize((text.strip()+"\n"+String.join(" ",tags)).strip(),Normalizer.Form.NFC);
    }
}
