package io.github.mohcen.monogate.form;

import io.github.mohcen.monogate.email.EmailStartAuthenticator;
import io.github.mohcen.monogate.email.EmailStartFactory;
import io.github.mohcen.monogate.otp.EmailOtpAuthenticator;
import io.github.mohcen.monogate.otp.EmailOtpFactory;
import io.github.mohcen.monogate.scenario.Settings;
import io.github.mohcen.monogate.support.Domains;
import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
import java.io.IOException;
import java.io.UncheckedIOException;
import org.keycloak.authentication.FormContext;
import org.keycloak.authentication.ValidationContext;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.services.Urls;
import org.keycloak.theme.Theme;

public class ProfileLockAction extends FormStep {

    public ProfileLockAction() {
        super("profile-lock", "lock email", "Keeps the email from the first page and marks it verified. Put it after the user creation.");
    }

    @Override
    protected void prepare(FormContext context, Settings settings, LoginFormsProvider form) {
        String email = email(context);
        if (email == null) {
            return;
        }
        MultivaluedMap<String, String> data = new MultivaluedHashMap<>();
        if ("POST".equals(context.getHttpRequest().getHttpMethod())) {
            data.putAll(context.getHttpRequest().getDecodedFormParameters());
            data.remove("password");
            data.remove("password-confirm");
        }
        data.putSingle(UserModel.EMAIL, email);
        form.setFormData(data);
        form.addScript(script(context));
    }

    @Override
    protected void check(ValidationContext context, Settings settings) {
        String email = email(context);
        if (email == null) {
            if (active(context, EmailStartFactory.ID, "email-start")) {
                refuse(context, "monogate_email_missing", UserModel.EMAIL, "monogateEmailChanged");
            } else {
                context.success();
            }
            return;
        }
        String typed = Domains.normalize(context.getHttpRequest().getDecodedFormParameters().getFirst(UserModel.EMAIL));
        boolean proven = email.equals(note(context, EmailOtpAuthenticator.NOTE_VERIFIED));
        if (!email.equals(typed) || (!proven && active(context, EmailOtpFactory.ID, "email-otp"))) {
            refuse(context, "monogate_email_changed", UserModel.EMAIL, "monogateEmailChanged");
            return;
        }
        context.success();
    }

    @Override
    protected void apply(FormContext context, Settings settings) {
        String proven = note(context, EmailOtpAuthenticator.NOTE_VERIFIED);
        UserModel user = context.getUser();
        if (proven != null && proven.equals(Domains.normalize(user.getEmail()))) {
            user.setEmailVerified(true);
            user.removeRequiredAction(UserModel.RequiredAction.VERIFY_EMAIL);
        }
    }

    private static boolean active(FormContext context, String providerId, String step) {
        RealmModel realm = context.getRealm();
        return Settings.registrationStep(realm, providerId).isPresent()
                && !Settings.scenario(realm, context.getAuthenticationSession().getClient()).skips(step);
    }

    private static String email(FormContext context) {
        return note(context, EmailStartAuthenticator.NOTE_EMAIL);
    }

    private static String note(FormContext context, String key) {
        return context.getAuthenticationSession().getAuthNote(key);
    }

    private static String script(FormContext context) {
        try {
            String theme = context.getSession().theme().getTheme(Theme.Type.LOGIN).getName();
            return Urls.themeRoot(context.getUriInfo().getBaseUri()).getRawPath() + "/login/" + theme + "/js/monogate-lock.js";
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
