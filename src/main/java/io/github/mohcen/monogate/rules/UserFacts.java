package io.github.mohcen.monogate.rules;

import io.github.mohcen.monogate.invite.InviteAuthenticator;
import io.github.mohcen.monogate.invite.Invites.Invite;
import io.github.mohcen.monogate.scenario.Settings;
import io.github.mohcen.monogate.support.Domains;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.utils.KeycloakModelUtils;
import org.keycloak.sessions.AuthenticationSessionModel;

public final class UserFacts implements Facts {

    private final KeycloakSession session;
    private final RealmModel realm;
    private final UserModel user;
    private final Function<String, List<String>> attributes;
    private final Map<String, String> plain = new HashMap<>();
    private final Function<String, List<String>> claims;
    private final Invite invite;

    public UserFacts(KeycloakSession session, AuthenticationSessionModel auth, Settings settings, UserModel user, String source,
                     String email, String username, Function<String, List<String>> attributes,
                     String idp, Function<String, List<String>> claims) {
        this.session = session;
        this.realm = auth.getRealm();
        this.user = user;
        this.attributes = attributes;
        this.claims = claims;
        this.invite = InviteAuthenticator.accepted(realm, auth);
        plain.put("source", source);
        plain.put("client", auth.getClient().getClientId());
        plain.put("scenario", settings.scenarioName());
        plain.put("email", email);
        plain.put("domain", Domains.domainOf(Domains.normalize(email)));
        plain.put("username", username);
        plain.put("idp", idp);
        plain.put("invite", invite == null ? null : invite.id());
    }

    public Invite invite() {
        return invite;
    }

    @Override
    public List<String> values(String name, String argument) {
        if (argument == null) {
            String value = plain.get(name);
            return value == null ? List.of() : List.of(value);
        }
        return switch (name) {
            case "attr" -> attributes.apply(argument);
            case "claim" -> claims.apply(argument);
            case "invite" -> invite == null || invite.values().get(argument) == null ? List.of() : List.of(invite.values().get(argument));
            case "group" -> user != null && member(argument) ? List.of("true") : List.of();
            case "role" -> user != null && role(argument) ? List.of("true") : List.of();
            default -> List.of();
        };
    }

    private boolean member(String path) {
        var group = KeycloakModelUtils.findGroupByPath(session, realm, path);
        return group != null && user.isMemberOf(group);
    }

    private boolean role(String name) {
        var role = Targets.role(realm, name);
        return role != null && user.hasRole(role);
    }
}
