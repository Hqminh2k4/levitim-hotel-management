package com.levitim.utils;

import org.mindrot.jbcrypt.BCrypt;

public class HashTester {
    public static void main(String[] args) {
        String password = "123456";
        String hashed = BCrypt.hashpw(password, BCrypt.gensalt(12));
        System.out.println("HASH_START:" + hashed + ":HASH_END");
    }
}
