import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The shared core of every attraction in the park.
 *
 * <p>A ride and a show have a great deal in common: an identifier, a name, a waiting
 * line, a record of who has been served, an operator, the number of visitors admitted per
 * cycle and the number of cycles run today. All of that is written once here so that each
 * subclass only supplies its own rule for whether a cycle may run.</p>
 *
 * <p>The class is abstract so that a "generic attraction" that is neither a ride nor a
 * show can never be created, and the constructor is {@code protected} for the same
 * reason - only a subclass can call it.</p>
 *
 * <p>Running a cycle is a template: {@link #runCycle()} is {@code final} and always does
 * the same steps in the same order (ask the subclass whether the cycle may run, take
 * visitors from the front of the line, record them, count the cycle). The only thing that
 * varies is {@link #refusalReason()}, which each subclass implements with its own rule.</p>
 */
public abstract class Attraction {

    /** Orders visitors by name, then by ticket type when two names are equal. */
    private static final Comparator<Visitor> BY_NAME_THEN_TICKET = new Comparator<Visitor>() {
        @Override
        public int compare(Visitor first, Visitor second) {
            int byName = first.getName().compareToIgnoreCase(second.getName());
            if (byName != 0) {
                return byName;
            }
            return first.getTicketType().compareToIgnoreCase(second.getTicketType());
        }
    };

    private final String id;
    private final String name;
    private final int seatsPerCycle;

    /** The park-wide total of visitors served, shared with every other attraction. */
    private final AtomicInteger parkServiceCounter;

    /**
     * The waiting line. {@code LinkedList} is used through the {@code Queue} interface
     * because a queue serves visitors in arrival order (first in, first out), which is
     * exactly the rule the park needs.
     */
    private final Queue<Visitor> waitingLine = new LinkedList<>();

    /** The visit history. An {@code ArrayList} grows without a fixed size and keeps order. */
    private final List<Visitor> history = new ArrayList<>();

    private Staff operator;
    private int cyclesRun;

    /**
     * Creates an attraction.
     *
     * @param id                 the unique identifier used for lookups
     * @param name               the name shown to visitors
     * @param seatsPerCycle      how many visitors one cycle can serve
     * @param parkServiceCounter the park-wide counter of visitors served
     * @throws IllegalArgumentException if a value is missing or out of range
     */
    protected Attraction(String id, String name, int seatsPerCycle, AtomicInteger parkServiceCounter) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("attraction id must not be blank");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("attraction name must not be blank");
        }
        if (seatsPerCycle < 1) {
            throw new IllegalArgumentException("seatsPerCycle must be at least 1: " + seatsPerCycle);
        }
        if (parkServiceCounter == null) {
            throw new IllegalArgumentException("parkServiceCounter must not be null");
        }
        this.id = id.trim();
        this.name = name.trim();
        this.seatsPerCycle = seatsPerCycle;
        this.parkServiceCounter = parkServiceCounter;
    }

    /**
     * Returns the unique identifier.
     *
     * @return the identifier, for example "R01"
     */
    public final String getId() {
        return id;
    }

    /**
     * Returns the name.
     *
     * @return the attraction name
     */
    public final String getName() {
        return name;
    }

    /**
     * Returns how many visitors one cycle can serve.
     *
     * @return the number of seats per cycle
     */
    public final int getSeatsPerCycle() {
        return seatsPerCycle;
    }

    /**
     * Returns how many cycles have run today.
     *
     * @return the number of completed cycles
     */
    public final int getCyclesRun() {
        return cyclesRun;
    }

    /**
     * Restores the cycle count when a park is loaded from a file.
     *
     * @param cyclesRun the number of cycles recorded in the backup
     */
    public final void setCyclesRun(int cyclesRun) {
        if (cyclesRun < 0) {
            throw new IllegalArgumentException("cyclesRun must not be negative: " + cyclesRun);
        }
        this.cyclesRun = cyclesRun;
    }

    /**
     * Returns a short label used in log messages.
     *
     * @return the class name, identifier and name of the attraction
     */
    public final String describe() {
        return getClass().getSimpleName() + " " + id + " (" + name + ")";
    }

    // ---------------------------------------------------------------- operator

    /**
     * Assigns the staff member who runs this attraction.
     *
     * @param staff the staff member
     */
    public final void assignOperator(Staff staff) {
        if (staff == null) {
            throw new IllegalArgumentException("operator must not be null");
        }
        operator = staff;
        Log.info("Operator " + staff.getName() + " [" + staff.getId() + "] assigned to " + describe());
    }

    /**
     * Removes the operator, for example at the end of a shift.
     *
     * @return {@code true} if an operator was removed, {@code false} if there was none
     */
    public final boolean removeOperator() {
        if (operator == null) {
            Log.info("No operator to remove from " + describe());
            return false;
        }
        Log.info("Operator " + operator.getName() + " removed from " + describe());
        operator = null;
        return true;
    }

    /**
     * Returns the operator.
     *
     * @return the operator, or {@code null} when the attraction has none
     */
    public final Staff getOperator() {
        return operator;
    }

    /**
     * Reports whether an operator is assigned.
     *
     * @return {@code true} when an operator is assigned
     */
    public final boolean hasOperator() {
        return operator != null;
    }

    // ------------------------------------------------------------ waiting line

    /**
     * Adds a visitor to the back of the waiting line.
     *
     * @param visitor the visitor joining the line
     */
    public final void joinLine(Visitor visitor) {
        if (visitor == null) {
            throw new IllegalArgumentException("visitor must not be null");
        }
        waitingLine.add(visitor);
        Log.info(visitor.getName() + " joined the line at " + describe()
                + " (position " + waitingLine.size() + " in the queue)");
    }

    /**
     * Removes and returns the visitor at the front of the line.
     *
     * @return the next visitor to be served, or {@code null} when the line is empty
     */
    public final Visitor removeNextVisitor() {
        Visitor next = waitingLine.poll();
        if (next == null) {
            Log.info("Cannot remove a visitor from " + describe() + " - the line is already empty");
            return null;
        }
        Log.info(next.getName() + " left the line at " + describe() + " and is next to be served");
        return next;
    }

    /**
     * Prints the waiting line in arrival order.
     */
    public final void displayWaitingLine() {
        Log.info("Waiting line at " + describe() + " (" + waitingLine.size() + " waiting):");
        if (waitingLine.isEmpty()) {
            Log.info("   (empty)");
            return;
        }
        int position = 1;
        for (Visitor visitor : waitingLine) {
            Log.info("   " + position++ + ". " + visitor);
        }
    }

    /**
     * Returns how many visitors are waiting.
     *
     * @return the number of visitors in the line
     */
    public final int getWaitingCount() {
        return waitingLine.size();
    }

    /**
     * Returns the waiting visitors in arrival order, for display and for the backup.
     *
     * @return an unmodifiable view of the waiting line
     */
    public final List<Visitor> getWaitingLine() {
        return Collections.unmodifiableList(new ArrayList<>(waitingLine));
    }

    /**
     * Puts a visitor back into the line when a park is restored from a file.
     *
     * @param visitor the visitor to restore
     */
    public final void restoreWaiting(Visitor visitor) {
        if (visitor != null) {
            waitingLine.add(visitor);
        }
    }

    // ----------------------------------------------------------- visit history

    /**
     * Records that a visitor has been served, and counts the visit in the park-wide total.
     *
     * @param visitor the visitor who has just been served
     */
    public final void recordServedVisitor(Visitor visitor) {
        if (visitor == null) {
            throw new IllegalArgumentException("visitor must not be null");
        }
        history.add(visitor);
        parkServiceCounter.incrementAndGet();
        Log.info("   served: " + visitor.getName() + " [" + visitor.getId() + "]"
                + " - record " + history.size() + " in the history of " + describe());
    }

    /**
     * Adds a history record when a park is restored from a file.
     *
     * @param visitor the visitor to restore
     */
    public final void restoreHistory(Visitor visitor) {
        if (visitor != null) {
            history.add(visitor);
            parkServiceCounter.incrementAndGet();
        }
    }

    /**
     * Reports whether this attraction has already served a particular visitor.
     *
     * @param visitor the visitor to look for
     * @return {@code true} if the visitor appears in the history
     */
    public final boolean hasServed(Visitor visitor) {
        return visitor != null && history.contains(visitor);
    }

    /**
     * Returns how many visits have been recorded.
     *
     * @return the number of records in the history
     */
    public final int getHistoryCount() {
        return history.size();
    }

    /**
     * Returns the visit history in the order visitors were served.
     *
     * @return an unmodifiable view of the history
     */
    public final List<Visitor> getHistory() {
        return Collections.unmodifiableList(history);
    }

    /**
     * Prints the visit history in the order visitors were served.
     */
    public final void displayHistory() {
        Log.info("Visit history of " + describe() + " in service order (" + history.size() + " records):");
        if (history.isEmpty()) {
            Log.info("   (empty)");
            return;
        }
        int index = 1;
        for (Visitor visitor : history) {
            Log.info("   " + index++ + ". " + visitor);
        }
    }

    /**
     * Prints the visit history ordered by age, using the natural ordering of
     * {@link Visitor} rather than a separate comparator.
     */
    public final void displayHistoryByAge() {
        List<Visitor> ordered = new ArrayList<>(history);
        Collections.sort(ordered);
        Log.info("Visit history of " + describe() + " ordered by age (natural ordering):");
        for (Visitor visitor : ordered) {
            Log.info("   " + visitor);
        }
    }

    /**
     * Prints the visit history ordered by name, with the ticket type breaking ties, which
     * is a completely different ordering from age.
     */
    public final void displayHistoryByNameThenTicket() {
        List<Visitor> ordered = new ArrayList<>(history);
        Collections.sort(ordered, BY_NAME_THEN_TICKET);
        Log.info("Visit history of " + describe() + " ordered by name, then ticket type:");
        for (Visitor visitor : ordered) {
            Log.info("   " + visitor);
        }
    }

    // ----------------------------------------------------------- running cycles

    /**
     * Runs one cycle if the rules of this attraction allow it.
     *
     * <p>This method is the template: the steps are fixed here so that every kind of
     * attraction serves visitors in the same way, and only the rule in
     * {@link #refusalReason()} differs.</p>
     *
     * @return {@code true} if the cycle ran, {@code false} if the attraction refused
     */
    public final boolean runCycle() {
        Log.info("Cycle requested at " + describe());
        String refusal = refusalReason();
        if (refusal != null) {
            Log.info("   REFUSED - " + describe() + " did not run because " + refusal);
            return false;
        }
        int admitted = 0;
        while (admitted < seatsPerCycle && !waitingLine.isEmpty()) {
            Visitor visitor = waitingLine.poll();
            admitted++;
            Log.info("   " + describe() + " takes " + visitor.getName() + " [" + visitor.getId()
                    + "] from the front of the line");
            recordServedVisitor(visitor);
        }
        cyclesRun++;
        Log.info("   cycle complete at " + describe() + " - " + admitted + " visitor(s) admitted, "
                + waitingLine.size() + " still waiting, cycles run today: " + cyclesRun);
        return true;
    }

    /**
     * Decides whether a cycle may run for this kind of attraction.
     *
     * @return {@code null} when the cycle may run, otherwise the reason for refusing
     */
    protected abstract String refusalReason();

    /**
     * Returns a readable one-line description used by {@code println}.
     *
     * @return the formatted description
     */
    @Override
    public String toString() {
        String operatorName = (operator == null) ? "none" : operator.getName();
        return String.format("%-5s %s | %-22s | seats/cycle %2d | operator: %-12s | cycles %d | waiting %d | served %d",
                getClass().getSimpleName(), id, name, seatsPerCycle, operatorName, cyclesRun,
                waitingLine.size(), history.size());
    }
}