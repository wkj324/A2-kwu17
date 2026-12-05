/**
 * The job given to a worker thread: run a number of cycles on one attraction.
 *
 * <p>A {@code Runnable} is the unit of work Java threads and thread pools understand, so
 * wrapping the attraction in one keeps the attraction itself free of threading code. The
 * pool can therefore run a ride and a show at the same time without either class knowing
 * anything about threads.</p>
 */
public class AttractionRunner implements Runnable {

    private final Attraction attraction;
    private final int cycles;
    private final long pauseMillis;

    /**
     * Creates the job.
     *
     * @param attraction the attraction to run
     * @param cycles     how many cycles the worker should attempt
     * @param pauseMillis a short pause between cycles, so that two workers visibly interleave
     */
    public AttractionRunner(Attraction attraction, int cycles, long pauseMillis) {
        if (attraction == null) {
            throw new IllegalArgumentException("attraction must not be null");
        }
        if (cycles < 0) {
            throw new IllegalArgumentException("cycles must not be negative: " + cycles);
        }
        this.attraction = attraction;
        this.cycles = cycles;
        this.pauseMillis = pauseMillis;
    }

    /**
     * Runs the requested cycles on the calling thread.
     */
    @Override
    public void run() {
        String worker = Thread.currentThread().getName();
        Log.info("[" + worker + "] started " + cycles + " cycle(s) at " + attraction.describe());
        for (int cycle = 0; cycle < cycles; cycle++) {
            attraction.runCycle();
            try {
                Thread.sleep(pauseMillis);
            } catch (InterruptedException e) {
                // Restore the interrupted flag and stop this worker politely.
                Thread.currentThread().interrupt();
                Log.info("[" + worker + "] was interrupted - stopping early");
                return;
            }
        }
        Log.info("[" + worker + "] finished at " + attraction.describe());
    }
}