package com;

import java.util.ArrayList;
import java.util.List;

public class TestString {

    public static void main(String[] args) {

        String s = "hello";
        Integer c = -1;
        List<String> list = new ArrayList<>();
        list.add("hello");
        list.add("word");
        test(s,c,list);
        System.out.println(s+"()" + c);
        System.out.println(list);
//        System.out.println("this is the first version!");
//
//        StringBuffer des = new StringBuffer();
//
//        Set<String> set = new HashSet<>();
//        set.add("111");
//
//        System.out.println(String.join(",",set));
//        System.out.println(des);
//
    }

    private static void test(String s, Integer c, List<String> list) {
        s = new String("123");
        c = 0;
        list = new ArrayList<>();


    }


}