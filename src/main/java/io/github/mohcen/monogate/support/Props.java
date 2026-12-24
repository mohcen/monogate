package io.github.mohcen.monogate.support;

import java.util.ArrayList;
import java.util.List;
import org.keycloak.provider.ProviderConfigProperty;

public final class Props {

    private final List<ProviderConfigProperty> list = new ArrayList<>();

    public Props text(String name, String label, String help, String fallback) {
        return add(name, label, help, ProviderConfigProperty.STRING_TYPE, fallback);
    }

    public Props json(String name, String label, String help) {
        return add(name, label, help, ProviderConfigProperty.TEXT_TYPE, null);
    }

    public Props flag(String name, String label, String help, boolean fallback) {
        return add(name, label, help, ProviderConfigProperty.BOOLEAN_TYPE, String.valueOf(fallback));
    }

    public List<ProviderConfigProperty> list() {
        return List.copyOf(list);
    }

    private Props add(String name, String label, String help, String type, String fallback) {
        list.add(new ProviderConfigProperty(name, label, help, type, fallback));
        return this;
    }
}
