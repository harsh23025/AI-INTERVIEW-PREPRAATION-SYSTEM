package com.interviewprep.service;
import java.util.*;
public final class Views {
    private Views() { }
    public static Map<String,Object> map(Object... pairs) {
        Map<String,Object> result=new LinkedHashMap<>();
        for(int i=0;i<pairs.length;i+=2) result.put((String)pairs[i],pairs[i+1]);
        return result;
    }
    public static double round(double n) { return Math.round(n*10.0)/10.0; }
}
