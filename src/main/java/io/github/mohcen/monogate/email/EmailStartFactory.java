package io.github.mohcen.monogate.email;

import io.github.mohcen.monogate.support.Domains;
import io.github.mohcen.monogate.support.Props;
import io.github.mohcen.monogate.support.StepFactory;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.keycloak.Config;
import org.keycloak.authentication.Authenticator;
import org.keycloak.models.KeycloakSession;
import org.keycloak.provider.ProviderConfigProperty;

public class EmailStartFactory extends StepFactory {

    public static final String ID = "monogate-email-start";
    static final String ALLOWED = "allowedDomains";
    static final String BLOCKED = "blockedDomains";
    static final String BLOCK_DISPOSABLE = "blockDisposable";
    static final String MIN_SECONDS = "minSeconds";

    private Set<String> disposable = Set.of();

    public EmailStartFactory() {
        super(ID, "email first", "Asks for the email before the registration form and checks its domain.");
    }

    @Override
    public void init(Config.Scope config) {
        Set<String> domains = new HashSet<>();
        try (InputStream in = EmailStartFactory.class.getResourceAsStream("/monogate-disposable.txt")) {
            domains.addAll(Domains.list(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
            String extra = config.get("disposable-file");
            if (extra != null && !extra.isBlank()) {
                domains.addAll(Domains.list(Files.readString(Path.of(extra))));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        disposable = Set.copyOf(domains);
    }

    @Override
    public Authenticator create(KeycloakSession session) {
        return new EmailStartAuthenticator(disposable);
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return new Props()
                .text(ALLOWED, "Allowed domains",
                        "Comma separated. Empty allows every domain. *.example.org also matches subdomains.", null)
                .text(BLOCKED, "Blocked domains", "Comma separated. Checked before the allowed list.", null)
                .flag(BLOCK_DISPOSABLE, "Block disposable mailboxes", "Refuses known throwaway email domains.", false)
                .text(MIN_SECONDS, "Minimum seconds on the page", "Faster submits are treated as bots. 0 turns it off.", "0")
                .list();
    }
}
