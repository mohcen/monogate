package io.github.mohcen.monogate.guard;

import io.github.mohcen.monogate.support.Props;
import io.github.mohcen.monogate.support.StepFactory;
import java.util.List;
import org.keycloak.Config;
import org.keycloak.authentication.Authenticator;
import org.keycloak.models.KeycloakSession;
import org.keycloak.provider.ProviderConfigProperty;

public class GuardFactory extends StepFactory {

    public static final String ID = "monogate-guard";
    static final String CLOSED = "closed";
    static final String MAX_PER_IP = "maxPerIpPerHour";
    static final String MAX_PER_SUBNET = "maxPerSubnetPerHour";

    private int serverPerIpPerHour;
    private int serverPerSubnetPerHour;

    public GuardFactory() {
        super(ID, "guard", "Closes registration or limits sign-ups per IP address before any page is shown.");
    }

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
    public List<ProviderConfigProperty> getConfigProperties() {
        return new Props()
                .flag(CLOSED, "Registration closed", "Show a closed page instead of the registration form.", false)
                .text(MAX_PER_IP, "Max sign-ups per IP per hour",
                        "0 uses the server limit. A value above the server limit is ignored.", "0")
                .text(MAX_PER_SUBNET, "Max sign-ups per network per hour",
                        "Counts an IPv4 /24 or IPv6 /64 together. 0 uses the server limit.", "0")
                .list();
    }
}
