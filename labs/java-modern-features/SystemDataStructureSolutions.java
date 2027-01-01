import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

final class SystemDataStructureSolutions {
    public static void main(String[] args) {
        checkDependencyImpact();
        checkAutocomplete();
        checkRecentHistory();
        checkAudience();
        System.out.println("All system data structure checks passed.");
    }

    private static void checkDependencyImpact() {
        var dependencies = Map.of(
            "Checkout", List.of("Pricing"),
            "Reports", List.of("Pricing"),
            "Web", List.of("Checkout", "Reports"),
            "Audit", List.of("Web"),
            "Pricing", List.of("Audit"),
            "Standalone", List.<String>of()
        );
        var consumers = reverse(dependencies);

        expect(Set.of("Checkout", "Reports", "Web", "Audit"), impacted("Pricing", consumers));
        expect(Set.of(), impacted("Standalone", consumers));
        expect(Set.of(), impacted("Unknown", consumers));
    }

    private static Map<String, List<String>> reverse(Map<String, List<String>> dependencies) {
        Map<String, List<String>> consumers = new HashMap<>();
        dependencies.forEach((consumer, upstream) -> {
            for (String dependency : upstream) {
                consumers.computeIfAbsent(dependency, key -> new ArrayList<>()).add(consumer);
            }
        });
        return consumers;
    }

    private static Set<String> impacted(String changed, Map<String, List<String>> consumers) {
        var visited = new HashSet<String>();
        var pending = new ArrayDeque<String>();
        visited.add(changed);
        pending.addLast(changed);

        while (!pending.isEmpty()) {
            String dependency = pending.removeFirst();
            for (String consumer : consumers.getOrDefault(dependency, List.of())) {
                if (visited.add(consumer)) {
                    pending.addLast(consumer);
                }
            }
        }

        visited.remove(changed);
        return visited;
    }

    private static void checkAutocomplete() {
        var trie = new Autocomplete();
        for (String term : List.of("cart", "camera", "case", "cam", "cable", "dog", "camera")) {
            trie.add(term);
        }

        expect(List.of("cable", "cam", "camera"), trie.suggest("ca", 3));
        expect(List.of("cam", "camera"), trie.suggest("cam", 5));
        expect(List.of("cart"), trie.suggest("cart", 5));
        expect(List.of(), trie.suggest("cat", 3));
        expect(List.of(), trie.suggest("ca", 0));
        expect(List.of("cable"), trie.suggest("", 1));
    }

    private static final class Autocomplete {
        private final Node root = new Node();

        void add(String term) {
            Node node = root;
            for (int i = 0; i < term.length(); i++) {
                node = node.children.computeIfAbsent(term.charAt(i), key -> new Node());
            }
            node.terminal = true;
        }

        List<String> suggest(String prefix, int limit) {
            if (limit < 0) {
                throw new IllegalArgumentException("limit must be nonnegative");
            }
            if (limit == 0) {
                return List.of();
            }

            Node node = root;
            for (int i = 0; i < prefix.length(); i++) {
                node = node.children.get(prefix.charAt(i));
                if (node == null) {
                    return List.of();
                }
            }

            var results = new ArrayList<String>();
            collect(node, new StringBuilder(prefix), limit, results);
            return List.copyOf(results);
        }

        private static void collect(Node node, StringBuilder term, int limit, List<String> results) {
            if (node.terminal) {
                results.add(term.toString());
            }
            for (var edge : node.children.entrySet()) {
                if (results.size() == limit) {
                    return;
                }
                term.append(edge.getKey().charValue());
                collect(edge.getValue(), term, limit, results);
                term.setLength(term.length() - 1);
            }
        }

        private static final class Node {
            private final Map<Character, Node> children = new TreeMap<>();
            private boolean terminal;
        }
    }

    private static void checkRecentHistory() {
        var history = new RecentHistory(3);
        expect(List.of(), history.snapshot());
        history.append("A");
        history.append("B");
        var saved = history.snapshot();

        for (String event : List.of("C", "D", "E", "F")) {
            history.append(event);
        }
        expect(List.of("D", "E", "F"), history.snapshot());
        expect(List.of("A", "B"), saved);

        history.append("G");
        expect(List.of("E", "F", "G"), history.snapshot());

        var single = new RecentHistory(1);
        single.append("first");
        single.append("latest");
        expect(List.of("latest"), single.snapshot());
    }

    private static final class RecentHistory {
        private final String[] slots;
        private int nextWrite;
        private int size;

        RecentHistory(int capacity) {
            if (capacity <= 0) {
                throw new IllegalArgumentException("capacity must be positive");
            }
            slots = new String[capacity];
        }

        void append(String event) {
            slots[nextWrite] = Objects.requireNonNull(event);
            nextWrite = (nextWrite + 1) % slots.length;
            size = Math.min(size + 1, slots.length);
        }

        List<String> snapshot() {
            var events = new ArrayList<String>(size);
            int index = Math.floorMod(nextWrite - size, slots.length);
            for (int remaining = size; remaining > 0; remaining--) {
                events.add(slots[index]);
                index = (index + 1) % slots.length;
            }
            return List.copyOf(events);
        }
    }

    private static void checkAudience() {
        var eligible = bits(1, 3, 4, 7);
        var optedIn = bits(2, 3, 4, 7);
        var excluded = bits(4, 8);

        expect(List.of(3, 7), audience(eligible, optedIn, excluded));
        expect(List.of(3, 4, 7), audience(eligible, optedIn, new BitSet()));
        expect(List.of(), audience(eligible, new BitSet(), excluded));
        expect(bits(1, 3, 4, 7), eligible);
        expect(bits(2, 3, 4, 7), optedIn);
        expect(bits(4, 8), excluded);
    }

    private static List<Integer> audience(BitSet eligible, BitSet optedIn, BitSet excluded) {
        var recipients = (BitSet) eligible.clone();
        recipients.and(optedIn);
        recipients.andNot(excluded);
        return recipients.stream().boxed().toList();
    }

    private static BitSet bits(int... ids) {
        var bits = new BitSet();
        for (int id : ids) {
            bits.set(id);
        }
        return bits;
    }

    private static void expect(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }
}
