package io.github.mohcen.monogate.rules;

import io.github.mohcen.monogate.support.ConfigException;
import java.util.List;
import org.keycloak.models.ClientModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.RoleModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.utils.KeycloakModelUtils;

public final class Targets {

    public static final String STATUS = "monogate_status";
    public static final String PENDING = "pending";

    private Targets() {
    }

    static RoleModel role(RealmModel realm, String name) {
        int slash = name.indexOf('/');
        if (slash < 0) {
            return realm.getRole(name);
        }
        ClientModel client = realm.getClientByClientId(name.substring(0, slash));
        return client == null ? null : client.getRole(name.substring(slash + 1));
    }

    public static void check(KeycloakSession session, RealmModel realm, List<Action> actions) {
        for (Action action : actions) {
            boolean found = switch (action.type()) {
                case JOIN_GROUP -> KeycloakModelUtils.findGroupByPath(session, realm, action.argument()) != null;
                case GRANT_ROLE -> role(realm, action.argument()) != null;
                case ADD_ACTION -> realm.getRequiredActionProviderByAlias(action.argument()) != null;
                default -> true;
            };
            if (!found) {
                throw new ConfigException("rule target not found: " + action.type() + " " + action.argument());
            }
        }
    }

    public static boolean rejects(List<Action> actions) {
        return actions.stream().anyMatch(a -> a.type() == Action.Type.REJECT);
    }

    public static void apply(KeycloakSession session, RealmModel realm, UserModel user, List<Action> actions) {
        for (Action action : actions) {
            String argument = action.argument();
            switch (action.type()) {
                case JOIN_GROUP -> user.joinGroup(KeycloakModelUtils.findGroupByPath(session, realm, argument));
                case GRANT_ROLE -> user.grantRole(role(realm, argument));
                case SET_ATTR -> user.setSingleAttribute(argument.substring(0, argument.indexOf('=')).trim(),
                        argument.substring(argument.indexOf('=') + 1).trim());
                case ADD_ACTION -> user.addRequiredAction(argument);
                case REMOVE_ACTION -> user.removeRequiredAction(argument);
                case SET_EMAIL_VERIFIED -> user.setEmailVerified(true);
                case REQUIRE_APPROVAL -> hold(user);
                case REJECT -> throw new IllegalStateException("reject is handled before the user exists");
            }
        }
    }

    public static void hold(UserModel user) {
        user.setEnabled(false);
        user.setSingleAttribute(STATUS, PENDING);
    }
}
