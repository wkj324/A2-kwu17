import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * PROG2004 Assessment 2 - theme park attraction and visitor management backbone.
 *
 * <p>There is no user interface and no menu. This class is a scripted simulation: the main
 * method builds the objects and exercises their behaviour in eight parts, one for each part
 * of the brief, and prints everything the system does so the run can be followed from the
 * console alone.</p>
 *
 * <p>The classes are organised as follows:</p>
 * <ul>
 *   <li>{@code Person} - the shared state of people; {@code Staff} and {@code Visitor} extend it</li>
 *   <li>{@code Inspectable} - the contract for anything staff can inspect;
 *       {@code Ride} and {@code Toilet} implement it</li>
 *   <li>{@code Attraction} - the shared core of rides and shows; {@code Ride} and
 *       {@code Show} supply their own rule for running a cycle</li>
 *   <li>{@code Park} - holds every attraction and the park-wide totals</li>
 *   <li>{@code ParkStorage} - reads and writes the park's data</li>
 *   <li>{@code AttractionRunner} - the job a worker thread runs in Part 8</li>
 * </ul>
 */
public class AssignmentTwo {

    /** Backup file used by the demonstration in Part 7. */
    private static final String BACKUP_FILE = "park-backup.csv";

    /** Deliberately damaged file used to show graceful failure in Part 7. */
    private static final String DAMAGED_FILE = "park-backup-damaged.csv";

    /** File that is never created, used to show the missing-file case in Part 7. */
    private static final String MISSING_FILE = "park-backup-missing.csv";

    /**
     * Runs the simulation.
     *
     * @param args not used
     */
    public static void main(String[] args) {
        Log.section("PROG2004 Assessment 2 - theme park attraction and visitor management backbone");
        partOneModellingPeople();
        partTwoModellingAttractions();
        partThreeWaitingLine();
        partFourVisitHistory();
        partFiveOperatingAnAttraction();
        partSixManagingThePark();
        partSevenBackupAndRestore();
        partEightRunningTheParkConcurrently();
        Log.section("End of the simulation");
    }

    // ================================================================= Part 1
    // Modelling the park's people: staff and visitors.

    /**
     * Creates staff and visitor objects, prints them and orders the visitors by age.
     */
    private static void partOneModellingPeople() {
        Log.section("PART 1 - Modelling the park's people");

        Staff rideOperator = new Staff("S01", "Sam Patel", 34, "Ride Operator");
        Staff inspector = new Staff("S02", "Nora Chen", 41, "Safety Inspector");
        Visitor alice = new Visitor("V01", "Alice Moreau", 28, "Season Pass");
        Visitor ben = new Visitor("V02", "Ben Okafor", 19);
        Visitor chloe = new Visitor("V03", "Chloe Tanaka", 35, "Day Pass");

        Log.info("Staff objects:");
        Log.info("   " + rideOperator);
        Log.info("   " + inspector);
        Log.info("Visitor objects:");
        Log.info("   " + alice);
        Log.info("   " + ben + "   <- ticket type supplied by the default constructor");
        Log.info("   " + chloe);

        Visitor sameIdentifier = new Visitor("V01", "Alice Moreau", 28, "Day Pass");
        Log.info("Identity check: alice.equals(sameIdentifier) = " + alice.equals(sameIdentifier)
                + ", equal hash codes = " + (alice.hashCode() == sameIdentifier.hashCode())
                + " (same identifier, different ticket)");

        List<Visitor> visitors = new ArrayList<>(Arrays.asList(alice, ben, chloe));
        Log.info("Visitors in arrival order (" + visitors.size() + "):");
        for (Visitor visitor : visitors) {
            Log.info("   " + visitor);
        }

        Collections.sort(visitors);
        Log.info("Visitors ordered by age, youngest first (Visitor implements Comparable):");
        for (Visitor visitor : visitors) {
            Log.info("   " + visitor);
        }

        Collections.sort(visitors, Collections.reverseOrder());
        Log.info("Visitors ordered by age, oldest first (Collections.reverseOrder):");
        for (Visitor visitor : visitors) {
            Log.info("   " + visitor);
        }
    }

    // ================================================================= Part 2
    // Modelling the park's attractions and the inspectable facility.

    /**
     * Creates a ride, a show and a toilet, assigns and removes an operator, and has a staff
     * member inspect the ride and the toilet while showing the ride closed during the check.
     */
    private static void partTwoModellingAttractions() {
        Log.section("PART 2 - Modelling the park's attractions (and one inspectable facility)");

        AtomicInteger servedCounter = new AtomicInteger();
        Ride coaster = new Ride("R01", "Thunder Loop", 4, servedCounter);
        Show stuntShow = new Show("SH01", "Starlight Stunt Show", 30, servedCounter);
        Toilet toilet = new Toilet("F01", "Main Plaza Toilet");

        Staff operator = new Staff("S01", "Sam Patel", 34, "Ride Operator");
        Staff performer = new Staff("S03", "Rita Gomez", 27, "Show Performer");
        Staff inspector = new Staff("S02", "Nora Chen", 41, "Safety Inspector");

        Log.info("Created:");
        Log.info("   " + coaster);
        Log.info("   " + stuntShow);
        Log.info("   " + toilet);

        coaster.assignOperator(operator);
        stuntShow.assignOperator(performer);
        stuntShow.removeOperator();
        stuntShow.assignOperator(performer);

        coaster.joinLine(new Visitor("V10", "Mia Wong", 22, "Day Pass"));

        Log.info("Inspection state before the check: " + coaster.getInspectionSummary());
        inspector.startInspection(coaster);
        Log.info("Ride closed for inspection? " + coaster.isUnderInspection());
        coaster.runCycle();
        inspector.completeInspection(coaster, true);
        Log.info("Ride closed for inspection? " + coaster.isUnderInspection());
        coaster.runCycle();

        inspector.startInspection(toilet);
        inspector.completeInspection(toilet, true);
        Log.info("Facility after the inspection: " + toilet);
        Log.info("A show cannot be inspected: Show does not implement Inspectable, so a Show object");
        Log.info("cannot even be passed to Staff.startInspection.");
    }

    // ================================================================= Part 3
    // The waiting line.

    /**
     * Adds visitors to a line, prints the line in arrival order and removes visitors from
     * the front, including the case where there is nobody left to remove.
     */
    private static void partThreeWaitingLine() {
        Log.section("PART 3 - The waiting line");

        AtomicInteger servedCounter = new AtomicInteger();
        Ride skyWheel = new Ride("R02", "Sky Wheel", 3, servedCounter);

        Log.info("The line starts empty:");
        skyWheel.displayWaitingLine();

        skyWheel.joinLine(new Visitor("V20", "Ava Singh", 30));
        skyWheel.joinLine(new Visitor("V21", "Leo Fischer", 24, "Season Pass"));
        skyWheel.joinLine(new Visitor("V22", "Nina Costa", 47));
        skyWheel.joinLine(new Visitor("V23", "Omar Haddad", 15));

        Log.info("The line after four visitors joined, in arrival order:");
        skyWheel.displayWaitingLine();

        Visitor next = skyWheel.removeNextVisitor();
        Log.info("Removed the next visitor to be served: " + (next == null ? "nobody" : next.getName()));

        Log.info("The line after that removal:");
        skyWheel.displayWaitingLine();

        Log.info("Removing the remaining visitors, then one attempt too many:");
        skyWheel.removeNextVisitor();
        skyWheel.removeNextVisitor();
        skyWheel.removeNextVisitor();
        skyWheel.displayWaitingLine();
    }

    // ================================================================= Part 4
    // The visit history.

    /**
     * Records several visitors, checks membership, reports the size and prints the history
     * in service order, by age and by name with the ticket type as the tie-breaker.
     */
    private static void partFourVisitHistory() {
        Log.section("PART 4 - The visit history");

        AtomicInteger servedCounter = new AtomicInteger();
        Ride coaster = new Ride("R03", "Comet Coaster", 2, servedCounter);
        coaster.assignOperator(new Staff("S01", "Sam Patel", 34, "Ride Operator"));

        Visitor alice = new Visitor("V01", "Alice Moreau", 28, "Season Pass");
        Visitor ben = new Visitor("V02", "Ben Okafor", 19);
        Visitor chloe = new Visitor("V03", "Chloe Tanaka", 35);
        Visitor diego = new Visitor("V04", "Diego Ruiz", 19);
        Visitor ella = new Visitor("V05", "Ella Novak", 52);

        coaster.joinLine(alice);
        coaster.joinLine(ben);
        coaster.joinLine(chloe);
        coaster.joinLine(diego);
        coaster.joinLine(ella);
        coaster.runCycle();
        coaster.runCycle();

        Log.info("Has the coaster served Alice? " + coaster.hasServed(alice));
        Log.info("Has it served Alice's identifier again? "
                + coaster.hasServed(new Visitor("V01", "Alice Moreau", 28, "Day Pass"))
                + " (equality is based on the identifier, not the ticket)");
        Log.info("Has it served a visitor who never rode? "
                + coaster.hasServed(new Visitor("V99", "Zoe Park", 40)));
        Log.info("Number of visitors in the history: " + coaster.getHistoryCount());

        coaster.displayHistory();
        coaster.displayHistoryByAge();
        coaster.displayHistoryByNameThenTicket();
    }

    // ================================================================= Part 5
    // Operating an attraction.

    /**
     * Runs successful and refused cycles on a ride and a show, and reports the cycle count.
     */
    private static void partFiveOperatingAnAttraction() {
        Log.section("PART 5 - Operating an attraction");

        AtomicInteger servedCounter = new AtomicInteger();
        Ride coaster = new Ride("R04", "Loop Coaster", 2, servedCounter);
        Show show = new Show("SH02", "Starlight Stunt Show", 30, servedCounter);
        Staff operator = new Staff("S01", "Sam Patel", 34, "Ride Operator");
        Staff performer = new Staff("S03", "Rita Gomez", 27, "Show Performer");

        Log.info("Case 1 - a ride with no operator:");
        coaster.runCycle();

        coaster.assignOperator(operator);
        Log.info("Case 2 - a ride with an operator but an empty queue:");
        coaster.runCycle();

        Visitor alice = new Visitor("V01", "Alice Moreau", 28);
        Visitor ben = new Visitor("V02", "Ben Okafor", 19);
        Visitor chloe = new Visitor("V03", "Chloe Tanaka", 35);
        Visitor diego = new Visitor("V04", "Diego Ruiz", 19);
        Visitor ella = new Visitor("V05", "Ella Novak", 52);
        coaster.joinLine(alice);
        coaster.joinLine(ben);
        coaster.joinLine(chloe);
        coaster.joinLine(diego);
        coaster.joinLine(ella);

        Log.info("Case 3 - five visitors waiting, two seats per cycle:");
        coaster.runCycle();
        coaster.runCycle();
        coaster.runCycle();
        Log.info("Waiting line after three cycles: " + coaster.getWaitingCount() + " visitor(s)");
        Log.info("Ride cycles run: " + coaster.getCyclesRun() + ", history size: " + coaster.getHistoryCount());

        Log.info("Case 4 - a ride closed for inspection:");
        Staff inspector = new Staff("S02", "Nora Chen", 41, "Safety Inspector");
        inspector.startInspection(coaster);
        coaster.runCycle();
        int cyclesWhileClosed = coaster.getCyclesRun();
        inspector.completeInspection(coaster, true);
        Log.info("Cycle count did not change while the ride was closed: " + cyclesWhileClosed
                + " -> " + coaster.getCyclesRun());

        Log.info("Case 5 - a show with an operator and nobody waiting:");
        show.assignOperator(performer);
        int cyclesBefore = show.getCyclesRun();
        show.runCycle();
        Log.info("Show cycles before = " + cyclesBefore + ", after = " + show.getCyclesRun()
                + " (an empty performance still counts as a cycle)");

        Log.info("Case 6 - a show with no operator:");
        show.removeOperator();
        show.runCycle();
        show.assignOperator(performer);
    }

    // ================================================================= Part 6
    // Managing the park.

    /**
     * Registers several attractions, looks one up by identifier, reports the seats served by
     * each and the distinct visitors across the whole park.
     */
    private static void partSixManagingThePark() {
        Log.section("PART 6 - Managing the park");

        Park park = new Park("Sunny Bay Park");
        AtomicInteger servedCounter = park.getServedCounter();

        Ride coaster = new Ride("R01", "Thunder Loop", 2, servedCounter);
        Show show = new Show("SH01", "Starlight Stunt Show", 40, servedCounter);
        Ride carousel = new Ride("R02", "River Carousel", 3, servedCounter);

        park.register(coaster);
        park.register(show);
        park.register(carousel);
        Log.info("Trying to register a second ride that reuses an identifier:");
        park.register(new Ride("R01", "Copy Cat Coaster", 2, servedCounter));

        coaster.assignOperator(new Staff("S01", "Sam Patel", 34, "Ride Operator"));
        show.assignOperator(new Staff("S03", "Rita Gomez", 27, "Show Performer"));
        carousel.assignOperator(new Staff("S04", "Tom Baker", 29, "Ride Operator"));

        Visitor alice = new Visitor("V01", "Alice Moreau", 28, "Season Pass");
        Visitor ben = new Visitor("V02", "Ben Okafor", 19);
        Visitor chloe = new Visitor("V03", "Chloe Tanaka", 35);

        coaster.joinLine(alice);
        coaster.joinLine(ben);
        coaster.runCycle();

        show.joinLine(alice);
        show.joinLine(chloe);
        show.runCycle();

        carousel.joinLine(new Visitor("V02", "Ben Okafor", 19));
        carousel.runCycle();

        Log.info("Looking attractions up by identifier:");
        park.findById("SH01");
        park.findById("R99");

        park.printReport();

        Set<Visitor> distinct = park.getDistinctVisitors();
        Log.info("Distinct visitors across the park: " + distinct.size()
                + " (Ben rode twice and Alice visited two attractions, but each person counts once)");
    }

    // ================================================================= Part 7
    // Backing up and restoring the park.

    /**
     * Builds a park, saves it, loads it into a fresh park, compares the two and then checks
     * the missing-file and damaged-file cases.
     */
    private static void partSevenBackupAndRestore() {
        Log.section("PART 7 - Backing up and restoring the park");

        Park original = new Park("Sunny Bay Park");
        AtomicInteger servedCounter = original.getServedCounter();
        Ride coaster = new Ride("R01", "Thunder Loop", 2, servedCounter);
        Show show = new Show("SH01", "Starlight Stunt Show", 30, servedCounter);
        original.register(coaster);
        original.register(show);

        Staff sam = new Staff("S01", "Sam Patel", 34, "Ride Operator");
        Staff rita = new Staff("S03", "Rita Gomez", 27, "Show Performer");
        coaster.assignOperator(sam);
        show.assignOperator(rita);

        coaster.joinLine(new Visitor("V01", "Alice Moreau", 28, "Season Pass"));
        coaster.joinLine(new Visitor("V02", "Ben Okafor", 19));
        coaster.joinLine(new Visitor("V03", "Chloe Tanaka", 35));
        coaster.joinLine(new Visitor("V04", "Diego Ruiz", 19));
        coaster.joinLine(new Visitor("V05", "Ella Novak", 52));
        coaster.runCycle();
        coaster.runCycle();

        show.joinLine(new Visitor("V06", "Farid Haddad", 44));
        show.runCycle();

        Log.info("The park before the backup:");
        original.printReport();

        ParkStorage storage = new ParkStorage();
        boolean saved = storage.save(original, BACKUP_FILE);
        Log.info("Save reported success: " + saved);

        Log.info("Loading the backup into a brand new park:");
        Park restored = storage.load(BACKUP_FILE);
        restored.printReport();

        Log.info("Comparing the original park with the restored park:");
        for (Attraction before : original.getAttractions()) {
            Attraction after = restored.getAttraction(before.getId());
            if (after == null) {
                Log.info("   " + before.getId() + ": MISSING after the restore");
                continue;
            }
            boolean match = after.getWaitingCount() == before.getWaitingCount()
                    && after.getHistoryCount() == before.getHistoryCount()
                    && after.getCyclesRun() == before.getCyclesRun()
                    && sameOperator(before, after);
            Log.info(String.format("   %s: waiting %d/%d, history %d/%d, cycles %d/%d, operator %s -> %s",
                    before.getId(),
                    after.getWaitingCount(), before.getWaitingCount(),
                    after.getHistoryCount(), before.getHistoryCount(),
                    after.getCyclesRun(), before.getCyclesRun(),
                    after.hasOperator() ? after.getOperator().getName() : "none",
                    match ? "MATCH" : "DIFFERENT"));
        }
        Log.info("Seats served before the backup: " + original.totalSeatsServed()
                + ", after the restore: " + restored.totalSeatsServed());

        Log.info("Now a file that does not exist:");
        storage.load(MISSING_FILE);

        Log.info("Now a damaged file:");
        writeDamagedBackup();
        Park damaged = storage.load(DAMAGED_FILE);
        Log.info("Recovered from the damaged file: " + damaged.size() + " attraction(s), "
                + storage.getSkippedLines() + " line(s) skipped");
        damaged.printReport();
    }

    /**
     * Reports whether two attractions have the same operator.
     *
     * @param before the attraction in the original park
     * @param after  the attraction in the restored park
     * @return {@code true} when both have no operator, or both have the same staff identifier
     */
    private static boolean sameOperator(Attraction before, Attraction after) {
        if (before.getOperator() == null || after.getOperator() == null) {
            return before.getOperator() == null && after.getOperator() == null;
        }
        return before.getOperator().getId().equals(after.getOperator().getId());
    }

    /**
     * Writes a small file with several kinds of damage so the loader can be shown coping
     * with it.
     */
    private static void writeDamagedBackup() {
        List<String> lines = Arrays.asList(
                "# a deliberately damaged backup",
                "PARK,Broken Bay Park",
                "ATTRACTION,RIDE,R99,Broken Ride,3,-,1",
                "ATTRACTION,RIDE,R98,Not Enough Fields",
                "STAFF,S99,Missing Age,unknown,Ride Operator",
                "WAITING,R99,V90,Test Visitor,twenty,Day Pass",
                "WAITING,R77,V91,Ghost Visitor,30,Day Pass",
                "HISTORY,R99,V92,Good Visitor,25,Day Pass",
                "NONSENSE,this,line,makes,no,sense",
                "ATTRACTION,SHOW,SH99,Damaged Show,20,-,0");
        try {
            Files.write(Paths.get(DAMAGED_FILE), lines);
            Log.info("Damaged backup written to " + DAMAGED_FILE);
        } catch (IOException e) {
            Log.info("Could not write the damaged backup: " + e.getMessage());
        }
    }

    // ================================================================= Part 8
    // Running the park concurrently.

    /**
     * Runs a ride and a show at the same time on a thread pool, waits for both to finish and
     * reports the park-wide total.
     */
    private static void partEightRunningTheParkConcurrently() {
        Log.section("PART 8 - Running the park concurrently");

        Park park = new Park("Riverside Park");
        AtomicInteger servedCounter = park.getServedCounter();
        Ride coaster = new Ride("R01", "Thunder Loop", 3, servedCounter);
        Show show = new Show("SH01", "Starlight Stunt Show", 25, servedCounter);
        park.register(coaster);
        park.register(show);

        coaster.assignOperator(new Staff("S01", "Sam Patel", 34, "Ride Operator"));
        show.assignOperator(new Staff("S03", "Rita Gomez", 27, "Show Performer"));

        for (int number = 1; number <= 9; number++) {
            coaster.joinLine(new Visitor("V" + number, "Visitor " + number, 20 + number));
        }

        Log.info("Park-wide total before the concurrent run: " + park.getTotalServed());

        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Future<?>> futures = new ArrayList<>();
        futures.add(pool.submit(new AttractionRunner(coaster, 3, 25)));
        futures.add(pool.submit(new AttractionRunner(show, 3, 25)));

        for (Future<?> future : futures) {
            try {
                future.get();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                Log.info("The main thread was interrupted while waiting for a worker");
            } catch (ExecutionException e) {
                Log.info("A worker failed: " + e.getCause());
            }
        }

        pool.shutdown();
        try {
            if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
                Log.info("The worker pool did not finish in time - shutting it down now");
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        Log.info("Park-wide total after the concurrent run: " + park.getTotalServed());
        Log.info("Cross-check, sum of the seats served: " + park.totalSeatsServed());
        Log.info("Visitors still waiting at the coaster: " + coaster.getWaitingCount());
        Log.info("Show cycles run: " + show.getCyclesRun() + ", show seats served: " + show.getHistoryCount());

        park.printReport();
    }
}


sssss