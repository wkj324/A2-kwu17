import java.util.concurrent.atomic.AtomicInteger;

/**
 * A ride, for example a roller coaster or a merry-go-round.
 *
 * <p>A ride adds two things to {@link Attraction}: the rule that it only runs when there
 * is somebody to serve, and the ability to be inspected. Inspection is added by
 * implementing {@link Inspectable}; because a ride is also an attraction, staff can both
 * run it and close it for a safety check.</p>
 */
public class Ride extends Attraction implements Inspectable {

    private final InspectionRecord inspection = new InspectionRecord();

    /** Set to {@code false} when the last inspection failed, until the ride is fixed. */
    private boolean serviceable = true;

    /**
     * Creates a ride.
     *
     * @param id                 the unique identifier
     * @param name               the name shown to visitors
     * @param seatsPerCycle      how many visitors one dispatch can carry
     * @param parkServiceCounter the park-wide counter of visitors served
     */
    public Ride(String id, String name, int seatsPerCycle, AtomicInteger parkServiceCounter) {
        super(id, name, seatsPerCycle, parkServiceCounter);
    }

    /**
     * A ride only runs when it is open, has an operator and somebody is waiting.
     *
     * @return {@code null} when the ride may run, otherwise the reason it may not
     */
    @Override
    protected String refusalReason() {
        if (inspection.isUnderInspection()) {
            return "it is closed for inspection";
        }
        if (!serviceable) {
            return "its last inspection failed and it is waiting for repair";
        }
        if (!hasOperator()) {
            return "no operator has been assigned";
        }
        if (getWaitingCount() == 0) {
            return "nobody is waiting in the queue";
        }
        return null;
    }

    /**
     * Closes the ride for inspection.
     *
     * @param staffName the staff member carrying out the inspection
     */
    @Override
    public void startInspection(String staffName) {
        inspection.begin(staffName);
        Log.info("   " + getName() + " is now CLOSED for inspection by " + staffName);
    }

    /**
     * Reopens the ride and records the outcome.
     *
     * @param staffName the staff member carrying out the inspection
     * @param passed    {@code true} when the ride passed
     */
    @Override
    public void completeInspection(String staffName, boolean passed) {
        inspection.finish(staffName, passed);
        serviceable = passed;
        Log.info("   " + getName() + " is " + (passed ? "OPEN again" : "still CLOSED (out of service)"));
    }

    /**
     * Reports whether the ride is closed for inspection.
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
}