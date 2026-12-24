package io.github.mohcen.monogate.access;

import io.github.mohcen.monogate.rules.Condition;
import io.github.mohcen.monogate.rules.UserFacts;
import io.github.mohcen.monogate.scenario.Settings;
import io.github.mohcen.monogate.support.Props;
import io.github.mohcen.monogate.support.Step;
import io.github.mohcen.monogate.support.StepFactory;
import jakarta.ws.rs.core.Response;
import java.util.List;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.Authenticator;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.UserModel;
import org.keycloak.provider.ProviderConfigProperty;

public class AccessFactory extends StepFactory {

    public static final String ID = "monogate-access";
    private static final String ALLOW = "allow";

    private static final Step STEP = new Step("access") {
        @Override
        protected void show(AuthenticationFlowContext context, Settings settings) {
            String allow = settings.get(ALLOW);
            UserModel user = context.getUser();
            UserFacts facts = new UserFacts(context.getSession(), context.getAuthenticationSession(), settings, user, "login",
                    user.getEmail(), user.getUsername(), name -> user.getAttributeStream(name).toList(), null, name -> List.of());
            if (allow == null || Condition.parse(allow).test(facts)) {
                context.success();
            } else {
                deny(context, "monogate_access_denied", "monogateNoAccess", Response.Status.FORBIDDEN);
            }
        }

        @Override
        public boolean requiresUser() {
            return true;
        }
    };

    public AccessFactory() {
        super(ID, "app access", "Lets a user into an app only when a condition matches. For browser login flows.");
    }

    @Override
    public Authenticator create(KeycloakSession session) {
        return STEP;
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return new Props()
                .text(ALLOW, "Allow when", "Condition, e.g. group(/partners) or role(staff). Empty allows everyone.", null)
                .list();
    }
}
