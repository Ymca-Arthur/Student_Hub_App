# Student Hub — Architecture (Submission 2)

Screen Flow + UML class diagram for the "Architecture folder" submission (due before Hanukkah, per
`3 ספרינט נובמבר.pdf`). Design decisions below were made together in a mentoring session and are final
for this round — next step is transcribing this into the project book (`Student Hub.docx`).

Navigation: a Home screen with one square/card per feature; tapping a square opens that feature's
screen; system back button returns to Home. Five features, five screens, five Activities.

## Decisions made

- **Framework tagging** (School / Academic course / External class): `Project`, `ScheduleEntry` and
  `Exam` have a `framework` field in the design, because chapter A of the project book promises
  several frameworks side by side. In the code for `Project` only, so far.
- **Home screen squares**, renamed from the first draft:
  - Tasks → **Projects**
  - Timetable → **Weekly Schedule**
  - Exams → **Upcoming Exams**
  - Grades → **Grades** (unchanged)
  - Timer → **25-5** (Pomodoro Technique: 25 min work / 5 min break)
- **Class naming:** underlying Java classes renamed to match the labels, not just the button text.
  Already done in code for the Projects feature (`Task` → `Project`, `TaskAdapter` → `ProjectAdapter`,
  `item_task.xml` → `item_project.xml`, `R.id.taskRecyclerView` → `R.id.projectRecyclerView`), verified
  with a clean `git mv` + rename and a successful `./gradlew compileDebugJavaWithJavac`.
  - The "25-5" button is a label only — `25-5Activity` isn't a legal Java class name (can't start with
    a digit or contain a hyphen). Internal class name: **`PomodoroActivity`**, named after the actual
    technique so the code stays clear to read later even though the button just says "25-5."

## 1. Screen Flow

```mermaid
flowchart TD
    Home["Home Screen (MainActivity)<br/>5 feature squares"]
    Projects["Projects Screen"]
    Schedule["Weekly Schedule Screen"]
    Exams["Upcoming Exams Screen"]
    Grades["Grades Screen"]
    Pomodoro["25-5 Screen"]

    Home -->|tap Projects square| Projects
    Home -->|tap Weekly Schedule square| Schedule
    Home -->|tap Upcoming Exams square| Exams
    Home -->|tap Grades square| Grades
    Home -->|tap 25-5 square| Pomodoro

    Projects -.->|back button| Home
    Projects -->|tap Add project| AddProject["New Project Screen"]
    AddProject -.->|save or back| Projects
    Schedule -.->|back button| Home
    Exams -.->|back button| Home
    Grades -.->|back button| Home
    Pomodoro -.->|back button| Home
```

### Expanded branch screen flow (2026-12-16)

```mermaid
flowchart TD
    Home["Home dashboard (MainActivity)"]
    Home --> Projects["ProjectsActivity"] --> AddProject["AddProjectActivity (add / edit)"]
    Home --> Schedule["ScheduleActivity (Sun-Fri tabs)"] --> AddLesson["AddLessonActivity"]
    Home --> Exams["ExamsActivity"] --> AddExam["AddExamActivity (+ study plan, reminders)"]
    Home --> Grades["GradesActivity (+ What do I need?)"] --> AddGrade["AddGradeActivity"]
    Home --> Pomodoro["PomodoroActivity"] --> Stats["StatsActivity"]
    Home --> Stats
    Home --> QuickAdd["QuickAddActivity"]
    Home --> Account["AccountActivity"]
    Receiver["ReminderReceiver (alarm)"] -.->|notification tap| Exams
```

Solid arrows = user taps a square. Dashed arrows = system back button (default Activity back-stack
behavior — no extra code needed).

## 2. UML Class Diagram

```mermaid
classDiagram
    class Project {
        -String id
        -String title
        -String dueDate
        -boolean done
        -String framework
        +getTitle() String
        +getDueDate() String
        +isDone() boolean
        +getFramework() String
    }
    class ScheduleEntry {
        -String subject
        -String dayOfWeek
        -String startTime
        -String endTime
        -String framework
    }
    class Exam {
        -String subject
        -String date
        -String framework
    }
    class GradeEntry {
        -String subject
        -double score
        -double weight
    }

    class ProjectAdapter {
        -List~Project~ projects
        +onCreateViewHolder()
        +onBindViewHolder()
        +getItemCount() int
        +setProjects(List~Project~)
    }
    class FirestorePaths {
        +projects()$ CollectionReference
    }
    class AddProjectActivity {
        -String dueDate
        -save()
    }
    class ScheduleAdapter {
        -List~ScheduleEntry~ entries
    }
    class ExamAdapter {
        -List~Exam~ exams
    }
    class GradeAdapter {
        -List~GradeEntry~ grades
    }

    class MainActivity {
        +onCreate()
        -signIn()
        -openProjects()
    }
    class ProjectsActivity {
        -ProjectAdapter adapter
        +onCreate()
        +onDoneChanged()
        +onDeleteClicked()
    }
    class WeeklyScheduleActivity {
        +onCreate()
    }
    class ExamsActivity {
        +onCreate()
    }
    class GradesActivity {
        +onCreate()
        +calculateWeightedAverage() double
    }
    class PomodoroActivity {
        -int workMinutes
        -int breakMinutes
        -boolean isRunning
        +startTimer()
        +pauseTimer()
    }

    ProjectAdapter --> Project
    ScheduleAdapter --> ScheduleEntry
    ExamAdapter --> Exam
    GradeAdapter --> GradeEntry
    ProjectsActivity --> ProjectAdapter
    ProjectsActivity --> AddProjectActivity
    ProjectsActivity --> FirestorePaths
    AddProjectActivity --> FirestorePaths
    WeeklyScheduleActivity --> ScheduleAdapter
    ExamsActivity --> ExamAdapter
    GradesActivity --> GradeAdapter
    MainActivity --> ProjectsActivity
    MainActivity --> WeeklyScheduleActivity
    MainActivity --> ExamsActivity
    MainActivity --> GradesActivity
    MainActivity --> PomodoroActivity
```

## 3. Study agent (planned, not built)

The project's standout feature, chosen 2026-12-14. It also covers the January "external API" bonus
requirement. Not yet in the Screen Flow or UML diagrams above.

The student writes a request in Hebrew, such as "I have a math exam on Thursday and I'm weak at trig".
The agent adds the exam, checks the weekly schedule for free time, and plans 25-5 sessions as tasks.
The student sees what was added and can approve or delete it.

- **Model:** Google's Gemini through Firebase AI Logic, using function calling.
- **How it works:** the model asks for one of the app's functions (`addExam`, `getSchedule`,
  `addProject`), our Java code runs it, and the result goes back to the model.
- **Depends on:** Firebase, and the features it calls being built first.
- **Minimum version if time runs short:** the agent only adds exams and plans sessions.

## Status vs. the code today

- Projects reads, adds, ticks off and deletes items in Firestore (`ProjectsActivity`,
  `AddProjectActivity`, `FirestorePaths`). Each user signs in anonymously, and `firestore.rules` limits
  them to their own data.
- `MainActivity` is the 5-square Home hub, and `ProjectsActivity` holds the list. The other four
  squares only show "Coming soon".
- `ScheduleEntry`/`ScheduleAdapter`, `Exam`/`ExamAdapter`, `GradeEntry`/`GradeAdapter`,
  `PomodoroActivity`, `WeeklyScheduleActivity`, `ExamsActivity`, `GradesActivity` — none of these exist
  in code yet. They're diagram-only until built.

## Next steps

1. Get this diagram into the actual project book (`Student Hub.docx`) — redraw cleanly in draw.io (the
   sprint doc's suggested tool) or export/screenshot this Mermaid version.
2. Commit + push current work to GitHub (required by the sprint doc's hands-on section).
3. Build Upcoming Exams, then the other features, with the same Big 4 pattern.
