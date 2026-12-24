package io.github.mohcen.monogate.otp;

import io.github.mohcen.monogate.email.EmailStartAuthenticator;
import io.github.mohcen.monogate.scenario.Settings;
import io.github.mohcen.monogate.support.ConfigException;
import io.github.mohcen.monogate.support.Counters;
import io.github.mohcen.monogate.support.Hashes;
import io.github.mohcen.monogate.support.Limits;
import io.github.mohcen.monogate.support.Step;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.Response;
import java.util.HashMap;
import java.util.Map;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.common.util.Time;
import org.keycloak.email.EmailException;
import org.keycloak.email.EmailTemplateProvider;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.utils.FormMessage;
import org.keycloak.services.Urls;
import org.keycloak.storage.adapter.InMemoryUserAdapter;

public class EmailOtpAuthenticator extends Step {

    public static final String NOTE_VERIFIED = "monogate.verified";
    static final String TEMPLATE = "monogate-code.ftl";
    private static final String HASH = "monogate.code";
    private static final String EXPIRES = "monogate.codeExpires";
    private static final String ATTEMPTS = "monogate.codeAttempts";
    private static final String SENT = "monogate.codesSent";
    private static final String SENT_AT = "monogate.codeSentAt";

    private final int serverPerEmailPerHour;

    EmailOtpAuthenticator(int serverPerEmailPerHour) {
        super("email-otp");
        this.serverPerEmailPerHour = serverPerEmailPerHour;
    }

    @Override
    protected void show(AuthenticationFlowContext context, Settings settings) {
        String email = email(context);
        if (email.equals(note(context, NOTE_VERIFIED))) {
            context.success();
            return;
        }
        String problem = note(context, HASH) == null || expired(context) ? send(context, settings, email) : null;
        page(context, settings, email, problem);
    }

    @Override
    protected void submit(AuthenticationFlowContext context, Settings settings) {
        String email = email(context);
        MultivaluedMap<String, String> form = context.getHttpRequest().getDecodedFormParameters();
        if (form.containsKey("change")) {
            context.resetFlow();
            return;
        }
        if (form.containsKey("resend")) {
            page(context, settings, email, wait(context, settings) > 0 ? "monogateCodeWait" : send(context, settings, email));
            return;
        }
        if (note(context, HASH) == null || expired(context)) {
            page(context, settings, email, "monogateCodeExpired");
            return;
        }
        int attempts = count(context, ATTEMPTS) + 1;
        note(context, ATTEMPTS, String.valueOf(attempts));
        if (attempts > settings.number(EmailOtpFactory.ATTEMPTS, 5)) {
            context.getAuthenticationSession().removeAuthNote(HASH);
            context.getEvent().error("monogate_code_locked");
            page(context, settings, email, "monogateCodeLocked");
            return;
        }
        if (!Hashes.same(note(context, HASH), hash(context, email, Codes.read(form.getFirst("code"))))) {
            context.getEvent().error("monogate_code_invalid");
            page(context, settings, email, "monogateCodeInvalid");
            return;
        }
        context.getAuthenticationSession().removeAuthNote(HASH);
        note(context, NOTE_VERIFIED, email);
        context.success();
    }

    private String send(AuthenticationFlowContext context, Settings settings, String email) {
        int sent = count(context, SENT);
        int perEmail = Limits.effective(serverPerEmailPerHour, settings.number(EmailOtpFactory.PER_EMAIL, 0));
        if (sent > settings.number(EmailOtpFactory.RESENDS, 3)
                || !Counters.allow(context.getSession(), "email", Hashes.of(email), perEmail)) {
            context.getEvent().error("monogate_code_limit");
            return "monogateCodeTooMany";
        }
        RealmModel realm = context.getRealm();
        UserModel known = realm.isDuplicateEmailsAllowed() ? null : context.getSession().users().getUserByEmail(realm, email);
        int ttl = settings.number(EmailOtpFactory.TTL, 600);
        String code = Codes.next(settings.number(EmailOtpFactory.LENGTH, 6));
        try {
            mail(context, email, known, code, Math.max(1, ttl / 60));
        } catch (EmailException e) {
            LOG.warnf("sending the sign-up mail failed in realm %s: %s", realm.getName(), e.getMessage());
            context.getEvent().error("monogate_mail_failed");
            return "monogateMailFailed";
        }
        note(context, HASH, hash(context, email, known == null ? code : "x"));
        note(context, EXPIRES, String.valueOf(Time.currentTime() + ttl));
        note(context, ATTEMPTS, "0");
        note(context, SENT, String.valueOf(sent + 1));
        note(context, SENT_AT, String.valueOf(Time.currentTime()));
        return null;
    }

    private void mail(AuthenticationFlowContext context, String email, UserModel known, String code, int minutes)
            throws EmailException {
        RealmModel realm = context.getRealm();
        UserModel to = known;
        if (to == null) {
            to = new InMemoryUserAdapter(context.getSession(), realm, "monogate");
            to.setUsername(email);
            to.setEmail(email);
        }
        Map<String, Object> values = new HashMap<>();
        values.put("code", code);
        values.put("minutes", minutes);
        values.put("link", Urls.loginResetCredentials(context.getUriInfo().getBaseUri(), realm.getName())
                + "?client_id=" + java.net.URLEncoder.encode(
                        context.getAuthenticationSession().getClient().getClientId(), java.nio.charset.StandardCharsets.UTF_8));
        context.getSession().getProvider(EmailTemplateProvider.class)
                .setRealm(realm)
                .setUser(to)
                .setAuthenticationSession(context.getAuthenticationSession())
                .send(known == null ? "monogateCodeSubject" : "monogateKnownSubject",
                        known == null ? "monogate-code.ftl" : "monogate-known.ftl", values);
    }

    private void page(AuthenticationFlowContext context, Settings settings, String email, String problem) {
        LoginFormsProvider form = context.form()
                .setAttribute("monogateEmail", email)
                .setAttribute("monogateSent", count(context, SENT) > 0)
                .setAttribute("monogateWait", wait(context, settings))
                .setAttribute("monogateCanResend", count(context, SENT) <= settings.number(EmailOtpFactory.RESENDS, 3));
        if (problem != null) {
            form.addError(new FormMessage("code", problem));
        }
        Response page = form.createForm(TEMPLATE);
        context.challenge(page);
    }

    private static String email(AuthenticationFlowContext context) {
        String email = note(context, EmailStartAuthenticator.NOTE_EMAIL);
        if (email == null) {
            throw new ConfigException("the email-otp step needs the email-start step before it");
        }
        return email;
    }

    private static boolean expired(AuthenticationFlowContext context) {
        return count(context, EXPIRES) < Time.currentTime();
    }

    private static int wait(AuthenticationFlowContext context, Settings settings) {
        int next = count(context, SENT_AT) + settings.number(EmailOtpFactory.COOLDOWN, 60);
        return Math.max(0, next - Time.currentTime());
    }

    private static String hash(AuthenticationFlowContext context, String email, String code) {
        return Hashes.of(context.getAuthenticationSession().getParentSession().getId(),
                context.getAuthenticationSession().getTabId(), email, code);
    }
}
