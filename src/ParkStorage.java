import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Saves a park to a text file and loads it back.
 *
 * <p>One record per line, values separated by commas. The first field says what the record
 * describes, which makes the file easy to read and easy to check:</p>
 *
 * <pre>
 * PARK,Sunny Bay Park
 * STAFF,S01,Sam Patel,34,Ride Operator
 * ATTRACTION,RIDE,R01,Thunder Loop,2,S01,3
 * WAITING,R01,V01,Alice Moreau,28,Day Pass
 * HISTORY,R01,V02,Ben Okafor,19,Season Pass
 * </pre>
 *
 * <p>File access always uses try-with-resources so the reader or writer is closed whether
 * the operation succeeds or fails, and every checked {@code IOException} is caught and
 * reported instead of crashing the program. A single damaged line is skipped and counted;
 * it never costs the rest of the backup.</p>
 */
public class ParkStorage {

    private static final String DELIMITER = ",";
    private static final String NO_OPERATOR = "-";
    private static final String DEFAULT_PARK_NAME = "Restored Park";

    private int skippedLines;
    private int restoredAttractions;
    private int restoredWaiting;
    private int restoredHistory;

    /**
     * Writes the whole park to a text file.
     *
     * @param park     the park to save
     * @param fileName the file to write
     * @return {@code true} if the file was written, {@code false} if writing failed
     */
    public boolean save(Park park, String fileName) {
        if (park == null || fileName == null) {
            throw new IllegalArgumentException("park and fileName are required");
        }
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileName))) {
            writer.write("# PROG2004 A2 park backup - one record per line, comma separated");
            writer.newLine();
            writer.write(join("PARK", park.getName()));
            writer.newLine();

            for (Attraction attraction : park.getAttractions()) {
                String type = (attraction instanceof Ride) ? "RIDE" : "SHOW";
                String operatorId = attraction.hasOperator() ? attraction.getOperator().getId() : NO_OPERATOR;
                writer.write(join("ATTRACTION", type, attraction.getId(), attraction.getName(),
                        String.valueOf(attraction.getSeatsPerCycle()), operatorId,
                        String.valueOf(attraction.getCyclesRun())));
                writer.newLine();

                if (attraction.hasOperator()) {
                    Staff staff = attraction.getOperator();
                    writer.write(join("STAFF", staff.getId(), staff.getName(),
                            String.valueOf(staff.getAge()), staff.getRole()));
                    writer.newLine();
                }
                for (Visitor visitor : attraction.getWaitingLine()) {
                    writer.write(join("WAITING", attraction.getId(), visitor.getId(), visitor.getName(),
                            String.valueOf(visitor.getAge()), visitor.getTicketType()));
                    writer.newLine();
                }
                for (Visitor visitor : attraction.getHistory()) {
                    writer.write(join("HISTORY", attraction.getId(), visitor.getId(), visitor.getName(),
                            String.valueOf(visitor.getAge()), visitor.getTicketType()));
                    writer.newLine();
                }
            }
            Log.info("Backup written: " + new File(fileName).getAbsolutePath());
            return true;
        } catch (IOException e) {
            Log.info("Backup FAILED: could not write \"" + fileName + "\" (" + e.getMessage() + ")");
            return false;
        }
    }

    /**
     * Reads a park back from a text file.
     *
     * @param fileName the file to read
     * @return the restored park, or an empty park when the file is missing or unreadable
     */
    public Park load(String fileName) {
        skippedLines = 0;
        restoredAttractions = 0;
        restoredWaiting = 0;
        restoredHistory = 0;

        File file = new File(fileName);
        if (!file.isFile()) {
            Log.info("Restore: file \"" + fileName + "\" does not exist - starting with an empty park");
            return new Park(DEFAULT_PARK_NAME);
        }

        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line = reader.readLine();
            while (line != null) {
                lines.add(line);
                line = reader.readLine();
            }
        } catch (IOException e) {
            Log.info("Restore FAILED: could not read \"" + fileName + "\" (" + e.getMessage() + ")");
            return new Park(DEFAULT_PARK_NAME);
        }

        Park park = new Park(readParkName(lines));
        Map<String, Staff> staffById = new HashMap<>();
        List<String[]> deferred = new ArrayList<>();

        // First pass: rebuild the attractions and staff, and keep the records that point at
        // an attraction for the second pass, so that the order of lines in the file does not
        // matter.
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index).trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            try {
                String[] parts = line.split(DELIMITER, -1);
                String recordType = parts[0].trim();
                if ("PARK".equals(recordType)) {
                    requireFields(parts, 2, "park");
                    if (parts[1].trim().isEmpty()) {
                        throw new IllegalArgumentException("park record needs a name");
                    }
                } else if ("STAFF".equals(recordType)) {
                    requireFields(parts, 5, "staff");
                    Staff staff = new Staff(parts[1], parts[2], Integer.parseInt(parts[3].trim()), parts[4]);
                    staffById.put(staff.getId(), staff);
                } else if ("ATTRACTION".equals(recordType)) {
                    requireFields(parts, 7, "attraction");
                    Attraction attraction = createAttraction(parts, park);
                    attraction.setCyclesRun(Integer.parseInt(parts[6].trim()));
                    park.register(attraction);
                    restoredAttractions++;
                    deferred.add(new String[] {"OPERATOR", parts[2].trim(), parts[5].trim()});
                } else if ("WAITING".equals(recordType) || "HISTORY".equals(recordType)) {
                    requireFields(parts, 6, recordType.toLowerCase());
                    deferred.add(parts);
                } else {
                    throw new IllegalArgumentException("unknown record type \"" + recordType + "\"");
                }
            } catch (RuntimeException e) {
                skippedLines++;
                Log.info("Restore: skipping line " + (index + 1) + " - " + e.getMessage() + " [" + line + "]");
            }
        }

        // Second pass: link operators and rebuild the queues and histories.
        for (String[] parts : deferred) {
            try {
                if ("OPERATOR".equals(parts[0])) {
                    restoreOperator(park, staffById, parts[1], parts[2]);
                } else if ("WAITING".equals(parts[0].trim()) || "HISTORY".equals(parts[0].trim())) {
                    restoreVisitorRecord(park, parts);
                }
            } catch (RuntimeException e) {
                skippedLines++;
                Log.info("Restore: skipping record - " + e.getMessage() + " [" + String.join(DELIMITER, parts) + "]");
            }
        }

        Log.info("Restore finished: " + restoredAttractions + " attraction(s), " + restoredWaiting
                + " waiting visitor(s), " + restoredHistory + " history record(s), " + skippedLines + " line(s) skipped");
        return park;
    }

    /**
     * Returns how many lines the last load skipped.
     *
     * @return the number of lines that could not be read
     */
    public int getSkippedLines() {
        return skippedLines;
    }

    /**
     * Returns how many attractions the last load restored.
     *
     * @return the number of restored attractions
     */
    public int getRestoredAttractions() {
        return restoredAttractions;
    }

    /**
     * Returns how many waiting visitors the last load restored.
     *
     * @return the number of restored waiting visitors
     */
    public int getRestoredWaiting() {
        return restoredWaiting;
    }

    /**
     * Returns how many history records the last load restored.
     *
     * @return the number of restored history records
     */
    public int getRestoredHistory() {
        return restoredHistory;
    }

    // ------------------------------------------------------------------ helpers

    /**
     * Reads the park name from the PARK record, falling back to a default.
     *
     * @param lines the lines read from the file
     * @return the park name
     */
    private static String readParkName(List<String> lines) {
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("PARK" + DELIMITER)) {
                String[] parts = trimmed.split(DELIMITER, -1);
                if (parts.length >= 2 && !parts[1].trim().isEmpty()) {
                    return parts[1].trim();
                }
            }
        }
        return DEFAULT_PARK_NAME;
    }

    /**
     * Builds the right kind of attraction from an ATTRACTION record.
     *
     * @param parts the fields of the record
     * @param park  the park the attraction will belong to
     * @return the new attraction
     */
    private static Attraction createAttraction(String[] parts, Park park) {
        String type = parts[1].trim();
        String id = parts[2].trim();
        String name = parts[3].trim();
        int seatsPerCycle = Integer.parseInt(parts[4].trim());
        if ("RIDE".equals(type)) {
            return new Ride(id, name, seatsPerCycle, park.getServedCounter());
        }
        if ("SHOW".equals(type)) {
            return new Show(id, name, seatsPerCycle, park.getServedCounter());
        }
        throw new IllegalArgumentException("unknown attraction type \"" + type + "\"");
    }

    /**
     * Attaches the recorded operator to its attraction.
     *
     * @param park       the park being restored
     * @param staffById  the staff already rebuilt from the file
     * @param attractionId the identifier of the attraction
     * @param operatorId the identifier of the operator, or "-" for none
     */
    private static void restoreOperator(Park park, Map<String, Staff> staffById,
                                        String attractionId, String operatorId) {
        if (NO_OPERATOR.equals(operatorId)) {
            return;
        }
        Attraction attraction = park.getAttraction(attractionId);
        if (attraction == null) {
            throw new IllegalArgumentException("unknown attraction id \"" + attractionId + "\"");
        }
        Staff staff = staffById.get(operatorId);
        if (staff == null) {
            throw new IllegalArgumentException("unknown staff id \"" + operatorId + "\"");
        }
        attraction.assignOperator(staff);
    }

    /**
     * Rebuilds one waiting or history visitor from a record.
     *
     * @param park  the park being restored
     * @param parts the fields of the record
     */
    private void restoreVisitorRecord(Park park, String[] parts) {
        String recordType = parts[0].trim();
        String attractionId = parts[1].trim();
        Attraction attraction = park.getAttraction(attractionId);
        if (attraction == null) {
            throw new IllegalArgumentException("unknown attraction id \"" + attractionId + "\"");
        }
        Visitor visitor = new Visitor(parts[2], parts[3], Integer.parseInt(parts[4].trim()), parts[5]);
        if ("WAITING".equals(recordType)) {
            attraction.restoreWaiting(visitor);
            restoredWaiting++;
        } else {
            attraction.restoreHistory(visitor);
            restoredHistory++;
        }
    }

    /**
     * Rejects a record that does not have enough fields.
     *
     * @param parts      the fields of the record
     * @param minimum    the number of fields required
     * @param recordName the record name used in the message
     */
    private static void requireFields(String[] parts, int minimum, String recordName) {
        if (parts.length < minimum) {
            throw new IllegalArgumentException(recordName + " record needs " + minimum
                    + " fields but has " + parts.length);
        }
    }

    /**
     * Joins fields with the delimiter, replacing any delimiter inside a value.
     *
     * @param values the fields to join
     * @return the record as one line
     */
    private static String join(String... values) {
        StringBuilder builder = new StringBuilder();
        for (int index = 0; index < values.length; index++) {
            if (index > 0) {
                builder.append(DELIMITER);
            }
            builder.append(clean(values[index]));
        }
        return builder.toString();
    }

    /**
     * Makes a value safe to store on one comma-separated line.
     *
     * @param value the value to clean
     * @return the cleaned value
     */
    private static String clean(String value) {
        if (value == null) {
            return "";
        }
        return value.replace(DELIMITER, ";").replace('\n', ' ').trim();
    }
}