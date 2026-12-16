# Mentor Notes — Student Hub

Running notes from mentoring sessions on this project. Newest at the bottom of each section as we go.
Class names below reflect the **current** code (`Project`, not the original `Task` — renamed partway
through, see "Renames" below).

## Project context

**App:** Student Hub (`app/src/main/java/com/example/studenthubapp`) — one Android app centralizing
everything a high-schooler needs to manage school: timetable, tasks/homework, exam countdown,
weighted grade average, and a Pomodoro study timer. Target audience: grades 10-12, especially students
juggling bagrut prep with extra academic frameworks. Source spec: `Student Hub.docx`
(`8200 Speedrun/Work that isnt code/`), Part A of the bagrut project book.

Competitive analysis (from the same doc) compared against:
- **My Study Life** — good personal planner, but no grade tracking and not in Hebrew.
- **Mashov** — the official Israeli school app; shows grades/attendance, but only teacher-entered data,
  no personal task/study tools.

Student Hub's pitch: combine both, add a weighted bagrut-average calculator and Pomodoro timer, all
in Hebrew.

**Curriculum context:** `3 ספרינט נובמבר.pdf` (same folder) is the mentor's November sprint plan:
4 hours teaching RecyclerView architecture, 4 lab hours to (1) integrate it into your own project with
dummy data and (2) use AI to draft a UML diagram. Page 2: **Submission 2 — "Architecture folder,"
due before Hanukkah break** — a Screen Flow diagram (all screens + navigation arrows) and a UML class
diagram, both meant to be AI-assisted rather than invented from scratch.

## Git history so far

- `37f15ff` — *"Rename Task to Project and add architecture docs"*. Renamed `Task`/`TaskAdapter`/
  `item_task.xml` to `Project`/`ProjectAdapter`/`item_project.xml` to match the finalized Home-screen
  naming. Added more dummy data + Logcat tracing to observe RecyclerView recycling. Added
  `docs/architecture.md` (Screen Flow + UML class diagram) and `docs/architecture-viewer.html`
  (rendered version). **Pushed to GitHub.**
- `0055a6b` — *"started learning about app structure and applied my app idea into the IDE"*. Removed
  the tutorial `SecondScreen` (placeholder greeting screen) and the default generated test files.
  Added the first real Student Hub feature: a task list using the RecyclerView "Big 4" pattern (see
  below) with hardcoded dummy data. (At this point the class was still called `Task`, later renamed —
  see `37f15ff` above.)
- `a5f63d6` — added the tutorial `SecondScreen` (greeting + back button) — since removed.
- Earlier commits (`68ce07f`, `ddf9d3a`, `966e57d`, ...) — early scaffolding/placeholder commits.

## Concept: RecyclerView and the "Big 4"

**The problem it solves:** if you tried to render a list of thousands of items by creating one `View`
object per item up front, you'd run out of memory and the UI would freeze. RecyclerView instead
creates just enough `View`s to fill the visible screen (plus a small buffer), and as you scroll, it
**reuses ("recycles") those same View objects** and just swaps the data/content inside them, rather
than destroying and recreating views.

Four pieces every RecyclerView list needs:

1. **Model** (`Project.java`) — plain Java class describing one item: `title`, `dueDate`, `done`.
   `title`/`dueDate` are `final` (facts that don't change); `done` is mutable because the user can
   toggle it via the checkbox.
2. **Row XML** (`item_project.xml`) — layout for a single row: checkbox + title + due-date text, each
   view given an `android:id` so Java code can find it.
3. **ViewHolder** (`ProjectAdapter.ProjectViewHolder`) — holds references to a row's views, found via
   `findViewById` **once**, in the constructor, and cached as `final` fields. This is the actual
   performance mechanism: without caching, `findViewById` (a tree search) would re-run every time a
   row scrolls into view.
4. **Adapter** (`ProjectAdapter`) — bridges the data list and the recycled `ViewHolder`s. Three
   required methods:
   - `onCreateViewHolder` — called rarely, only when a genuinely new row is needed (inflate XML, build
     a ViewHolder). Expensive, so RecyclerView minimizes calls to it.
   - `onBindViewHolder` — called constantly as you scroll: puts a (possibly different) `Project`'s data
     into an existing, possibly-reused `ViewHolder`. Cheap, called often.
   - `getItemCount` — total number of items, so RecyclerView knows scrollbar size and list bounds.

**MainActivity's job:** give the `RecyclerView` a `LayoutManager` (arrangement — vertical list here)
and an `Adapter` (data source). Currently uses a hardcoded `List<Project>` as stand-in "dummy data"
until a real data source (e.g. Firebase, per the sprint plan's December sprint) is wired in.

**Verified live:** ran the app, filtered Logcat by tag `RecyclerDemo` — over one scroll session,
`onCreateViewHolder` fired 17 times total while `onBindViewHolder` fired 43 times, and scrolling back
up through already-seen rows produced zero new `onCreateViewHolder` calls — confirms the same ~17
row objects were being reused throughout, regardless of how much scrolling happened.

## The stale-listener recycling bug (why `onBindViewHolder` clears the checkbox listener first)

```java
holder.doneCheckbox.setOnCheckedChangeListener(null);      // detach stale listener first
holder.doneCheckbox.setChecked(project.isDone());           // now safe to change visual state
holder.doneCheckbox.setOnCheckedChangeListener((buttonView, isChecked) -> project.setDone(isChecked));
```

Because ViewHolders are **reused** across different `Project`s as you scroll, a checkbox's listener
from a previous bind is a lambda that closed over the *previous* `Project` object. If you call
`setChecked(...)` to update the visual state while that stale listener is still attached, and the
checked state actually changes, it fires the *old* listener — silently writing `setDone(...)` onto the
wrong (now off-screen) `Project`. Detach → update visuals → reattach a fresh listener bound to the
*current* project, every bind, avoids this.

Concrete trace (3-row screen, scrolling item index 0 off-screen so its ViewHolder gets recycled to
show index 3): if the "index 0" listener isn't cleared before `setChecked` runs for "index 3", ticking
or unticking during that rebind would corrupt index 0's `done` value even though the user never touched
it — because index 0 is no longer even on screen.

## UML — what it actually is

A UML **class diagram** is just your Java class declarations drawn as boxes instead of typed as code:
class name on top, fields (`-` = private) in the middle, methods (`+` = public) at the bottom. An
arrow between two boxes (e.g. `ProjectAdapter --> Project`) means one class holds/uses the other —
same information as reading `private final List<Project> projects;` in the code, just visual. The
point of drawing it *before* writing code for the remaining 4 screens is to decide what classes/fields
are needed while it's still cheap to change your mind.

## Demo: watching recycling happen live

With only 4 dummy items, everything fit on one screen and recycling never actually triggered — nothing
to observe. Added more dummy data (20 items total, now in `ProjectsActivity.java`) so the list scrolls, plus
`Log.d(TAG, ...)` calls in `ProjectAdapter`'s `onCreateViewHolder`/`onBindViewHolder` (tag
`"RecyclerDemo"`) to watch the create-vs-bind frequency in Logcat while scrolling. Both are marked as
temporary/demo in comments — safe to trim once the concept is solid.

## Architecture folder (Submission 2) — decisions made

- **Framework tagging** (tracking whether an item belongs to School / Academic course / External
  class): a `framework` field on `Project`, `ScheduleEntry` and `Exam` in the diagram, matching chapter A
  of the project book. Not in the code yet.
- **Home screen squares:** Projects, Weekly Schedule, Upcoming Exams, Grades, 25-5 (Pomodoro
  Technique). Renamed from an initial draft (Tasks/Timetable/Exams/Grades/Timer).
- **Class naming matches the labels**, not just button text — already done in code for Projects
  (`Task`→`Project` etc., see git history above). The "25-5" button label maps to an internal class
  called `PomodoroActivity` (digits/hyphens aren't legal in a Java class name).
- Full Screen Flow diagram + UML class diagram: `docs/architecture.md` (renders natively on GitHub) and
  `docs/architecture-viewer.html` (a bigger, styled rendering of the same two diagrams, also published
  as a Claude artifact for quick viewing without opening the repo).

## Concept: Activities, Intents and the Home hub (2026-12-14)

- An **Activity** is one screen. `MainActivity` is now the Home hub; the project list moved to
  `ProjectsActivity`.
- Every Activity must be declared in `AndroidManifest.xml`, or opening it crashes the app.
  `exported="false"` means only this app can open it. `MainActivity` is `exported="true"` because the
  phone's launcher has to open it.
- An **Intent** is a request to Android. `new Intent(this, ProjectsActivity.class)` plus
  `startActivity` means "open that screen". The new screen goes on top of a stack, and the back button
  pops it, which returns to Home with no extra code.
- A **click listener** is code handed to a button to run later, when it is tapped. `v -> ...` is a
  lambda, a short way to write that code.
- A **Toast** is a short popup message. Used for the four screens not built yet.
- A checked box is forgotten after going back to Home: the list is created again in `onCreate` every
  time the screen opens, and nothing is saved. Saving it is Firestore's job.

## Decision: the study agent (2026-12-14)

The app's standout feature is an AI agent that acts inside the app (details in
`docs/architecture.md`, section 3). Order of work: Firebase with Projects and Exams in December, then
the other screens and the agent in January.

A chatbot only answers with text. An **agent** can also ask the app to run functions, and our code
decides what each function does.

Still to check:
- Ask the mentor whether it counts for the bagrut bonus.
- Age terms and free-tier limits of the Google AI service. It may need a parent's or the school's
  account.

## Concept: Firebase and Firestore (2026-12-15)

- A **cloud database** stores data on a server instead of only on the phone, so it survives closing or
  reinstalling the app and can be seen from the Firebase console.
- **Firestore** organizes data as **collections** (folders) of **documents** (files). A document holds
  fields, each a name and a value, like a `Map`. A document can hold its own sub-collections.
- `google-services.json` tells the app which Firebase project is its own. The **google-services Gradle
  plugin** reads it when the app is built.
- A **library** is code someone else wrote that the app uses, listed under `dependencies`. The
  **Firebase BoM** picks matching versions for all Firebase libraries.
- Writing is **asynchronous**: `set(...)` returns immediately and the app keeps running. Later, either
  the success listener or the failure listener is called. Waiting on the spot would freeze the screen.
- With no internet, Firestore keeps the write on the phone and sends it later, so neither listener is
  called until the server answers.
- First test (15 Dec): the app saved `test/connection` and it showed up in the console. That code has
  since been removed.

## Concept: reading and changing data (2026-12-15)

- **CRUD** = create, read, update, delete: `add`, `addSnapshotListener`, `update`, `delete`.
- A **snapshot listener** runs once with the current data, then again after every change, even one made
  in the console. The screen never asks "did anything change?".
- The listener starts in `onStart` and is removed in `onStop`, so a hidden screen doesn't keep
  downloading. These are part of the **Activity lifecycle**.
- `toObjects(Project.class)` turns documents into Java objects. It needs an empty constructor, and the
  getter names must match the field names (`isDone` matches `done`). `@DocumentId` puts the document's
  name into `id`, which `update` and `delete` need.
- The app no longer changes its own list. It changes the database, and the listener updates the list.
- An **interface** (`ProjectAdapter.Listener`) lets the adapter report a tap without knowing what the
  screen will do with it. The adapter draws; the Activity talks to Firestore.
- `notifyDataSetChanged()` redraws the whole list. Simple, and fine for a short list.
- `onSaveInstanceState` keeps a value when the screen is rebuilt, such as on rotation.
- A field with the wrong type in the console (for example `done` as text) crashes the app, and a
  document with no `dueDate` doesn't appear, because the list is sorted by it.

## Concept: sign-in and Security Rules (2026-12-15)

- **Authentication** answers "who are you?". **Authorization** answers "what may you do?".
- **Anonymous sign-in** gives each installation a user id (`uid`) with no name or password. Uninstalling
  the app loses that id, and with it access to the data.
- Data is stored at `users/{uid}/projects`.
- **Security Rules** (`firestore.rules`) run on Google's server, not in the app. That matters: someone
  can change an app or skip it and call the database directly, but cannot skip the rules.
- The rule: allowed only if signed in **and** your `uid` equals the `{userId}` in the path.
- Editing `firestore.rules` changes nothing until it is published in the console.
- `google-services.json` and its API key only say which project to talk to. They are not a password;
  the rules are what protect the data.
- Rules published and tested on 15 Dec: a user can read and write their own data (allowed). Another
  user, or someone not signed in, gets error 403 (refused).

## Expanded branch: new concepts (2026-12-16)

This branch (`claude/student-hub-expanded-r7vhs2`) is a bigger version of the app, built separately from
`master`. Each idea below is used somewhere in it; the file name says where to look.

- **One file per feature for strings** (`strings_exams.xml`, `strings_grades.xml`...). Android merges every
  file in `res/values` into one list, so the names must be unique across all of them.
- **Hebrew translation** (`res/values-iw/`). Same names, Hebrew text. The phone picks the folder by its
  language. `start`/`end` instead of `left`/`right` so the layouts flip for right-to-left.
- **Plurals** (`<plurals>`, `getQuantityString`): "1 class" vs "3 classes". Hebrew has more forms.
- **Styles and themes** (`styles.xml`, `themes.xml`, `colors.xml`, `dimens.xml`). A style is a named bundle of
  attributes; the theme sets the default card and button style for the whole app. Dark mode = the same
  color names in `values-night/colors.xml`.
- **`<include>`** (`include_framework_group.xml`, `include_home_tile.xml`): one piece of layout reused on
  several screens.
- **Edit = the Add screen with extras.** If the Intent has an `"id"`, the form fills itself and saves with
  `.document(id).set(...)` instead of `.add(...)`.
- **`.document()` before saving** (`AddExamActivity`): makes the id first, so we can set a reminder for it.
- **Queries on one field only.** A filter on one field plus a sort on another needs a composite index, so we
  filter in Firestore and sort in Java (`Collections.sort`).
- **`@Exclude`** (`Exam.daysLeft()`): a computed method Firestore should not save.
- **Weighted average** (`GradeCalculator`): sum(score x weight) / sum(weight). "What do I need" is the same
  formula solved for the next score.
- **TreeMap / LinkedHashMap**: a Map that keeps keys sorted / in insertion order.
- **AlarmManager + BroadcastReceiver** (`ReminderScheduler`, `ReminderReceiver`): run code at a time, even
  when the app is closed. Alarms are lost on restart, so the exams screen sets them again.
- **Notifications** (`NotificationHelper`): channels (Android 8+), the runtime permission (Android 13+),
  `PendingIntent` to open a screen on tap.
- **CountDownTimer** (`PomodoroActivity`): ticks every second. We save the *end time*, not the seconds left,
  so rotation does not lose time. `FLAG_KEEP_SCREEN_ON` while it runs.
- **SharedPreferences**: small settings saved on the phone (last subject, 25-5 or 50-10).
- **Account linking** (`AccountActivity`): `linkWithCredential` turns the guest account into an
  email/password account with the same `uid`, so all data stays.
- **AuthStateListener**: tells the screen when the user signs in or out.
- **Regular expressions** (`QuickAddParser`): reading "מבחן במתמטיקה ב-12/1" into an exam.
- **Pure Java helpers + JUnit tests** (`app/src/test/`): code with no Android imports can be tested on the
  computer in a second, without a phone.
- **Non-transitive R classes**: a library attribute is read through that library's R
  (`androidx.appcompat.R.attr.colorError`), not our own `R`.
- **Typing a view by its parent class** (`View`, `CompoundButton`): the layout can change the exact widget
  without breaking the Java.

## Open threads / next steps

- **Still needs to happen:** get the finalized diagram into `Student Hub.docx` (the real project book)
  — redraw in draw.io (the sprint doc's suggested tool) or export/screenshot the Mermaid version. This
  is the one sprint-doc requirement not yet done — everything else in Submission 2's engineering task
  is complete and pushed.
- The Home hub + `ProjectsActivity` split is done. Still to build: the other 4 screens (`WeeklyScheduleActivity`/`ExamsActivity`/`GradesActivity`/
  `PomodoroActivity`) using the same Big 4 pattern, one at a time — none of their Model/Adapter classes
  exist in code yet, only in the diagram.
- Projects is connected to Firestore with anonymous sign-in. Next: Exams.
