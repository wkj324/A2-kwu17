/**
 * The inspection state shared by every inspectable item.
 *
 * <p>{@code Ride} already extends {@code Attraction} and {@code Toilet} extends nothing,
 * so the two cannot share a superclass. They can, however, share a small helper object:
 * both hold an {@code InspectionRecord} as a field and delegate to it. This is
 * composition - reusing behaviour without inheritance - and it keeps the inspection state
 * and its rules in one place.</p>
 */
public class InspectionRecord {

    private boolean underInspection;
    private String inspector = "nobody";
    private int completedInspections;
    private String lastOutcome = "no inspection recorded";

    /**
     * Marks the item as closed for inspection.
     *
     * @param staffName the staff member starting the inspection
     * @throws IllegalStateException if an inspection is already under way
     */
    public void begin(String staffName) {
        if (underInspection) {
            throw new IllegalStateException("an inspection is already under way (" + inspector + ")");
        }
        underInspection = true;
        inspector = staffName;
    }

    /**
     * Records the outcome and reopens the item.
     *
     * @param staffName the staff member finishing the inspection
     * @param passed    {@code true} when the item passed
     * @throws IllegalStateException if no inspection is under way
     */
    public void finish(String staffName, boolean passed) {
        if (!underInspection) {
            throw new IllegalStateException("no inspection is under way");
        }
        underInspection = false;
        inspector = "nobody";
        completedInspections++;
        lastOutcome = (passed ? "PASSED" : "FAILED") + " by " + staffName;
    }

    /**
     * Reports whether the item is currently closed for inspection.
     *
     * @return {@code true} while the item is closed
     */
    public boolean isUnderInspection() {
        return underInspection;
    }

    /**
     * Returns how many inspections have been completed.
     *
     * @return the number of completed inspections
     */
    public int getCompletedInspections() {
        return completedInspections;
    }

    /**
     * Returns a short summary of the inspection history.
     *
     * @return the summary text
     */
    public String getSummary() {
        return completedInspections + " inspection(s) completed, last outcome: " + lastOutcome;
    }
}