package io.github.mohcen.monogate.guard;

import java.util.List;
import org.keycloak.Config;
import org.keycloak.authentication.Authenticator;
import org.keycloak.authentication.AuthenticatorFactory;
import org.keycloak.models.AuthenticationExecutionModel.Requirement;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.provider.ProviderConfigProperty;
import org.keycloak.provider.ProviderConfigurationBuilder;

public class GuardFactory implements AuthenticatorFactory {

    public static final String ID = "monogate-guard";
    static final String CLOSED = "closed";
    static final String MAX_PER_IP = "maxPerIpPerHour";
    static final String MAX_PER_SUBNET = "maxPerSubnetPerHour";

    private static final Requirement[] CHOICES = {Requirement.REQUIRED, Requirement.DISABLED};

    private int serverPerIpPerHour;
    private int serverPerSubnetPerHour;

    @Override
    public void init(Config.Scope config) {
        serverPerIpPerHour = config.getInt("per-ip-per-hour", 0);
        serverPerSubnetPerHour = config.getInt("per-subnet-per-hour", 0);
    }

    @Override
    public Authenticator create(KeycloakSession session) {
        return new GuardAuthenticator(serverPerIpPerHour, serverPerSubnetPerHour);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getDisplayType() {
        return "monogate: guard";
    }

    @Override
    public String getHelpText() {
        return "Closes registration or limits sign-ups per IP address before any page is shown.";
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
                .property().name(CLOSED).label("Registration closed")
                .helpText("Show a closed page instead of the registration form.")
                .type(ProviderConfigProperty.BOOLEAN_TYPE).defaultValue("false").add()
                .property().name(MAX_PER_IP).label("Max sign-ups per IP per hour")
                .helpText("0 uses the server limit. A value above the server limit is ignored.")
                .type(ProviderConfigProperty.STRING_TYPE).defaultValue("0").add()
                .property().name(MAX_PER_SUBNET).label("Max sign-ups per network per hour")
                .helpText("Counts an IPv4 /24 or IPv6 /64 together. 0 uses the server limit.")
                .type(ProviderConfigProperty.STRING_TYPE).defaultValue("0").add()
                .build();
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
    }

    @Override
    public void close() {
    }
}
