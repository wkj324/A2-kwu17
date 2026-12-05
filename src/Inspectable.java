/**
 * The contract shared by everything a staff member can inspect.
 *
 * <p>Inspection is not something only attractions need: a ride must be inspected, a show
 * must not, and a toilet must be inspected even though it is not an attraction and shares
 * no ancestor with a ride. An interface is the Java mechanism for a reusable contract
 * between otherwise unrelated types, so {@code Ride} extends {@code Attraction} and also
 * implements this interface, while {@code Toilet} implements only this interface.</p>
 *
 * <p>The contract deliberately holds nothing about running a cycle or serving visitors -
 * a toilet has no queue - only the things every inspectable item must be able to do:
 * identify itself, close for the inspection, record the outcome and report its status.</p>
 */
public interface Inspectable {

    /**
     * Returns the identifier of the item.
     *
     * @return the identifier, for example "R01" or "F01"
     */
    String getId();

    /**
     * Returns the name of the item.
     *
     * @return the name shown to staff
     */
    String getName();

    /**
     * Closes the item for the duration of an inspection.
     *
     * @param staffName the name of the staff member carrying out the inspection
     */
    void startInspection(String staffName);

    /**
     * Reopens the item and records whether it passed.
     *
     * @param staffName the name of the staff member carrying out the inspection
     * @param passed    {@code true} when the item passed, {@code false} when it failed
     */
    void completeInspection(String staffName, boolean passed);

    /**
     * Reports whether an inspection is currently under way.
     *
     * @return {@code true} while the item is closed for inspection
     */
    boolean isUnderInspection();

    /**
     * Returns a short, human-readable summary of the inspection history.
     *
     * @return the summary text
     */
    String getInspectionSummary();
}