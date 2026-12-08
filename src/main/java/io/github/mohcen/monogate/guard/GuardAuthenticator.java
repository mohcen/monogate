package io.github.mohcen.monogate.guard;

import io.github.mohcen.monogate.support.Limits;
import io.github.mohcen.monogate.support.Subnets;
import jakarta.ws.rs.core.Response;
import java.util.Map;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.AuthenticationFlowError;
import org.keycloak.authentication.Authenticator;
import org.keycloak.common.util.Time;
import org.keycloak.models.AuthenticatorConfigModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.SingleUseObjectProvider;
import org.keycloak.models.UserModel;

public class GuardAuthenticator implements Authenticator {

    static final long WINDOW_SECONDS = 3600;
    static final String NOTE_COUNTED = "monogate.counted";

    private final int serverPerIpPerHour;
    private final int serverPerSubnetPerHour;

    GuardAuthenticator(int serverPerIpPerHour, int serverPerSubnetPerHour) {
        this.serverPerIpPerHour = serverPerIpPerHour;
        this.serverPerSubnetPerHour = serverPerSubnetPerHour;
    }

    @Override
    public void authenticate(AuthenticationFlowContext context) {
        AuthenticatorConfigModel model = context.getAuthenticatorConfig();
        Map<String, String> config = model == null ? null : model.getConfig();

        if (Limits.flag(config, GuardFactory.CLOSED)) {
            context.getEvent().error("monogate_closed");
            deny(context, "monogateClosed", Response.Status.FORBIDDEN);
            return;
        }

        if (context.getAuthenticationSession().getAuthNote(NOTE_COUNTED) == null) {
            String ip = context.getConnection().getRemoteAddr();
            int perIp = Limits.effective(serverPerIpPerHour, Limits.intValue(config, GuardFactory.MAX_PER_IP));
            int perSubnet = Limits.effective(serverPerSubnetPerHour, Limits.intValue(config, GuardFactory.MAX_PER_SUBNET));
            if (!allow(context, "ip", ip, perIp) || !allow(context, "net", Subnets.of(ip), perSubnet)) {
                context.getEvent().error("monogate_rate_limited");
                deny(context, "monogateTooMany", Response.Status.TOO_MANY_REQUESTS);
                return;
            }
            context.getAuthenticationSession().setAuthNote(NOTE_COUNTED, "true");
        }
        context.success();
    }

    private boolean allow(AuthenticationFlowContext context, String scope, String id, int limit) {
        if (limit <= 0) {
            return true;
        }
        long hour = Time.currentTime() / WINDOW_SECONDS;
        String key = "monogate:" + scope + ":" + context.getRealm().getId() + ":" + id + ":" + hour;
        SingleUseObjectProvider store = context.getSession().singleUseObjects();
        Map<String, String> notes = store.get(key);
        int seen = notes == null ? 0 : Limits.intValue(notes, "n");
        if (seen >= limit) {
            return false;
        }
        store.put(key, WINDOW_SECONDS, Map.of("n", String.valueOf(seen + 1)));
        return true;
    }

    private void deny(AuthenticationFlowContext context, String message, Response.Status status) {
        Response page = context.form().setError(message).createErrorPage(status);
        context.failure(AuthenticationFlowError.ACCESS_DENIED, page);
    }

    @Override
    public void action(AuthenticationFlowContext context) {
        authenticate(context);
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
