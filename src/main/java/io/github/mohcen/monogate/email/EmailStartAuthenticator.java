package io.github.mohcen.monogate.email;

import io.github.mohcen.monogate.support.Domains;
import jakarta.ws.rs.core.MultivaluedMap;
import java.util.Map;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.Authenticator;
import org.keycloak.models.AuthenticatorConfigModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.utils.FormMessage;

public class EmailStartAuthenticator implements Authenticator {

    public static final String NOTE_EMAIL = "monogate.email";
    static final String TEMPLATE = "monogate-email.ftl";

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        String email = context.getAuthenticationSession().getAuthNote(NOTE_EMAIL);
        context.challenge(context.form()
                .setAttribute("monogateEmail", email == null ? "" : email)
                .createForm(TEMPLATE));
    }

    @Override
    public void action(AuthenticationFlowContext context) {
        MultivaluedMap<String, String> form = context.getHttpRequest().getDecodedFormParameters();
        String email = Domains.normalize(form.getFirst("email"));

        if (!Domains.looksValid(email)) {
            retry(context, email, "monogateEmailInvalid");
            return;
        }

        AuthenticatorConfigModel model = context.getAuthenticatorConfig();
        Map<String, String> config = model == null ? Map.of() : model.getConfig();
        String domain = Domains.domainOf(email);
        if (!Domains.allowed(domain, config.get(EmailStartFactory.ALLOWED), config.get(EmailStartFactory.BLOCKED))) {
            context.getEvent().detail("email_domain", domain).error("monogate_domain_rejected");
            retry(context, email, "monogateEmailDomainNotAllowed");
            return;
        }

        context.getAuthenticationSession().setAuthNote(NOTE_EMAIL, email);
        context.success();
    }

    private void retry(AuthenticationFlowContext context, String email, String message) {
        context.challenge(context.form()
                .setAttribute("monogateEmail", email)
                .addError(new FormMessage("email", message))
                .createForm(TEMPLATE));
    }

    @Override
    public boolean requiresUser() {
        return false;
    }

    @Override
    public boolean configuredFor(KeycloakSession session, RealmModel realm, UserModel user) {
        return true;
    }

    @Override
    public void setRequiredActions(KeycloakSession session, RealmModel realm, UserModel user) {
    }

    @Override
    public void close() {
    }
}
