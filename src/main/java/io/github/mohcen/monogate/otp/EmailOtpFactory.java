package io.github.mohcen.monogate.otp;

import io.github.mohcen.monogate.support.Props;
import io.github.mohcen.monogate.support.StepFactory;
import java.util.List;
import org.keycloak.Config;
import org.keycloak.authentication.Authenticator;
import org.keycloak.models.KeycloakSession;
import org.keycloak.provider.ProviderConfigProperty;

public class EmailOtpFactory extends StepFactory {

    public static final String ID = "monogate-email-otp";
    static final String LENGTH = "length";
    static final String TTL = "ttlSeconds";
    static final String ATTEMPTS = "maxAttempts";
    static final String RESENDS = "maxResends";
    static final String COOLDOWN = "resendCooldownSeconds";
    static final String PER_EMAIL = "maxPerEmailPerHour";

    private int serverPerEmailPerHour;

    public EmailOtpFactory() {
        super(ID, "email code", "Sends a one-time code and checks it before the account is created.");
    }

    @Override
    public void init(Config.Scope config) {
        serverPerEmailPerHour = config.getInt("per-email-per-hour", 10);
    }

    @Override
    public Authenticator create(KeycloakSession session) {
        return new EmailOtpAuthenticator(serverPerEmailPerHour);
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return new Props()
                .text(LENGTH, "Code length", "4 to 10 digits.", "6")
                .text(TTL, "Valid for seconds", "How long a code can be used.", "600")
                .text(ATTEMPTS, "Attempts per code", "After that a new code is needed.", "5")
                .text(RESENDS, "Resends per sign-up", "How often a new code can be requested.", "3")
                .text(COOLDOWN, "Seconds between codes", "Wait time before the next code.", "60")
                .text(PER_EMAIL, "Max codes per email per hour",
                        "0 uses the server limit. A value above the server limit is ignored.", "0")
                .list();
    }
}
