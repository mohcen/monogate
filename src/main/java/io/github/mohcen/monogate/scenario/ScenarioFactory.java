package io.github.mohcen.monogate.scenario;

import io.github.mohcen.monogate.support.Props;
import io.github.mohcen.monogate.support.Step;
import io.github.mohcen.monogate.support.StepFactory;
import java.util.List;
import org.keycloak.authentication.AuthenticationFlowContext;
import org.keycloak.authentication.Authenticator;
import org.keycloak.models.KeycloakSession;
import org.keycloak.provider.ProviderConfigProperty;

public class ScenarioFactory extends StepFactory {

    public static final String ID = "monogate-scenario";
    static final String SCENARIOS = "scenarios";

    private static final Step STEP = new Step("scenario") {
        @Override
        protected void show(AuthenticationFlowContext context, Settings settings) {
            context.getEvent().detail("monogate_scenario", settings.scenarioName());
            context.success();
        }
    };

    public ScenarioFactory() {
        super(ID, "scenarios", "Gives each app its own sign-up settings. Put it first in the registration flow.");
    }

    @Override
    public Authenticator create(KeycloakSession session) {
        return STEP;
    }

    @Override
    public List<ProviderConfigProperty> getConfigProperties() {
        return new Props()
                .json(SCENARIOS, "Scenarios", "JSON object: scenario name to clients and step settings. See the readme.")
                .list();
    }
}
