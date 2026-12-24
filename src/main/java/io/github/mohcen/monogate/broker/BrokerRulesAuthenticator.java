package io.github.mohcen.monogate.broker;

import io.github.mohcen.monogate.form.RulesAction;
import io.github.mohcen.monogate.rules.Action;
import io.github.mohcen.monogate.rules.Rules;
import io.github.mohcen.monogate.rules.SignUp;
import io.github.mohcen.monogate.rules.Targets;
import io.github.mohcen.monogate.rules.UserFacts;
import io.github.mohcen.monogate.scenario.Settings;
import io.github.mohcen.monogate.support.ConfigException;
import io.github.mohcen.monogate.support.Step;
import jakarta.ws.rs.core.Response;
import java.util.Collection;
import java.util.List;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.authenticators.broker.AbstractIdpAuthenticator;
import org.keycloak.authentication.authenticators.broker.util.SerializedBrokeredIdentityContext;
import org.keycloak.broker.oidc.mappers.AbstractClaimMapper;
import org.keycloak.broker.provider.AbstractIdentityProvider;
import org.keycloak.broker.provider.BrokeredIdentityContext;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.sessions.AuthenticationSessionModel;

public class BrokerRulesAuthenticator extends Step {

    BrokerRulesAuthenticator() {
        super("broker-rules");
    }

    @Override
    protected void show(AuthenticationFlowContext context, Settings settings) {
        AuthenticationSessionModel auth = context.getAuthenticationSession();
        SerializedBrokeredIdentityContext identity = SerializedBrokeredIdentityContext.readFromAuthenticationSession(
                auth, AbstractIdpAuthenticator.BROKERED_CONTEXT_NOTE);
        boolean created = auth.getAuthNote(AbstractIdentityProvider.BROKER_REGISTERED_NEW_USER) != null;
        if (identity == null || (!created && !settings.flag(BrokerRulesFactory.LINKED))) {
            context.success();
            return;
        }
        RealmModel realm = context.getRealm();
        BrokeredIdentityContext brokered = identity.deserialize(context.getSession(), auth);
        UserModel user = context.getUser();
        Settings source = settings.flag(BrokerRulesFactory.SHARED) ? shared(realm, auth) : settings;
        UserFacts facts = new UserFacts(context.getSession(), auth, settings, user, "broker", user.getEmail(), user.getUsername(),
                name -> user.getAttributeStream(name).toList(),
                identity.getIdentityProviderId(),
                name -> claim(brokered, name));
        List<Action> actions = Rules.parse(source.get(RulesAction.RULES)).matching(facts, source.flag(RulesAction.FIRST_ONLY));
        Targets.check(context.getSession(), realm, actions);
        if (Targets.rejects(actions)) {
            if (created) {
                context.getSession().users().removeUser(realm, user);
            }
            deny(context, "monogate_rule_rejected", "monogateRejected", Response.Status.FORBIDDEN);
            return;
        }
        if (created) {
            SignUp.stamp(user, auth, settings);
        }
        Targets.apply(context.getSession(), realm, user, actions);
        if (created) {
            SignUp.announce(context.getSession(), context.getConnection(), auth, user, settings);
        }
        context.success();
    }

    private static List<String> claim(BrokeredIdentityContext identity, String name) {
        Object value = AbstractClaimMapper.getClaimValue(identity, name);
        if (value instanceof Collection<?> many) {
            return many.stream().map(String::valueOf).toList();
        }
        return value == null ? List.of() : List.of(String.valueOf(value));
    }

    private static Settings shared(RealmModel realm, AuthenticationSessionModel auth) {
        return Settings.registrationStep(realm, RulesAction.ID)
                .map(e -> Settings.of(realm, auth.getClient(), "rules", e.getAuthenticatorConfig() == null ? null
                        : realm.getAuthenticatorConfigById(e.getAuthenticatorConfig())))
                .orElseThrow(() -> new ConfigException("the registration flow has no rules step"));
    }

    @Override
    public boolean requiresUser() {
        return true;
    }
}
