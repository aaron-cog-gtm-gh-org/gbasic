package org.gbasic.migration.runtime;

/**
 * The program-wide {@code error} value behind {@code on error goto next} / {@code goto label}.
 *
 * <ul>
 *   <li>{@link #caught} records an error under {@code on error goto next}: it is UNACKNOWLEDGED
 *       until {@code if error then} tests it. A second error while one is unacknowledged is not
 *       caught; it is rethrown (the source runtime stops the program).</li>
 *   <li>{@link #jumped} records an error a {@code goto label} handler took: the jump acknowledges
 *       it, so {@code if error} is false while the details stay readable.</li>
 *   <li>{@link #check} is {@code if error}: true for an unacknowledged error, and testing it
 *       acknowledges it.</li>
 *   <li>{@link #clear} is {@code error.clear()}.</li>
 * </ul>
 * With no error recorded the detail readers return {@code ""} and {@code 0}.
 */
public final class GbErrorState {
    private GbError current;
    private boolean unacknowledged;

    public void caught(GbError error) {
        if (unacknowledged) {
            throw error;
        }
        current = error;
        unacknowledged = true;
    }

    public void jumped(GbError error) {
        current = error;
        unacknowledged = false;
    }

    public boolean check() {
        boolean was = unacknowledged;
        unacknowledged = false;
        return was;
    }

    public void clear() {
        current = null;
        unacknowledged = false;
    }

    public String message() {
        return current == null ? "" : current.getMessage();
    }

    public long code() {
        return current == null ? 0 : current.code();
    }

    public String source() {
        return current == null ? "" : current.source();
    }

    public long line() {
        return current == null ? 0 : current.line();
    }

    public long column() {
        return current == null ? 0 : current.column();
    }
}
