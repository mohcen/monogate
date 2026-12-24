package io.github.mohcen.monogate.rules;

import java.util.List;

@FunctionalInterface
public interface Facts {

    List<String> values(String name, String argument);
}
