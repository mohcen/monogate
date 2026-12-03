package io.github.mohcen.monogate.email;

import java.util.List;
import org.keycloak.Config;
import org.keycloak.authentication.Authenticator;
import org.keycloak.authentication.AuthenticatorFactory;
import org.keycloak.models.AuthenticationExecutionModel.Requirement;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.provider.ProviderConfigurationBuilder;

public class EmailStartFactory implements AuthenticatorFactory {

    public static final String ID = "monogate-email-start";
    static final String ALLOWED = "allowedDomains";
    static final String BLOCKED = "blockedDomains";

    private static final Requirement[] CHOICES = {Requirement.REQUIRED, Requirement.DISABLED};
    private static final EmailStartAuthenticator INSTANCE = new EmailStartAuthenticator();

    @Override
    public Authenticator create(KeycloakSession session) {
        return INSTANCE;
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getDisplayType() {
        return "monogate: email first";
    }

    @Override
    public String getHelpText() {
        return "Asks for the email before the registration form and checks its domain.";
    }

    @Override
    public String getReferenceCategory() {
        return null;
    }

    @Override
    public boolean isConfigurable() {
        return true;
    }

    @Override
    public Requirement[] getRequirementChoices() {
        return CHOICES;
    }

    @Override
    public boolean isUserSetupAllowed() {
        return false;
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return ProviderConfigurationBuilder.create()
                .property().name(ALLOWED).label("Allowed domains")
                .helpText("Comma separated. Empty allows every domain. *.example.org also matches subdomains.")
                .type(ProviderConfigProperty.STRING_TYPE).add()
                .property().name(BLOCKED).label("Blocked domains")
                .helpText("Comma separated. Checked before the allowed list.")
                .type(ProviderConfigProperty.STRING_TYPE).add()
                .build();
    }

    @Override
    public void init(Config.Scope config) {
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
    }

    @Override
    public void close() {
    }
}
