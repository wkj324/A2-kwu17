# Design decisions

This document records the choices behind the code, part by part, so each one can be
justified in the video or at the interview. Section numbers match the brief.

## The shape of the model

Three relationships carry the whole design.

**`Person` is abstract, `Staff` and `Visitor` extend it.** Both need an identifier, a name
and an age, and both must validate them. Writing that once in a superclass means one
validator, one `toString` format and no chance of the two classes drifting apart. `Person`
is abstract because the park never employs or admits a "generic person".

**`Attraction` is abstract, `Ride` and `Show` extend it.** A ride and a show differ in
exactly one decision: whether a cycle may run without an audience. Everything else - the
identifier, the waiting line, the history, the operator, the seats per cycle, the cycle
counter, the log messages - is identical. Sharing it in a superclass means the queue and
history code exists once, so a bug fixed in one place is fixed for both. Making the class
abstract with a `protected` constructor stops anyone creating an attraction that is neither
a ride nor a show, which the brief explicitly asks to prevent.

**`Inspectable` is an interface, not a superclass.** Inspection cuts across the model: a
ride must be inspected, a show must not, and a toilet must be inspected although it is not
an attraction and shares no ancestor with a ride. Java allows only one superclass, so a
superclass could never cover both `Ride` and `Toilet`. An interface states the contract -
identify, close, record an outcome, report status - without claiming a family
relationship, and it lets `Staff.startInspection(Inspectable)` accept a ride and a toilet
with no `instanceof` checks.

`InspectionRecord` is a small class both `Ride` and `Toilet` hold as a field. Since the two
cannot share a superclass, composition is how they share the inspection state and its
rules (one inspection at a time, a completed count, the last outcome) without duplicating
fields.

## Part 1 - people

- **Controlled access.** Every field is `private final`, set once in the constructor, and
  there is no setter, so an object cannot be moved into an invalid state after creation.
  The constructor rejects blank text and an age outside 0-120 with
  `IllegalArgumentException`. Accessors are `final` so a subclass cannot change what
  `getId()` means.
- **Readable printing.** Each class overrides `toString()` with `String.format` and fixed
  column widths, which is why the console lists line up: `Visitor V02 | Ben Okafor | age 19
  | ticket: Day Pass`.
- **A second constructor.** `Visitor(id, name, age)` supplies the default ticket type
  `Day Pass`. Most guests buy the standard ticket, so the common case stays short without
  forcing every caller to repeat a value that has an obvious default. A default for the
  ticket is safe because it is only a label, not an identity.
- **Identity.** `equals` and `hashCode` are both based on the identifier only, so the same
  guest arriving through two different code paths - or two objects built from the same
  backup line - is one person. This is what makes `HashSet` and `List.contains` behave
  correctly in Parts 4 and 6. Name, age and ticket are deliberately ignored: a guest who
  upgrades a ticket is still the same guest.
- **Ordering by age.** `Visitor implements Comparable<Visitor>`, so `Collections.sort` and
  `Collections.reverseOrder()` work with no comparator at the call site. Ties on age fall
  back to the identifier to keep the order stable between runs. This is the right place for
  the rule because age is a property of the visitor, not of any particular queue.

## Part 2 - attractions and the inspectable facility

- **One core, two rules.** `Attraction` holds `id`, `name`, `seatsPerCycle`, the waiting
  line, the history, the operator and `cyclesRun`. `Ride` and `Show` add only
  `refusalReason()`. The identifier lives in the superclass because every attraction has
  one and Part 6 must look attractions up by it.
- **Operator as an optional link.** The field is a `Staff` reference that starts as `null`;
  `assignOperator` sets it, `removeOperator` clears it and `hasOperator` reports it. A ride
  or show therefore cannot serve anyone until somebody is assigned, and the refusal message
  says which of the three conditions failed instead of failing silently.
- **Inspection.** `Staff.startInspection` closes the target, `completeInspection` records
  the outcome and reopens it. `Ride` keeps a `serviceable` flag so a ride that *fails* an
  inspection stays closed until it is inspected again - a small addition, but it makes the
  recorded outcome mean something. `Toilet` implements the same interface with no
  attraction behaviour at all, which is exactly the point of the interface.
- **Why the ride is really closed.** The demonstration calls `runCycle()` in the middle of
  an inspection and the ride refuses, which proves the closure is enforced in behaviour and
  not just printed.

## Part 3 - the waiting line

**`Queue<Visitor>` implemented by `LinkedList`.** Visitors are served strictly in arrival
order, there is no fixed capacity, and nobody can jump the line. A queue is the collection
whose contract is first in, first out, so the rule is expressed by the data structure
rather than by index handling.

Alternatives and why they lose: an `ArrayList` used as a queue needs `remove(0)`, which
shifts every remaining element - correct but wasteful, and it does not stop a future
programmer adding at the wrong end. A `Stack` or `Deque` used as a stack would serve the
last visitor first, which is the wrong rule. A `PriorityQueue` would reorder by age, which
the park does not want: the brief is explicit that arrival order decides.

`LinkedList` also allows iteration in arrival order, so `displayWaitingLine` prints the
queue with a simple `for` loop and positional numbers. Both `joinLine` and
`removeNextVisitor` log what happened, and removing from an empty line reports that instead
of throwing, because the console is the only window into the system.

## Part 4 - the visit history

**`List<Visitor>` implemented by `ArrayList`.** The history grows without a fixed size and
must keep insertion order - it is a record of what happened, so order is data, not an
accident. `ArrayList` gives constant-time append and index access, and it keeps duplicates:
the same visitor on three cycles is three legitimate records. That is the opposite
requirement from Part 6, where the same person must count once, which is why the two use
different collections.

- `hasServed(visitor)` is `history.contains(visitor)`, and it works only because
  `Visitor.equals` compares identifiers.
- Traversal is a for-each loop - the idiomatic way to walk a collection one element at a
  time without managing an index.
- **Two orderings.** `displayHistoryByAge` copies the list and calls `Collections.sort` with
  no comparator, using `Visitor.compareTo`. `displayHistoryByNameThenTicket` sorts the copy
  with a `Comparator` that compares names and falls back to the ticket type, so the second
  ordering is completely independent of age. Both sort a copy, never the history itself:
  the stored order must stay the service order.

## Part 5 - operating an attraction

`runCycle()` is `final` in `Attraction` and always performs the same steps in the same
order:

1. ask the subclass whether this cycle may run (`refusalReason()`),
2. if not, log the reason and change nothing,
3. otherwise take up to `seatsPerCycle` visitors from the front of the queue,
4. record each one in the history and in the park-wide counter,
5. increment `cyclesRun` and log the totals.

The subclass supplies one method, not a whole cycle. `Ride` refuses when it is closed for
inspection, unserviceable, unstaffed or empty; `Show` refuses only when it is unstaffed.
Because the steps live in the superclass and the method is `final`, the two kinds of
attraction cannot drift apart in how they serve visitors, and a new kind (a carousel, a
4-D cinema) is a few lines: extend `Attraction`, implement `refusalReason`.

`seatsPerCycle` is stored on each attraction because capacity is a property of the
attraction, not of the park: a coaster train holds 24, a stunt show arena holds 400. The
cycle counter is stored per attraction because management asks "how many cycles has *this*
attraction run today", and it only advances when a cycle really ran - refusals do not count.

## Part 6 - managing the park

- **`HashMap<String, Attraction>`.** `findById` is one hash lookup instead of a loop over
  every attraction; the identifier is the natural key, so no separate index is needed.
  A `List` would make lookup O(n) and would not prevent two attractions sharing an
  identifier, so `register` also rejects a duplicate key.
- **`HashSet<Visitor>` for distinct visitors.** A `Set` is the collection that enforces
  uniqueness, and it uses `Visitor.equals`/`hashCode`, which are identifier-based.
  `LinkedHashSet` would also work and would keep insertion order in a report; `HashSet` is
  used because order is irrelevant to a count. The park builds the set by walking the
  histories, which keeps attractions from having to know that a park exists.
- **Seats served versus distinct visitors.** `totalSeatsServed()` adds up history sizes, so
  a guest on three rides counts three times; `getDistinctVisitors()` counts the person once.
  The two numbers answer different management questions and both appear in `printReport`.

## Part 7 - backup and restore

**One file, one record per line, comma separated, with a type prefix** (`PARK`, `STAFF`,
`ATTRACTION`, `WAITING`, `HISTORY`). One file keeps the park's state together and is easy to
inspect; the type prefix lets one parser handle five record shapes and makes an unknown
line detectable. The alternative - one file per attraction - would need a directory scan
and a second failure path for every file.

Each waiting or history record repeats the visitor's details instead of referring to an
identifier. That is deliberate: it keeps every line self-contained, so a damaged visitor
record costs one line rather than the whole file, and the loader needs no visitor registry.

**Two passes.** The first pass rebuilds staff and attractions; the second pass attaches
operators, queue entries and history. This way the order of lines in the file does not
matter, and a reference to an attraction that appears later still resolves. References to
unknown identifiers are reported and skipped.

**Failure handling.** Every file operation uses try-with-resources, so the reader or writer
is closed whether the block completes or throws. `save` catches `IOException` and returns
`false`; `load` distinguishes three cases - file missing, file unreadable, file readable but
damaged - and in all three the program carries on with an empty or partly filled park
instead of crashing. Damaged lines raise `NumberFormatException`,
`IllegalArgumentException` or a field-count error; each is caught per line, counted and
reported with its line number, and the rest of the file is still loaded. The demonstration
proves it: a file with five kinds of damage still restores two attractions and one history
record.

Cycle counts are saved too, so a restored park reports the same "cycles run today" as the
one that was saved. Restoring a history record increments the park-wide counter, which keeps
the invariant `park-wide counter == sum of seats served` true after a restart.

Toilets are not saved: they hold no visitor data, and the brief asks for the attractions and
their visitors. A production version would keep a facility register for maintenance
scheduling.

## Part 8 - running the park concurrently

- **`AttractionRunner implements Runnable`.** The attraction stays free of thread code; the
  job is a separate object that can be handed to any executor. Lambdas would be shorter, but
  a named class keeps the unit's `Runnable`/`Thread` material visible in the code.
- **`Executors.newFixedThreadPool(2)` + `Future`.** Each attraction's cycles are submitted
  as a task, and `future.get()` makes the main thread wait for that task to finish before
  the total is reported. `shutdown()` then `awaitTermination` releases the pool cleanly.
  A fixed pool also caps the number of threads, which matters once the park has fifty
  attractions: one thread per attraction would not scale.
- **`AtomicInteger` for the shared total.** Several threads increment the same counter, and
  `count++` is not atomic - it is read, add, write, and two threads can lose an update.
  `AtomicInteger.incrementAndGet()` performs the update as one atomic operation, so the
  final total is always exact. The report prints the counter next to the sum of the history
  sizes, and they agree, which is the evidence that no update was lost.
- **Per-attraction state is not shared.** Each thread works on a different attraction, so
  the queue, the history and the cycle counter of an attraction are only touched by one
  thread at a time. The only genuinely shared mutable value is the park-wide counter.
- **Console output** goes through `Log`, whose methods are `synchronized`, so two threads
  cannot interleave characters inside one line. Lines from different attractions may still
  alternate, which is expected: that alternation is the visible proof that the cycles really
  did run at the same time.

## Trade-offs and possible extensions

- `Attraction.toString()` prints a summary row rather than every field, because the full
  detail is already in the waiting-line and history displays.
- Names are cleaned of commas when saved; a production format would use a proper escaping
  scheme or JSON, which is outside the units covered.
- A `Park` could hold facilities as well as attractions if inspection scheduling became a
  requirement; today it deliberately holds only attractions, which matches the brief.