import com.cosmocraft.trading_cells.feature.logistics.domain.model.ExtractionSchedule;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;
import java.util.PriorityQueue;

/** Paired local benchmark of the original queue and the actual production scheduler. */
public final class ExtractionScheduleBenchmark {
    private static final int TICKS = 256;
    private static final int VISITS_PER_TICK = 64;
    private static final int WARMUPS = 12;
    private static final int ROUNDS = 31;
    private static final Key[] KEYS = new Key[4096];

    static {
        for (int index = 0; index < KEYS.length; index++) {
            KEYS[index] = new Key(index, index % 4);
        }
    }

    private ExtractionScheduleBenchmark() {
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.ROOT);
        long reference = workload(false);
        if (reference != workload(true)) {
            throw new AssertionError("Initial queue workloads differ");
        }
        for (int warmup = 0; warmup < WARMUPS; warmup++) {
            verify(reference, workload(false), workload(true));
        }
        long[] baseline = new long[ROUNDS];
        long[] candidate = new long[ROUNDS];
        for (int round = 0; round < ROUNDS; round++) {
            boolean candidateFirst = round % 2 == 1;
            long start = System.nanoTime();
            long first = workload(candidateFirst);
            long firstTime = System.nanoTime() - start;
            start = System.nanoTime();
            long second = workload(!candidateFirst);
            long secondTime = System.nanoTime() - start;
            verify(reference, first, second);
            baseline[round] = candidateFirst ? secondTime : firstTime;
            candidate[round] = candidateFirst ? firstTime : secondTime;
        }
        Arrays.sort(baseline);
        Arrays.sort(candidate);
        double before = baseline[ROUNDS / 2] / 1_000_000.0;
        double after = candidate[ROUNDS / 2] / 1_000_000.0;
        System.out.printf("initial_entries,legacy_ms,candidate_ms,improvement_percent%n");
        System.out.printf("%d,%.6f,%.6f,%.2f%n", 1024 + 4096, before, after,
                100.0 * (before - after) / before);
    }

    private static void verify(long expected, long first, long second) {
        if (expected != first || expected != second) {
            throw new AssertionError("Queue ordering, cancellations or rescheduling diverged");
        }
    }

    private static long workload(boolean candidate) {
        return 31 * run(candidate ? new ActualQueue() : new LegacyQueue(), 1024)
                + run(candidate ? new ActualQueue() : new LegacyQueue(), 4096);
    }

    private static long run(Schedule queue, int count) {
        long checksum = 1;
        for (int index = 0; index < count; index++) {
            queue.add(KEYS[index], index % 20);
        }
        for (int tick = 0; tick < TICKS; tick++) {
            if (tick % 31 == 0) {
                int from = (tick * 13) % (count - 16);
                queue.cancel(from, from + 16);
                for (int index = from; index < from + 16; index++) {
                    queue.add(KEYS[index], tick);
                }
            }
            int scheduled = queue.size();
            for (int operation = 0; operation < scheduled && operation < VISITS_PER_TICK; operation++) {
                Key key = queue.poll(tick);
                if (key == null) {
                    break;
                }
                checksum = checksum * 31 + key.pipe() * 4 + key.face();
                queue.add(key, tick + 1 + key.face() * 5);
            }
            checksum = checksum * 31 + queue.size();
        }
        return checksum;
    }

    private record Key(int pipe, int face) {
    }

    private interface Schedule {
        void add(Key key, long due);
        void cancel(int from, int until);
        Key poll(long now);
        int size();
    }

    private static final class LegacyQueue implements Schedule {
        private record Entry(Key key, long due, long sequence) {
        }
        private final PriorityQueue<Entry> queue = new PriorityQueue<>(
                Comparator.comparingLong(Entry::due).thenComparingLong(Entry::sequence));
        private long sequence;

        public void add(Key key, long due) {
            queue.add(new Entry(key, due, sequence++));
        }

        public void cancel(int from, int until) {
            queue.removeIf(entry -> entry.key().pipe() >= from && entry.key().pipe() < until);
        }

        public Key poll(long now) {
            return queue.isEmpty() || queue.peek().due() > now ? null : queue.remove().key();
        }

        public int size() {
            return queue.size();
        }
    }

    private static final class ActualQueue implements Schedule {
        private final ExtractionSchedule<Key> queue = new ExtractionSchedule<>();

        public void add(Key key, long due) {
            queue.schedule(key, due);
        }

        public void cancel(int from, int until) {
            queue.removeMatching(key -> key.pipe() >= from && key.pipe() < until);
        }

        public Key poll(long now) {
            return queue.pollDue(now);
        }

        public int size() {
            return queue.size();
        }
    }
}
