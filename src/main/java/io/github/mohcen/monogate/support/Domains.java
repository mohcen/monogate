package io.github.mohcen.monogate.support;

import java.net.IDN;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class Domains {

    private static final Pattern EMAIL = Pattern.compile("[^@\\s\\p{C}<>()\\[\\],;:\\\\\"]{1,64}@[a-z0-9-]+(\\.[a-z0-9-]+)+");

    private Domains() {
    }

    public static String normalize(String email) {
        if (email == null) {
            return "";
        }
        String value = email.trim().toLowerCase(Locale.ROOT);
        int at = value.lastIndexOf('@');
        return at < 0 ? value : value.substring(0, at + 1) + ascii(value.substring(at + 1));
    }

    public static boolean looksValid(String email) {
        return email.length() <= 254 && EMAIL.matcher(email).matches();
    }

    public static String domainOf(String email) {
        int at = email == null ? -1 : email.lastIndexOf('@');
        return at < 0 ? "" : email.substring(at + 1);
    }

    public static List<String> list(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split("[,\\s]+"))
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .map(s -> s.startsWith("*.") ? "*." + ascii(s.substring(2)) : ascii(s))
                .toList();
    }

    public static boolean matches(String domain, List<String> patterns) {
        for (String p : patterns) {
            if (p.startsWith("*.")) {
                String base = p.substring(2);
                if (domain.equals(base) || domain.endsWith("." + base)) {
                    return true;
                }
            } else if (domain.equals(p)) {
                return true;
            }
        }
        return false;
    }

    public static boolean allowed(String domain, String allow, String block) {
        if (matches(domain, list(block))) {
            return false;
        }
        List<String> allowList = list(allow);
        return allowList.isEmpty() || matches(domain, allowList);
    }

    private static String ascii(String domain) {
        try {
            return IDN.toASCII(domain).toLowerCase(Locale.ROOT);
        } catch (IllegalArgumentException e) {
            return domain;
        }
    }
}
