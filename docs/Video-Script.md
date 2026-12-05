# Video script (max 5 minutes)

Target length 4:40-4:55, about 650 spoken words at a calm pace. The brief asks for two
things: point at each of the four pillars of OOP in the code and say why it is there, and
explain the collections and why each one was chosen.

Set up before recording: terminal with the output of a finished run visible, editor open on
the files named below, large font, notifications off.

---

## 0:00 – 0:25 | What it is

> "This is my Assessment 2 backbone for a theme park: attractions, visitors, staff, queues,
> histories, a backup file and concurrent cycles. There is no interface on purpose - the
> main method is a scripted simulation, so let me start where the design starts."

Show: run the program, scroll a few screens of output, come back to `src/`.

## 0:25 – 1:05 | Pillar 1: encapsulation

Open `Person.java`, lines with the fields and the constructor.

> "Encapsulation is the first pillar. In `Person` every field is private and final, there
> are no setters, and the constructor validates its arguments - it rejects a blank name or
> an age outside zero to one hundred and twenty. So once a person exists, outside code can
> read it but cannot push it into an invalid state. The same rule holds in `Attraction`:
> seats per cycle must be at least one, and the attraction cannot be built without a
> counter. In the run you can see the guard working when registering a second ride with an
> identifier that is already used - the park rejects it instead of silently overwriting."

## 1:05 – 1:30 | Pillar 2: inheritance

Open `Staff.java`, then `Ride.java`.

> "Inheritance is second. `Person` holds the identifier, name and age, and `Staff` and
> `Visitor` extend it, so validation and the readable `toString` are written once. The same
> idea carries the attractions: `Ride` and `Show` both extend `Attraction`, which owns the
> waiting line, the history, the operator and the cycle counter. `Ride` and `Show` add one
> method each - their own refusal rule."

## 1:30 – 2:10 | Pillar 4: abstraction

Open `Inspectable.java`, then `Toilet.java`.

> "Abstraction is the fourth pillar, and it is what lets inspection cross the model. A ride
> must be inspected, a show must not, and a toilet must be inspected even though it is not
> an attraction. Java gives one superclass, so a superclass cannot cover both, and I used an
> interface instead. `Inspectable` says only what any inspectable thing must do: identify
> itself, close, record the outcome, report status. Because `Staff.startInspection` takes an
> `Inspectable`, the same method closes a ride and a toilet, and a `Show` will not even
> compile as an argument - the type system enforces the brief's rule."

## 2:10 – 2:50 | Pillar 3: polymorphism

Open `Attraction.runCycle`, then `Ride.refusalReason` and `Show.refusalReason`.

> "Polymorphism is third, and it is the heart of running an attraction. `runCycle` is final
> in `Attraction`: it asks `refusalReason()` whether the cycle may run, takes up to the seat
> count from the front of the queue, records each visitor, and increments the cycle counter.
> The subclass supplies one method. `Ride` refuses when it is closed for inspection,
> unserviceable, unstaffed, or empty. `Show` refuses only when it is unstaffed, so a
> performance still counts as a cycle with nobody in the audience - you can see that in the
> output. One call site, two behaviours, decided at run time. `toString` is the same idea:
> `println` on any person or attraction prints the right format."

## 2:50 – 4:05 | Collections

**Waiting line** – open `Attraction` field declarations.

> "Now the collections, and why each one. The waiting line is a `Queue` implemented by
> `LinkedList`: first in, first out with no fixed capacity, so the park's rule is enforced
> by the data structure. An `ArrayList` used as a queue would shift every element on each
> removal; a stack would serve the last visitor first; a priority queue would reorder by age,
> which the brief does not want."

**History** – same file, `history` field and the two display methods.

> "The history is an `ArrayList`, because it grows without a limit and order is data - it is
> a record of what happened. It also keeps duplicates: the same guest on three cycles is
> three real records. It is ordered two ways. Sort by age reuses `Visitor implements
> Comparable`, so there is no comparator at the call site. Sort by name uses a `Comparator`
> that falls back to the ticket type, which is a completely different ordering. Both sort a
> copy, never the stored list."

**Park** – open `Park.java`.

> "The park keys its attractions in a `HashMap` on the identifier, so a lookup is one hash
> step instead of a scan, and duplicate identifiers are rejected. Across the whole park it
> counts distinct visitors in a `HashSet`, which is the collection that enforces uniqueness;
> it works because `Visitor.equals` and `hashCode` are based on the identifier, so a guest on
> two attractions counts once. Note the contrast: the attraction's history allows duplicates,
> the park's set does not, and the two questions need different collections."

## 4:05 – 4:35 | Part 8: concurrency

Open `AssignmentTwo.partEightRunningTheParkConcurrently` and `AttractionRunner`.

> "For concurrency I wrapped each attraction's cycles in a `Runnable` and submitted them to a
> fixed thread pool, then waited on the futures before reporting. The shared total is an
> `AtomicInteger`, because `count++` is read, add, write and two threads can lose an update;
> `incrementAndGet` is atomic. The report prints the counter beside the sum of the histories,
> and they match at nine, which is the proof that nothing was lost. The interleaved console
> lines are the visible sign that the cycles really ran at the same time."

## 4:35 – 4:55 | Part 7 and close

Open `ParkStorage.load`.

> "One last point on coping with failure: the loader uses try-with-resources, skips a damaged
> line with its line number, and still restores the rest - here five bad lines still leave
> two attractions and one history record. Every design choice, and each collection, is
> written up in the design notes in the repository. Thanks for watching."

---

## 准备清单（中文）

- 录屏前先跑一次程序，让终端里已有完整输出，避免录到编译过程。
- 语速按每分钟 130 词左右排练两遍，超过 5 分钟优先删「Collections」里 `ArrayList` 那段解释。
- 视频必须自己讲，四个支柱各指一处真实代码；不要照读整份 design notes。
- 上传到 SCU OneDrive 后设置「任何有链接的人可查看」，把链接放到提交备注里。