package io.github.mohcen.monogate.email;

import io.github.mohcen.monogate.scenario.Settings;
import io.github.mohcen.monogate.support.Domains;
import io.github.mohcen.monogate.support.Step;
import jakarta.ws.rs.core.MultivaluedMap;
import java.util.Set;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.common.util.Time;
import org.keycloak.models.utils.FormMessage;
import org.keycloak.protocol.oidc.OIDCLoginProtocol;

public class EmailStartAuthenticator extends Step {

    public static final String NOTE_EMAIL = "monogate.email";
    static final String NOTE_SHOWN = "monogate.emailShown";
    static final String TEMPLATE = "monogate-email.ftl";
    static final String TRAP = "website";

    private final Set<String> disposable;

    EmailStartAuthenticator(Set<String> disposable) {
        super("email-start");
        this.disposable = disposable;
    }

    @Override
    protected void show(AuthenticationFlowContext context, Settings settings) {
        String email = note(context, NOTE_EMAIL);
        if (email == null) {
            email = context.getAuthenticationSession().getClientNote(OIDCLoginProtocol.LOGIN_HINT_PARAM);
        }
        if (note(context, NOTE_SHOWN) == null) {
            note(context, NOTE_SHOWN, String.valueOf(Time.currentTime()));
        }
        context.challenge(context.form().setAttribute("monogateEmail", email == null ? "" : email).createForm(TEMPLATE));
    }

    @Override
    protected void submit(AuthenticationFlowContext context, Settings settings) {
        MultivaluedMap<String, String> form = context.getHttpRequest().getDecodedFormParameters();
        String email = Domains.normalize(form.getFirst("email"));
        String trap = form.getFirst(TRAP);
        int seconds = Time.currentTime() - count(context, NOTE_SHOWN);

        if ((trap != null && !trap.isEmpty()) || seconds < settings.number(EmailStartFactory.MIN_SECONDS, 0)) {
            context.getEvent().error("monogate_bot");
            retry(context, email, "monogateTryAgain");
            return;
        }
        if (!Domains.looksValid(email)) {
            context.getEvent().error("monogate_email_invalid");
            retry(context, email, "monogateEmailInvalid");
            return;
        }
        String domain = Domains.domainOf(email);
        boolean throwaway = settings.flag(EmailStartFactory.BLOCK_DISPOSABLE) && disposable(domain);
        if (throwaway || !Domains.allowed(domain, settings.get(EmailStartFactory.ALLOWED), settings.get(EmailStartFactory.BLOCKED))) {
            context.getEvent().detail("email_domain", domain).error("monogate_domain_rejected");
            retry(context, email, "monogateEmailDomainNotAllowed");
            return;
        }
        note(context, NOTE_EMAIL, email);
        context.success();
    }

    private boolean disposable(String domain) {
        for (String d = domain; d.contains("."); d = d.substring(d.indexOf('.') + 1)) {
            if (disposable.contains(d)) {
                return true;
            }
        }
        return false;
    }

    private void retry(AuthenticationFlowContext context, String email, String message) {
        context.challenge(context.form()
                .setAttribute("monogateEmail", email)
                .addError(new FormMessage("email", message))
                .createForm(TEMPLATE));
    }
}
