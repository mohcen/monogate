package io.github.mohcen.monogate.support;

import io.github.mohcen.monogate.scenario.Settings;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.AuthenticationFlowError;
import org.keycloak.authentication.Authenticator;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;

public abstract class Step implements Authenticator {

    protected static final Logger LOG = Logger.getLogger("io.github.mohcen.monogate");

    private final String name;

    protected Step(String name) {
        this.name = name;
    }

    protected abstract void show(AuthenticationFlowContext context, Settings settings);

    protected void submit(AuthenticationFlowContext context, Settings settings) {
        show(context, settings);
    }

    @Override
    public final void authenticate(AuthenticationFlowContext context) {
        run(context, false);
    }

    @Override
    public final void action(AuthenticationFlowContext context) {
        run(context, true);
    }

    private void run(AuthenticationFlowContext context, boolean submitted) {
        try {
            Settings settings = Settings.of(context.getRealm(), context.getAuthenticationSession().getClient(),
                    name, context.getAuthenticatorConfig());
            if (settings.skipped()) {
                context.success();
            } else if (submitted) {
                submit(context, settings);
            } else {
                show(context, settings);
            }
        } catch (ConfigException e) {
            LOG.errorf("realm %s, client %s: %s", context.getRealm().getName(),
                    context.getAuthenticationSession().getClient().getClientId(), e.getMessage());
            deny(context, "monogate_config_error", "monogateConfigError", Response.Status.INTERNAL_SERVER_ERROR);
        }
    }

    protected static void deny(AuthenticationFlowContext context, String event, String message, Response.Status status) {
        context.getEvent().error(event);
        Response page = context.form().setError(message).createErrorPage(status);
        context.failure(AuthenticationFlowError.ACCESS_DENIED, page);
    }

    protected static String note(AuthenticationFlowContext context, String key) {
        return context.getAuthenticationSession().getAuthNote(key);
    }

    protected static void note(AuthenticationFlowContext context, String key, String value) {
        context.getAuthenticationSession().setAuthNote(key, value);
    }

    protected static int count(AuthenticationFlowContext context, String key) {
        String value = note(context, key);
        return value == null ? 0 : Integer.parseInt(value);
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
