package com.rapartment.common.utils;

import java.util.concurrent.ThreadLocalRandom;

public class CodeUtil {

    private CodeUtil() {
    }

    public static String getRandomCode(int length) {
        StringBuilder builder = new StringBuilder(length);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < length; i++) {
            builder.append(random.nextInt(10));
        }
        return builder.toString();
    }
}
