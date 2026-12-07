import java.util.HashSet;
import java.util.Set;
final class ClockRegressionException extends IllegalArgumentException {
    private static final long serialVersionUID=1L;
    ClockRegressionException(String message){super(message);}
}

final class PeriodicMonitor {
    private static final long PERIOD_SECONDS=60;
    private long lastTick=-1;
    private long lastScan=-1;
    private final Set<String> processed=new HashSet<>();

    boolean shouldScan(long now) {
        if (now<0) throw new ClockRegressionException("Time can't be negative");
        if (lastTick>=0 && now<lastTick) {
            throw new ClockRegressionException("Clock moved backwards: "+now+" is below previous tick "+lastTick);
        }
        lastTick = now;
        if (lastScan==-1 || now-lastScan>=PERIOD_SECONDS) {
            lastScan=now;
            return true;
        }
        return false;
    }

    boolean wasProcessed(WorkItem item) {
        return processed.contains(item.key());
    }

    void markProcessed(WorkItem item) {
        processed.add(item.key());
    }

    void allowRetry(String bookingId) {
        Set<String> remaining=new HashSet<>();
        for (String key:processed) {
            if (!key.startsWith(bookingId+":"))remaining.add(key);
        }
        processed.clear();
        processed.addAll(remaining);
    }
}
