package io.github.mohcen.monogate.support;

import java.util.Map;
import org.keycloak.common.util.Time;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.SingleUseObjectProvider;

public final class Counters {

    private static final long WINDOW_SECONDS = 3600;

    private Counters() {
    }

    public static boolean allow(KeycloakSession session, String scope, String id, int limit) {
        if (limit <= 0) {
            return true;
        }
        String realm = session.getContext().getRealm().getId();
        String key = "monogate:" + scope + ":" + realm + ":" + id + ":" + Time.currentTime() / WINDOW_SECONDS;
        SingleUseObjectProvider store = session.singleUseObjects();
        Map<String, String> notes = store.get(key);
        int seen = notes == null ? 0 : Limits.intValue(notes, "n");
        if (seen >= limit) {
            return false;
        }
        store.put(key, WINDOW_SECONDS, Map.of("n", String.valueOf(seen + 1)));
        return true;
    }
}
