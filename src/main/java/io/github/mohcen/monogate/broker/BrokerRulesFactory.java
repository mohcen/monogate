package io.github.mohcen.monogate.broker;

import io.github.mohcen.monogate.form.RulesAction;
import io.github.mohcen.monogate.support.Props;
import io.github.mohcen.monogate.support.StepFactory;
import java.util.List;
import org.keycloak.authentication.Authenticator;
import org.keycloak.models.KeycloakSession;
import org.keycloak.provider.ProviderConfigProperty;

public class BrokerRulesFactory extends StepFactory {

    public static final String ID = "monogate-broker-rules";
    static final String SHARED = "useRegistrationRules";
    static final String LINKED = "applyOnLink";

    private static final BrokerRulesAuthenticator INSTANCE = new BrokerRulesAuthenticator();

    public BrokerRulesFactory() {
        super(ID, "rules for identity providers",
                "Applies rules to users who arrive through an identity provider. Put it last in the first login flow.");
    }

    @Override
    public Authenticator create(KeycloakSession session) {
        return INSTANCE;
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return new Props()
                .json(RulesAction.RULES, "Rules", "Same format as the registration rules, plus idp and claim(name).")
                .flag(RulesAction.FIRST_ONLY, "Stop on first match", "Applies only the first rule that matches.", false)
                .flag(SHARED, "Use registration rules", "Uses the rules of the registration flow instead.", false)
                .flag(LINKED, "Also when linking", "Applies the rules to existing users who link an identity provider.", false)
                .list();
    }
}
