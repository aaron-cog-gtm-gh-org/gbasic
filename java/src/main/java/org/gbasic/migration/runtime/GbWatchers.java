package org.gbasic.migration.runtime;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.UnaryOperator;

/** Synchronous watchers for one program scope. Cells store scalars or immutable value snapshots. */
public final class GbWatchers {
    private static final int EXECUTION_LIMIT = 10_000;

    private final List<Handle> registrations = new ArrayList<>();
    private final Map<String, Handle> named = new HashMap<>();
    private final Deque<Handle> queue = new ArrayDeque<>();
    private boolean draining;
    private int suppressionDepth;

    public final class Cell<T> {
        private final String path;
        private T value;

        private Cell(String path, T initial) {
            this.path = path;
            value = initial;
        }

        public T get() {
            return value;
        }

        public void set(int line, T next) {
            store(path, line, next);
        }

        /** Replace a descendant using a new snapshot, and report the written path, not the root. */
        public void update(String descendant, int line, UnaryOperator<T> update) {
            store(path + "." + descendant, line, update.apply(value));
        }

        private void store(String changedPath, int line, T next) {
            T previous = value;
            value = next;
            if (suppressionDepth == 0 && !registrations.isEmpty() && !Objects.equals(previous, next)) {
                for (Handle handle : registrations) {
                    if (handle.targets.stream().anyMatch(target -> overlaps(target, changedPath))) {
                        enqueue(handle);
                    }
                }
                drain(line);
            }
        }
    }

    public <T> Cell<T> cell(String path, T initial) {
        return new Cell<>(path, initial);
    }

    public static final class Handle {
        private final String name;
        private final List<String> targets;
        private final Runnable body;
        private boolean pending;

        private Handle(String name, List<String> targets, Runnable body) {
            this.name = name;
            this.targets = targets;
            this.body = body;
        }

        public String name() {
            return name;
        }

        public List<String> targets() {
            return targets;
        }

        @Override
        public String toString() {
            return name == null ? "<watcher>" : "<watcher " + name + ">";
        }
    }

    public static final class CycleError extends RuntimeException {
        private final int line;

        private CycleError(int line) {
            super("watcher cycle exceeded " + EXECUTION_LIMIT + " executions in one drain cycle");
            this.line = line;
        }

        public int code() {
            return 1005;
        }

        public String source() {
            return "watcher";
        }

        public int line() {
            return line;
        }
    }

    public Handle watch(int line, Runnable body, String... targets) {
        return register(null, line, body, targets);
    }

    public Handle watch(String name, int line, Runnable body, String... targets) {
        unwatch(named.get(name));
        return register(name, line, body, targets);
    }

    private Handle register(String name, int line, Runnable body, String... targets) {
        Handle handle = new Handle(name, List.of(targets), body);
        registrations.add(handle);
        if (name != null) {
            named.put(name, handle);
        }
        enqueue(handle);
        drain(line);
        return handle;
    }

    public void unwatch(Handle handle) {
        if (registrations.remove(handle) && handle.name != null) {
            named.remove(handle.name, handle);
        }
    }

    public List<Handle> watchers() {
        return List.copyOf(registrations);
    }

    public void withoutWatchers(Runnable body) {
        suppressionDepth++;
        try {
            body.run();
        } finally {
            suppressionDepth--;
        }
    }

    private static boolean overlaps(String target, String change) {
        return target.equals(change) || target.startsWith(change + ".") || change.startsWith(target + ".");
    }

    private void enqueue(Handle handle) {
        if (!handle.pending) {
            handle.pending = true;
            queue.addLast(handle);
        }
    }

    private void drain(int line) {
        if (draining) {
            return;
        }
        draining = true;
        try {
            int executions = 0;
            while (!queue.isEmpty()) {
                if (++executions > EXECUTION_LIMIT) {
                    throw new CycleError(line);
                }
                Handle handle = queue.removeFirst();
                handle.pending = false;
                if (registrations.contains(handle)) {
                    handle.body.run();
                }
            }
        } finally {
            queue.forEach(handle -> handle.pending = false);
            queue.clear();
            draining = false;
        }
    }
}
