# Smart Parking Management System

**Data Structures & Algorithms [BIC2214]** · Lecturer: Dr. Syed Akhter Hossain · **Group 6 "Array of Hope"**
Nusaiba Saeerah · Ramisa Anjum Liana · Farhan Islam · Nasif Kadir Fardeen

A desktop app (Java Swing) for finding, reserving and managing parking bays. It uses the colours from our presentation. Every data structure it relies on (hash table, dynamic array, queue, stack) and every search and sort algorithm is **written by hand** in the `parking.dsa` package.

![Dashboard](screenshots/02-dashboard.png)

---

## 1. How to run it

You need **Java 8 or newer** (a JDK, e.g. Temurin from https://adoptium.net, with "Add to PATH" ticked).

| Way | What to do |
|---|---|
| **Quickest** | Windows: double-click **`Start (Windows).bat`**. Mac: double-click **`Start (Mac).command`** (if macOS blocks it, right-click → Open → Open). These run the ready-made `SmartParking.jar`. |
| **IntelliJ IDEA** | *File → Open* → choose the **`SmartParkingSystem` folder** (the folder, not a single file). If asked, pick a JDK under *File → Project Structure → SDK*. Choose **Smart Parking** in the run box (top right) → ▶. **Run Tests** is there too. |
| **VS Code** | Install the *Extension Pack for Java* → *File → Open Folder* → the **`SmartParkingSystem` folder** → *Run and Debug* (Ctrl+Shift+D) → **Smart Parking** → ▶. Do not use the "Run Code" ▷ button on a single file. |
| **Terminal** | `run.bat` (Windows) or `sh run.sh` (Mac/Linux). Or type the two commands below. |

```
javac -encoding UTF-8 -d out -sourcepath src src/parking/Main.java
java -cp out parking.Main
```

**What "compiling" means:** `javac` turns the `.java` source files into `.class` files that Java can run. The first command compiles everything into the `out` folder; the second runs it. IntelliJ, VS Code and `run.bat` do this for you. `SmartParking.jar` is already compiled.

**Log in** with one of the demo accounts (click them on the login page to fill them in):

| Role | Username / password | Can do |
|---|---|---|
| Supervisor | `admin` / `admin123` | everything, including Manage bays and History & revenue |
| Attendant | `staff` / `staff123` | reservations, check-in, check-out, bookings, DSA Lab, Test Lab |

Everything is saved automatically in the `data` folder. **Manage bays → Reset demo data** restores the starting state before a presentation.

---

## 2. Live demo script (slide 4: "Demo scenario")

1. **Dashboard:** the live lot map (4 / 10 free, as on our title slide). Click any bay for details.
2. **Reserve a bay:** type a new plate (e.g. `GHA 44-5566`), name and phone (e.g. `01712345678`). The nearest free bay is picked automatically. Press **Confirm reservation**.
   - *Double-booking demo:* choose **Choose a bay** and click a grey "Booked" bay. The summary warns you, and **Confirm** is blocked with the reason.
3. **Check in:** click the booking under "Arriving soon", then press **Check in now**.
4. **Fast-forward** the clock in the header with **+1 h** (twice) to simulate a long stay.
5. **Check out & pay:** click the car. The fee is worked out (e.g. 2 h 05 min → 3 h × Tk 30 = Tk 90). Choose Cash → **Exact** → **Pay & exit** to get the receipt.
6. **Waiting list (FIFO queue):** book every car bay for the same time, then the next car presses **Join waiting list**. Cancel any booking under **Bookings & queue**, and the first car in line gets that bay automatically.
7. **DSA Lab:** compare the three search methods on 10,000 bays, run the sorting race, look inside the hash table.
8. **Test Lab:** press **Run all tests** to run 102 automatic checks.

---

## 3. Data structures and algorithms (slide 5)

| Slide 5 plan | Our implementation (`src/parking/dsa`) | Used for | Cost |
|---|---|---|---|
| HashMap (slot ID → ParkingSlot) | `HashTable` (separate chaining, resizes at load 0.75) | bay by ID, plate → vehicle / booking / active session, users | O(1) average |
| ArrayList to list all bays | `DynamicArray` (doubles when full) | all bays (kept nearest-first), history, log | get O(1), add O(1) amortised |
| Queue for waiting reservations | `LinkedQueue` (linked list, FIFO) | the waiting list | enqueue / dequeue O(1) |
| *(extra)* Stack | `ArrayStack` (LIFO) | **Undo last bay change** | push / pop O(1) |
| Linear search for first free bay | `ParkingLot.findNearestFree`, `Searching.linearSearch` | nearest free bay | O(n) |
| O(log n) search | `Searching.binarySearch` | bay by ID on a sorted list (DSA Lab) | O(log n) |
| Sort bays by status, floor, distance | `Sorting.mergeSort` (+ `quickSort`, `insertionSort` for comparison) | bay table, history, bookings, activity log | O(n log n) |
| Overlap check against double booking | `Intervals.overlap`: start1 < end2 and start2 < end1 | every reservation and early check-in | O(1) per pair |
| Fee = duration × rate, rounded up | `FeeCalculator`: ceil(minutes / 60) × rate, min 1 h | check-out and receipts | O(1) |

The **DSA Lab** page shows all of this with live numbers: comparisons for each search, a binary search drawn step by step, a sorting race, and the hash table's buckets with their linked chains.

## 4. How the code is organised (slide 6: members' responsibility)

```
src/parking/
  Main.java                    start-up (--test runs the tests in the console)
  dsa/        our data structures and algorithms (shared)
  model/      ParkingSlot (Ramisa), Vehicle / Reservation / WaitingRequest (Farhan),
              ParkingSession (Nasif), enums, User, LogEntry
  service/    ParkingLot (all rules, integration: Nusaiba), FeeCalculator + ReceiptFormatter (Nasif),
              Validator, Clock, Storage, DemoData, PasswordHasher
  test/       SystemTests (102 checks)
  ui/         MainFrame, Theme (presentation colours), screens/, components/
```

## 5. Challenges from slide 7, and how the code handles them

- **Inaccurate status:** a bay's status is never stored; `ParkingSlot.getStatus()` works it out from the bay's data every time. Bookings nobody turns up for (no-shows) are released automatically when their time ends.
- **Double booking:** every new booking is compared with the bay's open bookings. Early check-ins and overstaying cars are also checked.
- **Fee errors:** integer maths, a single rate rule, and boundary tests (0, 1, 60, 61 and 150 minutes, and 24 hours).
- **Invalid input:** plates, names, phones, bay IDs, times and cash amounts are all validated, and errors show as a red message instead of a crash.
- **Scope creep:** the full software workflow is complete; no sensors or gate hardware.

## 6. If something goes wrong

- **"javac is not recognized":** you have Java but not the JDK. Install Temurin JDK and tick "Add to PATH".
- **Nothing happens / the window closes:** look for `error-log.txt` in the project folder.
- **IntelliJ says "Project JDK is not defined":** click *Setup SDK* and pick any JDK 8 or newer.
- **Start again from the demo data:** delete the `data` folder, or use **Reset demo data**.

Amounts are in **Bangladeshi Taka (Tk)**: Tk 30/hour for cars and Tk 15/hour for motorbikes. The currency is set in `service/Fmt.java`; the hourly rates can be changed in the app under **Manage bays**.
