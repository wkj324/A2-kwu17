/**
 * Small console logging helper.
 *
 * <p>The console is the only window into the running system, so every method that
 * changes something prints through this class. The methods are {@code synchronized}
 * because from Part 8 several attraction threads log at the same time; the lock stops
 * two lines being mixed on one row of output.</p>
 */
public final class Log {

    /** Utility class: not meant to be instantiated. */
    private Log() {
    }

    /**
     * Prints one line to the console.
     *
     * @param message the text to print
     */
    public static synchronized void info(String message) {
        System.out.println(message);
    }

    /**
     * Prints a banner that marks the start of one of the eight parts.
     *
     * @param title the title of the part
     */
    public static void section(String title) {
        System.out.println();
        System.out.println("=".repeat(84));
        System.out.println(title);
        System.out.println("=".repeat(84));
    }
}