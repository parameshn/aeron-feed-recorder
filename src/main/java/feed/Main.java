package feed;

import feed.aeron.Node;
import feed.aeron.Publisher;
import feed.aeron.Replay;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class Main {
    private static final String USAGE = """
        usage: feed-recorder <command> [options]
          node     [--dir archive]
          publish  [--count 100000] [--rate 0] [--seed 1] [--snapshot-every 1000]
          list
          book     [--recording ID] [--at POSITION] [--depth 10]
          candles  [--recording ID] [--from POSITION] [--to POSITION] [--interval-ms 1000]
        The recording defaults to the newest one, and positions to its whole range.""";

    public static void main(String[] args) throws InterruptedException {
        String command = args.length == 0 ? "" : args[0];
        Set<String> allowed = switch (command) {
            case "node" -> Set.of("dir");
            case "publish" -> Set.of("count", "rate", "seed", "snapshot-every");
            case "list" -> Set.of();
            case "book" -> Set.of("recording", "at", "depth");
            case "candles" -> Set.of("recording", "from", "to", "interval-ms");
            default -> null;
        };
        Map<String, String> options = new HashMap<>();
        boolean valid = allowed != null && args.length % 2 == 1;
        for (int i = 1; valid && i < args.length; i += 2) {
            valid = args[i].startsWith("--") && allowed.contains(args[i].substring(2));
            if (valid) {
                options.put(args[i].substring(2), args[i + 1]);
            }
        }
        if (!valid) {
            System.err.println(USAGE);
            System.exit(2);
        }

        switch (command) {
            case "node" -> Node.run(new File(options.getOrDefault("dir", "archive")));
            case "publish" -> Publisher.run(
                number(options, "count", 100_000), number(options, "rate", 0),
                number(options, "seed", 1), Math.toIntExact(number(options, "snapshot-every", 1_000)));
            case "list" -> Replay.list();
            case "book" -> Replay.book(
                number(options, "recording", -1), number(options, "at", Long.MAX_VALUE),
                Math.toIntExact(number(options, "depth", 10)));
            case "candles" -> Replay.candles(
                number(options, "recording", -1), number(options, "from", 0),
                number(options, "to", Long.MAX_VALUE), number(options, "interval-ms", 1_000));
            default -> throw new IllegalStateException(command);
        }
    }

    private static long number(Map<String, String> options, String name, long fallback) {
        String value = options.get(name);
        return value == null ? fallback : Long.parseLong(value);
    }
}
