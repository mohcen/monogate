package io.github.mohcen.monogate.guard;

import io.github.mohcen.monogate.scenario.Settings;
import io.github.mohcen.monogate.support.Counters;
import io.github.mohcen.monogate.support.Limits;
import io.github.mohcen.monogate.support.Step;
import io.github.mohcen.monogate.support.Subnets;
import jakarta.ws.rs.core.Response;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.models.KeycloakSession;

public class GuardAuthenticator extends Step {

    static final String NOTE_COUNTED = "monogate.counted";

    private final int serverPerIpPerHour;
    private final int serverPerSubnetPerHour;

    GuardAuthenticator(int serverPerIpPerHour, int serverPerSubnetPerHour) {
        super("guard");
        this.serverPerIpPerHour = serverPerIpPerHour;
        this.serverPerSubnetPerHour = serverPerSubnetPerHour;
    }

    @Override
    protected void show(AuthenticationFlowContext context, Settings settings) {
        if (settings.flag(GuardFactory.CLOSED)) {
            deny(context, "monogate_closed", "monogateClosed", Response.Status.FORBIDDEN);
            return;
        }
        if (note(context, NOTE_COUNTED) == null) {
            KeycloakSession session = context.getSession();
            String ip = context.getConnection().getRemoteAddr();
            int perIp = Limits.effective(serverPerIpPerHour, settings.number(GuardFactory.MAX_PER_IP, 0));
            int perSubnet = Limits.effective(serverPerSubnetPerHour, settings.number(GuardFactory.MAX_PER_SUBNET, 0));
            if (!Counters.allow(session, "ip", ip, perIp) || !Counters.allow(session, "net", Subnets.of(ip), perSubnet)) {
                deny(context, "monogate_rate_limited", "monogateTooMany", Response.Status.TOO_MANY_REQUESTS);
                return;
            }
            note(context, NOTE_COUNTED, "true");
        }
        context.success();
    }
}
