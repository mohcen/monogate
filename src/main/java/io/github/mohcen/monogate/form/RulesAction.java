package io.github.mohcen.monogate.form;

import io.github.mohcen.monogate.invite.InviteAuthenticator;
import io.github.mohcen.monogate.rules.Action;
import io.github.mohcen.monogate.rules.Rules;
import io.github.mohcen.monogate.rules.SignUp;
import io.github.mohcen.monogate.rules.Targets;
import io.github.mohcen.monogate.rules.UserFacts;
import io.github.mohcen.monogate.scenario.Settings;
import io.github.mohcen.monogate.support.Props;
import jakarta.ws.rs.core.MultivaluedMap;
import java.util.List;
import org.keycloak.authentication.FormContext;
import org.keycloak.authentication.ValidationContext;
import org.keycloak.models.UserModel;
import org.keycloak.provider.ProviderConfigProperty;

public class RulesAction extends FormStep {

    public static final String ID = "monogate-rules";
    public static final String RULES = "rules";
    public static final String FIRST_ONLY = "stopOnFirstMatch";

    public RulesAction() {
        super("rules", "rules", "Sets groups, roles, attributes and required actions on the new user. Put it last in the form.");
    }

    @Override
    protected void check(ValidationContext context, Settings settings) {
        UserFacts facts = facts(context, settings);
        List<Action> actions = actions(settings, facts);
        if (Targets.rejects(actions)) {
            refuse(context, "monogate_rule_rejected", null, "monogateRejected");
            return;
        }
        if (facts.invite() != null && !InviteAuthenticator.usable(context.getSession(), context.getRealm(), facts.invite())) {
            refuse(context, "monogate_invite_rejected", null, "monogateInviteInvalid");
            return;
        }
        Targets.check(context.getSession(), context.getRealm(), actions);
        context.success();
    }

    @Override
    protected void apply(FormContext context, Settings settings) {
        UserFacts facts = facts(context, settings);
        UserModel user = context.getUser();
        SignUp.stamp(user, context.getAuthenticationSession(), settings);
        if (facts.invite() != null) {
            user.setSingleAttribute(InviteAuthenticator.ATTRIBUTE, facts.invite().id());
        }
        Targets.apply(context.getSession(), context.getRealm(), user, actions(settings, facts));
        SignUp.announce(context.getSession(), context.getConnection(), context.getAuthenticationSession(), user, settings);
    }

    private static List<Action> actions(Settings settings, UserFacts facts) {
        return Rules.parse(settings.get(RULES)).matching(facts, settings.flag(FIRST_ONLY));
    }

    private static UserFacts facts(FormContext context, Settings settings) {
        MultivaluedMap<String, String> data = context.getHttpRequest().getDecodedFormParameters();
        String email = data.getFirst(UserModel.EMAIL);
        String username = context.getRealm().isRegistrationEmailAsUsername() ? email : data.getFirst(UserModel.USERNAME);
        return new UserFacts(context.getSession(), context.getAuthenticationSession(), settings, null, "form", email, username,
                name -> data.getOrDefault(name, List.of()), null, name -> List.of());
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return new Props()
                .json(RULES, "Rules", "JSON list of {\"if\": condition, \"then\": [actions]}. See the readme.")
                .flag(FIRST_ONLY, "Stop on first match", "Applies only the first rule that matches.", false)
                .list();
    }
}
