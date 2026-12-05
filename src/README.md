# PROG2004 Assessment 2 – Theme Park Backbone

Java backbone for a theme park attraction and visitor management system. No GUI, no menu:
`AssignmentTwo.main` builds the objects, runs each of the eight parts of the brief in
sequence and logs everything to the console.

Project name: `A2-icy` – rename the folder and the zip to `A2-<your MySCU username>` before
submitting.

## Run it

```bat
cd A2-icy
javac -d out src\*.java
java -cp out AssignmentTwo
```

Requires JDK 17 or newer (developed and tested on JDK 26). No external libraries, no build
tool – a plain `src` folder, exactly what the brief asks for.

The program writes `park-backup.csv` and `park-backup-damaged.csv` into the working
directory while Part 7 runs. Both are disposable; a full expected console output is kept in
`docs/sample-output.txt`.

## Source files

| File | Role |
| --- | --- |
| `AssignmentTwo.java` | `main`, split into eight commented parts |
| `Person.java` | abstract base: id, name, age, all validated and immutable |
| `Staff.java` | a person with a role, and the three inspection methods |
| `Visitor.java` | a person with a ticket, `Comparable` by age, `equals`/`hashCode` by id |
| `Inspectable.java` | the contract for anything staff can inspect |
| `InspectionRecord.java` | the inspection state shared by a ride and a toilet (composition) |
| `Attraction.java` | abstract core: waiting line, history, operator, cycle template |
| `Ride.java` | attraction + inspectable; runs only with an audience, open and staffed |
| `Show.java` | attraction; performs even with nobody waiting |
| `Toilet.java` | a facility that is inspectable but is not an attraction |
| `Park.java` | `HashMap` of attractions by id, shared served counter, distinct visitors |
| `ParkStorage.java` | save/load a park as one comma-separated record per line |
| `AttractionRunner.java` | `Runnable` used by the thread pool in Part 8 |
| `Log.java` | synchronised console logging |

About 1,950 lines of Java including Javadoc (roughly 370 lines of console output in
`docs/sample-output.txt`). Every class is in the default package so the project matches the
brief's simple `src` layout.

## Where each part is implemented

| Part | Weight | Classes and methods |
| --- | --- | --- |
| 1 People | 5% | `Person`, `Staff`, `Visitor` (`compareTo`, `equals`, second constructor) |
| 2 Attractions | 15% | `Attraction`, `Ride`, `Show`, `Toilet`, `Inspectable`, `InspectionRecord`, `Staff.startInspection` |
| 3 Waiting line | 7.5% | `Attraction.joinLine`, `removeNextVisitor`, `displayWaitingLine` |
| 4 Visit history | 7.5% | `Attraction.recordServedVisitor`, `hasServed`, `displayHistory*` |
| 5 Operating | 12.5% | `Attraction.runCycle` (final template) + `refusalReason` in `Ride`/`Show` |
| 6 Managing the park | 7.5% | `Park.register`, `findById`, `printReport`, `getDistinctVisitors` |
| 7 Backup/restore | 15% | `ParkStorage.save` / `load` |
| 8 Concurrency | 10% | `AttractionRunner`, `Park.getServedCounter` (`AtomicInteger`), `Executors` |
| Video | 10% | `docs/Video-Script.md` |
| Professional practice | 10% | commits, WakaTime, Javadoc, see below |

More detail, including the reason for each collection choice, is in
`docs/Design-Decisions.md`.

## Submission checklist

1. **Zip** – `A2-<username>.zip` containing `src`, `README.md` and `docs`. Do not include
   `out/`, the generated `.csv` files, or the `.git` folder.
2. **GitHub** – one repository, committed regularly across the assessment period, each
   commit with a clear message. Invite the tutor and unit assessor if it is private.
   Suggested commit sequence (see `docs/Design-Decisions.md` for why this order):
   - `Project setup and README`
   - `Part 1: Person, Staff and Visitor`
   - `Part 2: Attraction hierarchy, Ride, Show, Toilet, Inspectable`
   - `Part 3: waiting line`
   - `Part 4: visit history and comparators`
   - `Part 5: cycle template and refusal rules`
   - `Part 6: Park with HashMap lookup and distinct visitors`
   - `Part 7: ParkStorage save and load, error handling`
   - `Part 8: concurrent cycles with a thread pool`
   - `Javadoc and final cleanup`
3. **WakaTime** – screenshot or PDF report, named `A2-<username>-WakaTime.png` / `.pdf`.
4. **Video** – max 5 minutes, uploaded to SCU OneDrive with a shareable link.
5. **GenAI declaration** – paste this in the submission comments, filling in the details
   honestly:

   > I acknowledge that I have used Generative AI tools to complete this assessment in
   > accordance with the conditions outlined in the Assessment Brief. I used [tool name] to
   > [briefly describe how it was used, e.g. discuss design options, review class
   > responsibilities, check error handling]. I wrote, reviewed and can explain every line
   > of the submitted code.

   The brief does not allow GenAI to write the solution code, so read every class carefully
   before submitting and be ready to explain any line in the interview or video.