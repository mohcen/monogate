package io.github.mohcen.monogate.invite;

import io.github.mohcen.monogate.invite.Invites.Invite;
import io.github.mohcen.monogate.scenario.Settings;
import io.github.mohcen.monogate.support.Counters;
import io.github.mohcen.monogate.support.Step;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.models.ClientModel;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.utils.FormMessage;
import org.keycloak.sessions.AuthenticationSessionModel;

public class InviteAuthenticator extends Step {

    public static final String ATTRIBUTE = "monogate_invite";
    private static final String NOTE_INVITE = "monogate.invite";
    private static final String TEMPLATE = "monogate-invite.ftl";
    private static final String REQUEST_PARAM = "client_request_param_invite";
    private static final int TRIES_PER_IP_PER_HOUR = 30;

    InviteAuthenticator() {
        super("invite");
    }

    public static Invite accepted(RealmModel realm, AuthenticationSessionModel session) {
        String id = session.getAuthNote(NOTE_INVITE);
        if (id == null || id.isEmpty()) {
            return null;
        }
        ClientModel client = session.getClient();
        return Settings.registrationStep(realm, InviteFactory.ID)
                .map(e -> Settings.of(realm, client, "invite", e.getAuthenticatorConfig() == null ? null
                        : realm.getAuthenticatorConfigById(e.getAuthenticatorConfig())))
                .map(s -> Invites.parse(s.get(InviteFactory.CODES)).byId(id))
                .orElse(null);
    }

    public static boolean usable(KeycloakSession session, RealmModel realm, Invite invite) {
        return invite != null && !invite.expired(LocalDate.now(ZoneOffset.UTC))
                && (invite.maxUses() <= 0 || session.users()
                        .searchForUserByUserAttributeStream(realm, ATTRIBUTE, invite.id())
                        .limit(invite.maxUses()).count() < invite.maxUses());
    }

    @Override
    protected void show(AuthenticationFlowContext context, Settings settings) {
        if (note(context, NOTE_INVITE) != null) {
            context.success();
            return;
        }
        String offered = context.getAuthenticationSession().getClientNote(REQUEST_PARAM);
        page(context, settings, offered == null ? "" : offered, null);
    }

    @Override
    protected void submit(AuthenticationFlowContext context, Settings settings) {
        String typed = context.getHttpRequest().getDecodedFormParameters().getFirst("invite");
        typed = typed == null ? "" : typed.trim();
        if (typed.isEmpty() && settings.flag(InviteFactory.OPTIONAL)) {
            note(context, NOTE_INVITE, "");
            context.success();
            return;
        }
        if (!Counters.allow(context.getSession(), "invite", context.getConnection().getRemoteAddr(), TRIES_PER_IP_PER_HOUR)) {
            context.getEvent().error("monogate_rate_limited");
            page(context, settings, typed, "monogateTooMany");
            return;
        }
        Invite invite = Invites.parse(settings.get(InviteFactory.CODES)).find(typed);
        if (!usable(context.getSession(), context.getRealm(), invite)) {
            context.getEvent().error("monogate_invite_rejected");
            page(context, settings, typed, "monogateInviteInvalid");
            return;
        }
        note(context, NOTE_INVITE, invite.id());
        context.success();
    }

    private void page(AuthenticationFlowContext context, Settings settings, String value, String problem) {
        var form = context.form()
                .setAttribute("monogateInvite", value)
                .setAttribute("monogateOptional", settings.flag(InviteFactory.OPTIONAL));
        if (problem != null) {
            form.addError(new FormMessage("invite", problem));
        }
        context.challenge(form.createForm(TEMPLATE));
    }
}
