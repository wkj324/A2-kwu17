/**
 * The shared state of every person in the park: a numeric identifier, a name and an age.
 *
 * <p>{@code Person} is abstract because the park only ever knows two concrete kinds of
 * people, {@link Staff} and {@link Visitor}. Putting the common state here means the
 * identifier, name and age are declared and validated once instead of twice.</p>
 *
 * <p>The class is immutable: all fields are {@code final}, they are set once in the
 * constructor, and there is no setter. Code outside the class can therefore read a
 * person's details but can never put an object into an invalid state.</p>
 */
public abstract class Person {

    /** The lowest age accepted by the constructor. */
    private static final int MIN_AGE = 0;

    /** The highest age accepted by the constructor. */
    private static final int MAX_AGE = 120;

    private final String id;
    private final String name;
    private final int age;

    /**
     * Creates a person and validates the values supplied by the caller.
     *
     * @param id   the numeric identifier, for example "V01" or "S02"
     * @param name the person's full name
     * @param age  the person's age in years, between 0 and 120
     * @throws IllegalArgumentException if any value is missing or out of range
     */
    protected Person(String id, String name, int age) {
        this.id = requireText(id, "id");
        this.name = requireText(name, "name");
        if (age < MIN_AGE || age > MAX_AGE) {
            throw new IllegalArgumentException("age must be between " + MIN_AGE + " and " + MAX_AGE + ": " + age);
        }
        this.age = age;
    }

    /**
     * Returns the numeric identifier.
     *
     * @return the identifier, for example "V01"
     */
    public final String getId() {
        return id;
    }

    /**
     * Returns the person's name.
     *
     * @return the full name
     */
    public final String getName() {
        return name;
    }

    /**
     * Returns the person's age.
     *
     * @return the age in years
     */
    public final int getAge() {
        return age;
    }

    /**
     * Trims a text value and rejects null or blank input.
     *
     * @param value the value to check
     * @param field the field name used in the error message
     * @return the trimmed value
     * @throws IllegalArgumentException if the value is null or blank
     */
    protected static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}