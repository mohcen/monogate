package io.github.mohcen.monogate.rules;

import io.github.mohcen.monogate.support.ConfigException;
import io.github.mohcen.monogate.support.Globs;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@FunctionalInterface
public interface Condition {

    boolean test(Facts facts);

    static Condition parse(String text) {
        return new Parser(text).parse();
    }

    final class Parser {

        static final Set<String> PLAIN = Set.of("client", "scenario", "email", "domain", "username", "idp", "invite", "source");
        static final Set<String> WITH_ARGUMENT = Set.of("attr", "claim", "invite", "group", "role");

        private static final Pattern TOKEN = Pattern.compile(
                "\\s*(?:(\"[^\"]*\")|(==|!=|[()\\[\\],])|([^\\s\"()\\[\\],=!]+))");

        private final String text;
        private final List<String> tokens = new ArrayList<>();
        private int position;

        Parser(String text) {
            this.text = text == null ? "" : text;
            Matcher matcher = TOKEN.matcher(this.text);
            int end = 0;
            while (matcher.lookingAt()) {
                tokens.add(matcher.group().trim());
                end = matcher.end();
                matcher.region(end, this.text.length());
            }
            if (!this.text.substring(end).isBlank() || tokens.isEmpty()) {
                throw error("cannot be read");
            }
        }

        Condition parse() {
            Condition condition = or();
            if (position < tokens.size()) {
                throw error("has unexpected " + tokens.get(position));
            }
            return condition;
        }

        private Condition or() {
            Condition left = and();
            while (accept("or")) {
                Condition a = left;
                Condition b = and();
                left = f -> a.test(f) || b.test(f);
            }
            return left;
        }

        private Condition and() {
            Condition left = not();
            while (accept("and")) {
                Condition a = left;
                Condition b = not();
                left = f -> a.test(f) && b.test(f);
            }
            return left;
        }

        private Condition not() {
            if (accept("not")) {
                Condition inner = not();
                return f -> !inner.test(f);
            }
            if (accept("(")) {
                Condition inner = or();
                expect(")");
                return inner;
            }
            if (accept("always")) {
                return f -> true;
            }
            return comparison();
        }

        private Condition comparison() {
            String name = next();
            String argument = null;
            if (accept("(")) {
                argument = value();
                expect(")");
            }
            if (!(argument == null ? PLAIN : WITH_ARGUMENT).contains(name)) {
                throw error("has unknown field " + name);
            }
            String key = name;
            String arg = argument;
            if (accept("==")) {
                String wanted = value();
                return f -> any(f.values(key, arg), List.of(wanted));
            }
            if (accept("!=")) {
                String unwanted = value();
                return f -> !any(f.values(key, arg), List.of(unwanted));
            }
            if (accept("in")) {
                expect("[");
                List<String> wanted = new ArrayList<>();
                do {
                    wanted.add(value());
                } while (accept(","));
                expect("]");
                return f -> any(f.values(key, arg), wanted);
            }
            accept("exists");
            return f -> f.values(key, arg).stream().anyMatch(v -> v != null && !v.isBlank());
        }

        private static boolean any(List<String> values, List<String> patterns) {
            return values.stream().anyMatch(v -> patterns.stream().anyMatch(p -> Globs.matches(p, v)));
        }

        private String value() {
            String token = next();
            if (token.startsWith("\"")) {
                return token.substring(1, token.length() - 1);
            }
            if (Set.of("(", ")", "[", "]", ",", "==", "!=").contains(token)) {
                throw error("misses a value before " + token);
            }
            return token;
        }

        private String next() {
            if (position >= tokens.size()) {
                throw error("ends too early");
            }
            return tokens.get(position++);
        }

        private boolean accept(String token) {
            if (position < tokens.size() && tokens.get(position).equals(token)) {
                position++;
                return true;
            }
            return false;
        }

        private void expect(String token) {
            if (!accept(token)) {
                throw error("misses " + token);
            }
        }

        private ConfigException error(String problem) {
            return new ConfigException("condition '" + text + "' " + problem);
        }
    }
}
