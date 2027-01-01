import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

final class CollectionSolutions {
    private static final String STOP = "<stop>";

    public static void main(String[] args) throws Exception {
        lookupBySku();
        reportInFirstSeenOrder();
        findPricingTier();
        exerciseQueue(false);
        exerciseQueue(true);
        System.out.println("All collection checks passed.");
    }

    private static void lookupBySku() {
        Map<String, Integer> stock = new HashMap<>();
        stock.put("B", 4);
        stock.put("A", 9);
        stock.put("B", 6);

        expect(6, stock.get("B"));
        expect(9, stock.get("A"));
        expect(null, stock.get("C"));
        expect(2, stock.size());
    }

    private static void reportInFirstSeenOrder() {
        Map<String, Integer> orderCounts = new LinkedHashMap<>();
        for (String sku : List.of("B", "A", "B", "C")) {
            orderCounts.merge(sku, 1, Integer::sum);
        }

        expect(List.of("B", "A", "C"), List.copyOf(orderCounts.keySet()));
        expect(List.of(2, 1, 1), List.copyOf(orderCounts.values()));
    }

    private static void findPricingTier() {
        NavigableMap<Integer, String> tiers = new TreeMap<>();
        tiers.put(100, "wholesale");
        tiers.put(1, "standard");
        tiers.put(50, "volume");

        expect(null, tiers.floorEntry(0));
        expect(Map.entry(50, "volume"), tiers.floorEntry(75));
        expect(Map.entry(100, "wholesale"), tiers.floorEntry(100));
        expect(List.of(50), List.copyOf(tiers.subMap(50, true, 100, false).keySet()));
        expect(List.of(1, 50, 100), List.copyOf(tiers.keySet()));
    }

    private static void exerciseQueue(boolean startConsumerEarly) throws Exception {
        int capacity = 2;
        List<List<String>> jobsByProducer = List.of(
            List.of("A-1", "A-2"),
            List.of("B-1", "B-2"),
            List.of("C-1", "C-2")
        );
        var pending = new ArrayBlockingQueue<String>(capacity);
        var producersMaySubmit = new CountDownLatch(1);
        var consumerMayTake = new CountDownLatch(1);

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            try {
                var consumer = executor.submit(() -> {
                    consumerMayTake.await();
                    return consume(pending);
                });
                if (startConsumerEarly) {
                    consumerMayTake.countDown();
                }

                var producers = new ArrayList<Future<List<String>>>();
                for (List<String> jobs : jobsByProducer) {
                    producers.add(executor.submit(() -> {
                        producersMaySubmit.await();
                        return submit(pending, jobs);
                    }));
                }
                producersMaySubmit.countDown();

                var acceptedByProducer = new ArrayList<List<String>>();
                for (Future<List<String>> producer : producers) {
                    acceptedByProducer.add(producer.get(5, TimeUnit.SECONDS));
                }

                var accepted = acceptedByProducer.stream().flatMap(List::stream).toList();
                int attempted = jobsByProducer.stream().mapToInt(List::size).sum();
                int rejected = attempted - accepted.size();

                if (!startConsumerEarly) {
                    expect(capacity, accepted.size());
                    expect(attempted - capacity, rejected);
                    consumerMayTake.countDown();
                }

                // All producers have finished, so STOP goes after all accepted jobs.
                if (!pending.offer(STOP, 5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Consumer did not free a queue slot");
                }
                var consumed = consumer.get(5, TimeUnit.SECONDS);
                expect(accepted.stream().sorted().toList(), consumed.stream().sorted().toList());
                for (List<String> producerJobs : acceptedByProducer) {
                    expect(producerJobs, consumed.stream().filter(producerJobs::contains).toList());
                }
                expect(true, pending.isEmpty());

                String mode = startConsumerEarly ? "Consumer running" : "Forced saturation";
                System.out.printf("%s: %d accepted, %d rejected%n", mode, accepted.size(), rejected);
            } finally {
                executor.shutdownNow();
            }
        }
    }

    private static List<String> submit(BlockingQueue<String> pending, List<String> jobs)
            throws InterruptedException {
        var accepted = new ArrayList<String>();
        for (String job : jobs) {
            if (pending.offer(job, 25, TimeUnit.MILLISECONDS)) {
                accepted.add(job);
            }
        }
        return accepted;
    }

    private static List<String> consume(BlockingQueue<String> pending) throws InterruptedException {
        var consumed = new ArrayList<String>();
        while (true) {
            String job = pending.take();
            if (STOP.equals(job)) {
                return consumed;
            }
            consumed.add(job);
        }
    }

    private static void expect(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }
}
