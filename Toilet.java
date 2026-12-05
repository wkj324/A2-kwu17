/**
 * A park facility that is not an attraction but must still be inspected: the toilet.
 *
 * <p>A toilet has no queue, no operator and no cycle, so it cannot extend
 * {@link Attraction}. It shares no ancestor with a ride either. What it does share is the
 * ability to be inspected, and that is expressed with the {@link Inspectable} interface,
 * which lets {@code Staff.startInspection} accept a ride and a toilet without knowing
 * which one it has been given.</p>
 */
public class Toilet implements Inspectable {

    private final String id;
    private final String name;
    private final InspectionRecord inspection = new InspectionRecord();

    /**
     * Creates a toilet.
     *
     * @param id   the unique identifier, for example "F01"
     * @param name the name shown on the park map
     */
    public Toilet(String id, String name) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("facility id must not be blank");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("facility name must not be blank");
        }
        this.id = id.trim();
        this.name = name.trim();
    }

    /**
     * Returns the identifier.
     *
     * @return the identifier
     */
    @Override
    public String getId() {
        return id;
    }

    /**
     * Returns the name.
     *
     * @return the name shown on the park map
     */
    @Override
    public String getName() {
        return name;
    }

    /**
     * Closes the toilet for cleaning or maintenance.
     *
     * @param staffName the staff member carrying out the inspection
     */
    @Override
    public void startInspection(String staffName) {
        inspection.begin(staffName);
        Log.info("   " + name + " is now CLOSED for inspection by " + staffName);
    }

    /**
     * Reopens the toilet and records the outcome.
     *
     * @param staffName the staff member carrying out the inspection
     * @param passed    {@code true} when the toilet passed
     */
    @Override
    public void completeInspection(String staffName, boolean passed) {
        inspection.finish(staffName, passed);
        Log.info("   " + name + " is " + (passed ? "OPEN again" : "still CLOSED (out of service)"));
    }

    /**
     * Reports whether the toilet is closed for inspection.
     *
     * @return {@code true} while the inspection is under way
     */
    @Override
    public boolean isUnderInspection() {
        return inspection.isUnderInspection();
    }

    /**
     * Returns a short summary of the inspection history.
     *
     * @return the summary text
     */
    @Override
    public String getInspectionSummary() {
        return inspection.getSummary();
    }

    /**
     * Returns a readable one-line description used by {@code println}.
     *
     * @return the formatted description
     */
    @Override
    public String toString() {
        return String.format("Toilet %s | %-22s | %s", id, name, getInspectionSummary());
    }
}