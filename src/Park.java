import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The whole park: a collection of attractions plus the totals management asks for.
 *
 * <p>Attractions are held in a {@code HashMap} keyed by identifier, so
 * {@link #findById(String)} is a single lookup rather than a walk through every
 * attraction. The park also owns the park-wide counter of visitors served, which is an
 * {@link AtomicInteger} because from Part 8 several attractions update it at the same time.</p>
 */
public class Park {

    private final String name;

    /** Identifier to attraction. Fast lookup by key, no particular display order. */
    private final Map<String, Attraction> attractions = new HashMap<>();

    /** Park-wide total of visitors served, updated by every attraction as it runs. */
    private final AtomicInteger servedCounter = new AtomicInteger();

    /**
     * Creates an empty park.
     *
     * @param name the name of the park
     */
    public Park(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("park name must not be blank");
        }
        this.name = name.trim();
    }

    /**
     * Returns the park name.
     *
     * @return the name of the park
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the shared counter of visitors served, to be handed to each attraction.
     *
     * @return the park-wide counter
     */
    public AtomicInteger getServedCounter() {
        return servedCounter;
    }

    /**
     * Adds an attraction to the park.
     *
     * @param attraction the attraction to register
     */
    public void register(Attraction attraction) {
        if (attraction == null) {
            throw new IllegalArgumentException("attraction must not be null");
        }
        if (attractions.containsKey(attraction.getId())) {
            Log.info("Cannot register " + attraction.getName() + " - identifier " + attraction.getId() + " is already in use");
            return;
        }
        attractions.put(attraction.getId(), attraction);
        Log.info("Registered " + attraction.getClass().getSimpleName() + " " + attraction.getId()
                + " (" + attraction.getName() + ") in " + name);
    }

    /**
     * Looks an attraction up by identifier and prints the result.
     *
     * @param id the identifier to look for
     * @return the attraction, or {@code null} when the park has none with that identifier
     */
    public Attraction findById(String id) {
        Attraction found = attractions.get(id);
        if (found == null) {
            Log.info("Lookup " + id + ": no attraction with that identifier in " + name);
        } else {
            Log.info("Lookup " + id + ": found " + found.getName() + " (" + found.getHistoryCount() + " seats served so far)");
        }
        return found;
    }

    /**
     * Looks an attraction up by identifier without printing anything.
     *
     * @param id the identifier to look for
     * @return the attraction, or {@code null} when it is not in the park
     */
    public Attraction getAttraction(String id) {
        return attractions.get(id);
    }

    /**
     * Returns how many attractions the park holds.
     *
     * @return the number of attractions
     */
    public int size() {
        return attractions.size();
    }

    /**
     * Returns all attractions.
     *
     * @return an unmodifiable view of the attractions
     */
    public Collection<Attraction> getAttractions() {
        return Collections.unmodifiableCollection(attractions.values());
    }

    /**
     * Returns the park-wide number of visitors served.
     *
     * @return the value of the shared counter
     */
    public int getTotalServed() {
        return servedCounter.get();
    }

    /**
     * Adds up the seats served by every attraction.
     *
     * <p>This is used to check the shared counter: the two numbers must always agree.</p>
     *
     * @return the total number of visit records across all attractions
     */
    public int totalSeatsServed() {
        int total = 0;
        for (Attraction attraction : attractions.values()) {
            total += attraction.getHistoryCount();
        }
        return total;
    }

    /**
     * Returns the visitors the park has admitted today, counting each person once.
     *
     * <p>A {@code HashSet} is the collection that enforces uniqueness, and it relies on
     * {@code Visitor.equals} and {@code hashCode} to decide whether a person is already in
     * the set. The same visitor attending three attractions is therefore one entry.</p>
     *
     * @return the distinct visitors across all attractions
     */
    public Set<Visitor> getDistinctVisitors() {
        Set<Visitor> distinct = new HashSet<>();
        for (Attraction attraction : attractions.values()) {
            distinct.addAll(attraction.getHistory());
        }
        return distinct;
    }

    /**
     * Prints a management report for the whole park.
     */
    public void printReport() {
        Log.info("Park report for " + name + " (" + attractions.size() + " attraction(s)):");
        for (Attraction attraction : attractions.values()) {
            Log.info(String.format("   %-4s %-20s seats served %3d | cycles %2d | waiting %2d",
                    attraction.getId(), attraction.getName(), attraction.getHistoryCount(),
                    attraction.getCyclesRun(), attraction.getWaitingCount()));
        }
        Log.info("   total seats served: " + totalSeatsServed());
        Log.info("   distinct visitors admitted: " + getDistinctVisitors().size());
        Log.info("   park-wide served counter: " + getTotalServed());
    }
}