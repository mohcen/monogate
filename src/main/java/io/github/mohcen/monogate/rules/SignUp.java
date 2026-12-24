package io.github.mohcen.monogate.rules;

import io.github.mohcen.monogate.scenario.Settings;
import org.keycloak.common.ClientConnection;
import org.keycloak.events.Details;
import org.keycloak.events.EventBuilder;
import org.keycloak.events.EventType;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.UserModel;
import org.keycloak.sessions.AuthenticationSessionModel;

public final class SignUp {

    public static final String SCENARIO = "monogate_scenario";
    private static final String CLIENT = "monogate_client";

    private SignUp() {
    }

    public static void stamp(UserModel user, AuthenticationSessionModel auth, Settings settings) {
        user.setSingleAttribute(SCENARIO, settings.scenarioName());
        user.setSingleAttribute(CLIENT, auth.getClient().getClientId());
    }

    public static void announce(KeycloakSession session, ClientConnection connection, AuthenticationSessionModel auth,
                                UserModel user, Settings settings) {
        new EventBuilder(auth.getRealm(), session, connection)
                .event(EventType.UPDATE_PROFILE)
                .client(auth.getClient())
                .user(user)
                .detail(Details.CONTEXT, "monogate")
                .detail(SCENARIO, settings.scenarioName())
                .success();
    }
}
