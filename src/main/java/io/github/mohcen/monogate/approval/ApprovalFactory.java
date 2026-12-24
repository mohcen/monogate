package io.github.mohcen.monogate.approval;

import io.github.mohcen.monogate.rules.Targets;
import io.github.mohcen.monogate.scenario.Settings;
import io.github.mohcen.monogate.support.Props;
import io.github.mohcen.monogate.support.Step;
import io.github.mohcen.monogate.support.StepFactory;
import java.util.List;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.Authenticator;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.UserModel;
import org.keycloak.provider.ProviderConfigProperty;

public class ApprovalFactory extends StepFactory {

    public static final String ID = "monogate-approval";
    private static final String EVERYONE = "everyone";
    private static final String NOTE_ASKED = "monogate.approvalAsked";

    private static final Step STEP = new Step("approval") {
        @Override
        protected void show(AuthenticationFlowContext context, Settings settings) {
            UserModel user = context.getUser();
            if (settings.flag(EVERYONE) && note(context, NOTE_ASKED) == null) {
                Targets.hold(user);
            }
            note(context, NOTE_ASKED, "true");
            if (user.isEnabled()) {
                context.success();
                return;
            }
            context.forceChallenge(context.form().setInfo("monogatePending").createInfoPage());
        }

        @Override
        public boolean requiresUser() {
            return true;
        }
    };

    public ApprovalFactory() {
        super(ID, "approval", "Holds new users until an admin enables them. Put it after the registration form.");
    }

    @Override
    public Authenticator create(KeycloakSession session) {
        return STEP;
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return new Props()
                .flag(EVERYONE, "Everyone", "Off: only users held by a require-approval rule.", true)
                .list();
    }
}
