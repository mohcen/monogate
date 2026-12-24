package io.github.mohcen.monogate.otp;

import java.security.SecureRandom;

public final class Codes {

    private static final SecureRandom RANDOM = new SecureRandom();

    private Codes() {
    }

    public static String next(int length) {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < Math.max(4, Math.min(10, length)); i++) {
            code.append(RANDOM.nextInt(10));
        }
        return code.toString();
    }

    public static String read(String typed) {
        StringBuilder code = new StringBuilder();
        if (typed != null) {
            typed.chars().limit(64).filter(Character::isDigit).forEach(c -> code.append(Character.digit(c, 10)));
        }
        return code.toString();
    }
}
