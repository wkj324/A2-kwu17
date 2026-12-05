/**
 * A member of park staff.
 *
 * <p>A staff member adds one extra attribute to the shared person state: the role, for
 * example "Ride Operator" or "Safety Inspector".</p>
 *
 * <p>The inspection behaviour lives here rather than on the ride or the toilet: staff
 * carry out inspections, so {@link Staff} asks an {@link Inspectable} object to close,
 * waits for the outcome and records it. Because the parameter is the interface, the same
 * three methods work for a ride, a toilet and any future inspectable item.</p>
 */
public class Staff extends Person {

    private final String role;

    /**
     * Creates a staff member.
     *
     * @param id   the numeric identifier
     * @param name the staff member's name
     * @param age  the staff member's age in years
     * @param role the job the staff member does, for example "Ride Operator"
     */
    public Staff(String id, String name, int age, String role) {
        super(id, name, age);
        this.role = requireText(role, "role");
    }

    /**
     * Returns the staff member's role.
     *
     * @return the role, for example "Safety Inspector"
     */
    public String getRole() {
        return role;
    }

    /**
     * Starts an inspection: the target closes itself so it cannot be used while the
     * inspection is under way.
     *
     * @param target the item to inspect
     */
    public void startInspection(Inspectable target) {
        if (target == null) {
            throw new IllegalArgumentException("inspection target must not be null");
        }
        Log.info(getName() + " (" + getRole() + ") starts inspecting " + target.getName() + " [" + target.getId() + "]");
        target.startInspection(getName());
    }

    /**
     * Finishes an inspection and records the outcome on the target.
     *
     * @param target the item being inspected
     * @param passed {@code true} when the item passed, {@code false} when it failed
     */
    public void completeInspection(Inspectable target, boolean passed) {
        if (target == null) {
            throw new IllegalArgumentException("inspection target must not be null");
        }
        target.completeInspection(getName(), passed);
        Log.info("Inspection outcome for " + target.getName() + ": " + (passed ? "PASSED" : "FAILED")
                + " | " + target.getInspectionSummary());
    }

    /**
     * Runs a complete inspection in one step and records a pass.
     *
     * @param target the item to inspect
     */
    public void performInspection(Inspectable target) {
        startInspection(target);
        completeInspection(target, true);
    }

    /**
     * Returns a readable one-line description used by {@code println}.
     *
     * @return the formatted description
     */
    @Override
    public String toString() {
        return String.format("Staff   %s | %-14s | age %2d | role: %s", getId(), getName(), getAge(), role);
    }
}