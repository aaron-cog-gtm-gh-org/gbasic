package org.gbasic.migration.runtime;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class GbFunction {
    public record Name(String function, String library) {
        public Name {
            Objects.requireNonNull(function);
        }
    }

    @FunctionalInterface
    public interface Body {
        Object call(Invocation invocation);
    }

    public static final class Invocation {
        private final Map<String, ?> receiver;
        private final List<Object> arguments;

        private Invocation(Map<String, ?> receiver, Object[] arguments) {
            this.receiver = receiver;
            this.arguments = List.of(arguments);
        }

        public Object argument(int index) {
            return arguments.get(index);
        }

        public Map<String, ?> receiver() {
            if (receiver == null) {
                throw new IllegalStateException("this is only bound inside a method call");
            }
            return receiver;
        }
    }

    private final Name name;
    private final int arity;
    private final Body body;
    private final Map<String, ?> context;

    public GbFunction(Name name, int arity, Body body) {
        this(name, arity, body, null);
    }

    private GbFunction(Name name, int arity, Body body, Map<String, ?> context) {
        this.name = Objects.requireNonNull(name);
        this.arity = arity;
        this.body = Objects.requireNonNull(body);
        this.context = context;
    }

    public Name name() {
        return name;
    }

    public String type() {
        return "function";
    }

    public boolean isBound() {
        return context != null;
    }

    public GbFunction bind(Map<String, ?> receiver) {
        return new GbFunction(name, arity, body, Objects.requireNonNull(receiver));
    }

    public Object invoke(Object... args) {
        return invokeWith(context, args);
    }

    public static Object invokeMethod(Map<String, ?> receiver, String field, Object... args) {
        if (!(receiver.get(field) instanceof GbFunction method)) {
            throw new IllegalArgumentException("Not a function field: " + field);
        }
        return method.invokeWith(receiver, args);
    }

    private Object invokeWith(Map<String, ?> receiver, Object[] args) {
        if (args.length != arity) {
            throw new IllegalArgumentException(name.function() + " expects " + arity + " arguments");
        }
        return body.call(new Invocation(receiver, args));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof GbFunction fn && name.equals(fn.name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public String toString() {
        return "<function " + name.function() + ">";
    }
}
