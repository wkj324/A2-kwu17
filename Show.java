import java.util.concurrent.atomic.AtomicInteger;

/**
 * A show, for example a live stunt performance.
 *
 * <p>A show shares the whole waiting-line and history machinery with a ride but uses a
 * different rule: a performance goes ahead even when nobody is waiting, because the
 * performers are on stage anyway. An empty performance still counts as a cycle. A show is
 * not inspected - the performers are already on stage - so this class does not implement
 * {@link Inspectable}.</p>
 */
public class Show extends Attraction {

    /**
     * Creates a show.
     *
     * @param id                 the unique identifier
     * @param name               the name of the performance
     * @param seatsPerCycle      how many visitors one performance can admit
     * @param parkServiceCounter the park-wide counter of visitors served
     */
    public Show(String id, String name, int seatsPerCycle, AtomicInteger parkServiceCounter) {
        super(id, name, seatsPerCycle, parkServiceCounter);
    }

    /**
     * A show needs an operator but not an audience.
     *
     * @return {@code null} when the performance may go ahead, otherwise the reason it may not
     */
    @Override
    protected String refusalReason() {
        if (!hasOperator()) {
            return "no operator has been assigned";
        }
        return null;
    }
}