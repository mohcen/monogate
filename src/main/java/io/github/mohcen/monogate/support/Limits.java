package io.github.mohcen.monogate.support;

import java.util.Map;

public final class Limits {

    private Limits() {
    }

    public static int effective(int server, int realm) {
        if (server <= 0) {
            return Math.max(realm, 0);
        }
        if (realm <= 0) {
            return server;
        }
        return Math.min(server, realm);
    }

    public static int intValue(Map<String, String> config, String key) {
        if (config == null) {
            return 0;
        }
        String v = config.get(key);
        if (v == null || v.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static boolean flag(Map<String, String> config, String key) {
        return config != null && "true".equalsIgnoreCase(String.valueOf(config.get(key)).trim());
    }
}
