package io.github.mohcen.monogate.invite;

import io.github.mohcen.monogate.support.Props;
import io.github.mohcen.monogate.support.StepFactory;
import java.util.List;
import org.keycloak.authentication.Authenticator;
import org.keycloak.models.KeycloakSession;
import org.keycloak.provider.ProviderConfigProperty;

public class InviteFactory extends StepFactory {

    public static final String ID = "monogate-invite";
    static final String CODES = "codes";
    static final String OPTIONAL = "optional";

    private static final InviteAuthenticator INSTANCE = new InviteAuthenticator();

    public InviteFactory() {
        super(ID, "invite code", "Asks for an invite code. The code can carry values for the rules.");
    }

    @Override
    public Authenticator create(KeycloakSession session) {
        return INSTANCE;
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return new Props()
                .json(CODES, "Codes", "JSON object, e.g. {\"PARTNER-2027\":{\"group\":\"/partners\",\"maxUses\":50,\"expires\":\"2027-12-31\"}}")
                .flag(OPTIONAL, "Optional", "Lets people continue without a code.", false)
                .list();
    }
}
