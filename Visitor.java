/**
 * A visitor to the park.
 *
 * <p>A visitor adds one extra attribute to the shared person state: the ticket type,
 * which says what the person paid for. The ticket type is also the "additional
 * attribute" used as a tie-breaker when the visit history is ordered by name.</p>
 *
 * <p>Two visitors are considered the same person when their identifiers are equal.
 * {@link #equals(Object)} and {@link #hashCode()} are both based on the identifier so
 * that collections such as {@code HashSet} can recognise the same visitor arriving
 * more than once.</p>
 *
 * <p>Visitors are naturally ordered by age because the class implements
 * {@link Comparable}. No separate sorting helper is needed at the call site.</p>
 */
public class Visitor extends Person implements Comparable<Visitor> {

    /** Ticket type used when the caller does not supply one. */
    public static final String DEFAULT_TICKET_TYPE = "Day Pass";

    private final String ticketType;

    /**
     * Creates a visitor with an explicit ticket type.
     *
     * @param id         the numeric identifier
     * @param name       the visitor's name
     * @param age        the visitor's age in years
     * @param ticketType the ticket the visitor holds, for example "Season Pass"
     */
    public Visitor(String id, String name, int age, String ticketType) {
        super(id, name, age);
        this.ticketType = requireText(ticketType, "ticketType");
    }

    /**
     * Creates a visitor with the default ticket type.
     *
     * <p>A second constructor is worth having here because most day guests buy the
     * standard ticket, so the common case stays short.</p>
     *
     * @param id   the numeric identifier
     * @param name the visitor's name
     * @param age  the visitor's age in years
     */
    public Visitor(String id, String name, int age) {
        this(id, name, age, DEFAULT_TICKET_TYPE);
    }

    /**
     * Returns the ticket type.
     *
     * @return the ticket type, for example "Season Pass"
     */
    public String getTicketType() {
        return ticketType;
    }

    /**
     * Orders visitors by age, then by identifier so that visitors of the same age keep
     * a stable order.
     *
     * @param other the visitor to compare with
     * @return a negative number, zero or a positive number as this visitor is younger
     *         than, the same age as, or older than the other visitor
     */
    @Override
    public int compareTo(Visitor other) {
        int byAge = Integer.compare(getAge(), other.getAge());
        if (byAge != 0) {
            return byAge;
        }
        return getId().compareTo(other.getId());
    }

    /**
     * Two visitors are the same person when they carry the same identifier.
     *
     * <p>The name, age and ticket are deliberately ignored: the identifier is what the
     * park issues and what a guest keeps for the whole day.</p>
     *
     * @param other the object to compare with
     * @return {@code true} if the other object is a visitor with the same identifier
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Visitor)) {
            return false;
        }
        Visitor visitor = (Visitor) other;
        return getId().equals(visitor.getId());
    }

    /**
     * Returns a hash code consistent with {@link #equals(Object)}.
     *
     * @return a hash code derived from the identifier
     */
    @Override
    public int hashCode() {
        return getId().hashCode();
    }

    /**
     * Returns a readable one-line description used by {@code println}.
     *
     * @return the formatted description
     */
    @Override
    public String toString() {
        return String.format("Visitor %s | %-14s | age %2d | ticket: %s", getId(), getName(), getAge(), ticketType);
    }
}