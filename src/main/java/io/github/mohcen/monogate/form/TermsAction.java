package io.github.mohcen.monogate.form;

import io.github.mohcen.monogate.scenario.Settings;
import io.github.mohcen.monogate.support.Props;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.keycloak.authentication.FormContext;
import org.keycloak.authentication.ValidationContext;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.UserModel;
import org.keycloak.provider.ProviderConfigProperty;

public class TermsAction extends FormStep {

    private static final String VERSION = "version";
    private static final String FIELD = "termsAccepted";

    public TermsAction() {
        super("terms", "terms", "Asks to accept the terms and stores the version and time on the user.");
    }

    @Override
    protected void prepare(FormContext context, Settings settings, LoginFormsProvider form) {
        form.setAttribute("termsAcceptanceRequired", true);
    }

    @Override
    protected void check(ValidationContext context, Settings settings) {
        if (context.getHttpRequest().getDecodedFormParameters().containsKey(FIELD)) {
            context.success();
        } else {
            refuse(context, "monogate_terms_missing", FIELD, "termsAcceptanceRequired");
        }
    }

    @Override
    protected void apply(FormContext context, Settings settings) {
        UserModel user = context.getUser();
        String version = settings.get(VERSION);
        user.setSingleAttribute("monogate_terms_version", version == null ? "1" : version);
        user.setSingleAttribute("monogate_terms_at", Instant.now().truncatedTo(ChronoUnit.SECONDS).toString());
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return new Props().text(VERSION, "Terms version", "Stored on the user, e.g. 2027-01.", "1").list();
    }
}
