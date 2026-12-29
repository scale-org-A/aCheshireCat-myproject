package com;

import com.google.common.collect.Maps;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.junit.Test;

import java.util.*;
import java.util.stream.Collectors;

public class testListMap {

    public static void main(String[] args) {
        System.out.println("this is the first version!");

//        testList2MapModify();
    }


    @Test
    public void testList2MapModify(){

        List<User> userList = Arrays.asList(
                new User(1,"james"),
                new User(2,"john"),
                new User(3,"kelly")
        );

        Map<Long,User> userMap =  userList.stream().collect(Collectors.toMap(
                o -> o.getId(), o -> o, (o, o2) -> o
        ));

        List<User> newUserList = Arrays.asList(
                new User(1,"james-1"),
                new User(2,"john-1")
        );

        for (User user : newUserList) {
            User originalUser = userMap.get(user.getId());
            originalUser.setName(user.getName());
        }


        System.out.println(userMap);
        System.out.println(userList);

        Map<String,Integer> ageMap = new HashMap<String,Integer>(){{
            put("james", 18);
        }};
        System.out.println(ageMap.get(Optional.ofNullable(userMap.get(1).getName()).orElse("james")));

    }


    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    class User{
        private long id;
        private String name;
    }



}