package io.github.mohcen.monogate.scenario;

import io.github.mohcen.monogate.scenario.Scenarios.Scenario;
import io.github.mohcen.monogate.support.Limits;
import java.util.Map;
import java.util.Optional;
import org.keycloak.models.AuthenticationExecutionModel;
import org.keycloak.models.AuthenticationFlowModel;
import org.keycloak.models.AuthenticatorConfigModel;
import org.keycloak.models.ClientModel;
import org.keycloak.models.RealmModel;

public final class Settings {

    public static final String CLIENT_ATTRIBUTE = "monogate.scenario";

    private final Scenario scenario;
    private final boolean skipped;
    private final Map<String, String> values;

    private Settings(Scenario scenario, boolean skipped, Map<String, String> values) {
        this.scenario = scenario;
        this.skipped = skipped;
        this.values = values;
    }

    public static Settings of(RealmModel realm, ClientModel client, String step, AuthenticatorConfigModel own) {
        Scenario scenario = scenario(realm, client);
        return new Settings(scenario, scenario.skips(step), scenario.merge(step, own == null ? null : own.getConfig()));
    }

    public static Scenario scenario(RealmModel realm, ClientModel client) {
        String json = registrationStep(realm, ScenarioFactory.ID)
                .map(e -> config(realm, e))
                .map(c -> c.get(ScenarioFactory.SCENARIOS))
                .orElse(null);
        return Scenarios.parse(json).pick(client.getClientId(), client.getAttribute(CLIENT_ATTRIBUTE));
    }

    public static Optional<AuthenticationExecutionModel> registrationStep(RealmModel realm, String providerId) {
        AuthenticationFlowModel flow = realm.getRegistrationFlow();
        return flow == null ? Optional.empty() : find(realm, flow.getId(), providerId);
    }

    public static Map<String, String> config(RealmModel realm, AuthenticationExecutionModel execution) {
        AuthenticatorConfigModel config = execution.getAuthenticatorConfig() == null ? null
                : realm.getAuthenticatorConfigById(execution.getAuthenticatorConfig());
        return config == null || config.getConfig() == null ? Map.of() : config.getConfig();
    }

    private static Optional<AuthenticationExecutionModel> find(RealmModel realm, String flowId, String providerId) {
        return realm.getAuthenticationExecutionsStream(flowId)
                .filter(e -> e.getRequirement() != AuthenticationExecutionModel.Requirement.DISABLED)
                .toList().stream()
                .map(e -> e.isAuthenticatorFlow() ? find(realm, e.getFlowId(), providerId)
                        : Optional.of(e).filter(x -> providerId.equals(x.getAuthenticator())))
                .flatMap(Optional::stream)
                .findFirst();
    }

    public String scenarioName() {
        return scenario.name();
    }

    public boolean skipped() {
        return skipped;
    }

    public Map<String, String> values() {
        return values;
    }

    public String get(String key) {
        String value = values.get(key);
        return value == null || value.isBlank() ? null : value.trim();
    }

    public boolean flag(String key) {
        return Limits.flag(values, key);
    }

    public int number(String key, int fallback) {
        int value = Limits.intValue(values, key);
        return value > 0 ? value : fallback;
    }
}
