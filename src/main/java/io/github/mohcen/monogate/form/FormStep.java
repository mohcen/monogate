package io.github.mohcen.monogate.form;

import io.github.mohcen.monogate.scenario.Settings;
import io.github.mohcen.monogate.support.ConfigException;
import jakarta.ws.rs.core.MultivaluedMap;
import java.util.List;
import org.jboss.logging.Logger;
import org.keycloak.Config;
import org.keycloak.authentication.FormAction;
import org.keycloak.authentication.FormActionFactory;
import org.keycloak.authentication.FormContext;
import org.keycloak.authentication.ValidationContext;
import org.keycloak.forms.login.LoginFormsProvider;
import org.keycloak.models.AuthenticationExecutionModel.Requirement;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.models.utils.FormMessage;
import org.keycloak.provider.ProviderConfigProperty;

abstract class FormStep implements FormAction, FormActionFactory {

    protected static final Logger LOG = Logger.getLogger("io.github.mohcen.monogate");
    private static final Requirement[] CHOICES = {Requirement.REQUIRED, Requirement.DISABLED};

    private final String name;
    private final String label;
    private final String help;

    FormStep(String name, String label, String help) {
        this.name = name;
        this.label = label;
        this.help = help;
    }

    protected void prepare(FormContext context, Settings settings, LoginFormsProvider form) {
    }

    protected abstract void check(ValidationContext context, Settings settings);

    protected abstract void apply(FormContext context, Settings settings);

    protected Settings settings(FormContext context) {
        return Settings.of(context.getRealm(), context.getAuthenticationSession().getClient(), name, context.getAuthenticatorConfig());
    }

    protected static void refuse(ValidationContext context, String event, String field, String message) {
        MultivaluedMap<String, String> data = context.getHttpRequest().getDecodedFormParameters();
        data.remove("password");
        data.remove("password-confirm");
        context.error(event);
        context.validationError(data, List.of(new FormMessage(field, message)));
    }

    @Override
    public void buildPage(FormContext context, LoginFormsProvider form) {
        try {
            Settings settings = settings(context);
            if (!settings.skipped()) {
                prepare(context, settings, form);
            }
        } catch (ConfigException e) {
            LOG.errorf("realm %s: %s", context.getRealm().getName(), e.getMessage());
        }
    }

    @Override
    public void validate(ValidationContext context) {
        try {
            Settings settings = settings(context);
            if (settings.skipped()) {
                context.success();
            } else {
                check(context, settings);
            }
        } catch (ConfigException e) {
            LOG.errorf("realm %s, client %s: %s", context.getRealm().getName(),
                    context.getAuthenticationSession().getClient().getClientId(), e.getMessage());
            refuse(context, "monogate_config_error", null, "monogateConfigError");
        }
    }

    @Override
    public void success(FormContext context) {
        Settings settings = settings(context);
        if (settings.skipped()) {
            return;
        }
        if (context.getUser() == null) {
            throw new IllegalStateException(getId() + " must come after the user creation step");
        }
        apply(context, settings);
    }

    @Override
    public FormAction create(KeycloakSession session) {
        return this;
    }

    @Override
    public String getId() {
        return "monogate-" + name;
    }

    @Override
    public String getDisplayType() {
        return "monogate: " + label;
    }

    @Override
    public String getHelpText() {
        return help;
    }

    @Override
    public String getReferenceCategory() {
        return null;
    }

    @Override
    public boolean isConfigurable() {
        return !getConfigProperties().isEmpty();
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
        return List.of();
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
    public void init(Config.Scope config) {
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
    }

    @Override
    public void close() {
    }
}
