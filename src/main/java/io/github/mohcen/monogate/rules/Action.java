package io.github.mohcen.monogate.rules;

import io.github.mohcen.monogate.support.ConfigException;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record Action(Type type, String argument) {

    private static final Pattern VARIABLE = Pattern.compile("\\$\\{([a-z]+)(?:\\(([^)}]+)\\))?}");

    public enum Type {
        JOIN_GROUP(true), GRANT_ROLE(true), SET_ATTR(true), ADD_ACTION(true), REMOVE_ACTION(true),
        SET_EMAIL_VERIFIED(false), REQUIRE_APPROVAL(false), REJECT(false);

        final boolean needsArgument;

        Type(boolean needsArgument) {
            this.needsArgument = needsArgument;
        }
    }

    static Action parse(String text) {
        int colon = text.indexOf(':');
        String name = (colon < 0 ? text : text.substring(0, colon)).trim();
        String argument = colon < 0 ? "" : text.substring(colon + 1).trim();
        Type type;
        try {
            type = Type.valueOf(name.replace('-', '_').toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ConfigException("unknown action " + name);
        }
        if (type.needsArgument == argument.isEmpty()) {
            throw new ConfigException("action " + name + (argument.isEmpty() ? " needs a value" : " takes no value"));
        }
        if (type == Type.SET_ATTR && argument.indexOf('=') < 1) {
            throw new ConfigException("set-attr needs name=value");
        }
        Matcher matcher = VARIABLE.matcher(argument);
        while (matcher.find()) {
            String field = matcher.group(1);
            boolean known = (matcher.group(2) == null ? Condition.Parser.PLAIN : Condition.Parser.WITH_ARGUMENT).contains(field);
            if (!known) {
                throw new ConfigException("unknown variable " + matcher.group());
            }
            if ((type == Type.JOIN_GROUP || type == Type.GRANT_ROLE)
                    && List.of("attr", "username", "email").contains(field)) {
                throw new ConfigException(name + " cannot use the user input " + matcher.group());
            }
        }
        return new Action(type, argument);
    }

    Action resolve(Facts facts) {
        Matcher matcher = VARIABLE.matcher(argument);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            List<String> values = facts.values(matcher.group(1), matcher.group(2));
            matcher.appendReplacement(out, Matcher.quoteReplacement(values.isEmpty() || values.get(0) == null ? "" : values.get(0)));
        }
        matcher.appendTail(out);
        return new Action(type, out.toString());
    }
}
