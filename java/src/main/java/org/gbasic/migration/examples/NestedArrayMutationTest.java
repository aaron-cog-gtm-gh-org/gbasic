package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

import java.util.ArrayList;
import java.util.List;

public final class NestedArrayMutationTest {
    private NestedArrayMutationTest() {}

    public static void main(String[] args) {
        var state = new State("first");
        state.append("second");
        GbPrint.print(state.size());
        GbPrint.print(state.itemAt(1));

        String first = state.takeFirst();
        GbPrint.print(first);
        GbPrint.print(state.size());
        GbPrint.print(state.changes());
    }

    static final class State {
        private final List<String> items = new ArrayList<>();
        private int changes;

        State(String first) {
            items.add(first);
            onItemsChanged();
        }

        void append(String item) {
            items.add(item);
            onItemsChanged();
        }

        String takeFirst() {
            String first = items.remove(0);
            onItemsChanged();
            return first;
        }

        int size() {
            return items.size();
        }

        String itemAt(int index) {
            return items.get(index);
        }

        int changes() {
            return changes;
        }

        private void onItemsChanged() {
            changes++;
        }
    }
}
