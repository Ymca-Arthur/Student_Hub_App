# Student Hub

Bagrut final project: an Android app (Java, XML layouts) that puts a high-schooler's school life in one
place: projects/homework, weekly schedule, upcoming exams, grades and a 25-5 (Pomodoro) timer.

Standout feature (planned): a study agent that adds exams and plans study sessions from a Hebrew
request. See `docs/architecture.md`, section 3.

## Deadlines (set 2026-12-14)

| When | What |
|---|---|
| End of December 2026 | Working alpha: UI reads and writes Firestore, basic Security Rules, no dummy data |
| January 2027 | External API (bagrut bonus), debugging, "database" chapter of the project book |
| February 2027 | **Code freeze**: all code and everything else for the project is finished. Plan for 1 Feb |
| February to June 2027 | No new features. Study the project |
| June 2027 | The student has to know everything in it |

## How we work

Claude may write the code. The condition: the student has to understand all of it, and will be
examined on it.

For every code change:

1. Say what you are about to build and why, before writing it.
2. Keep it simple enough to explain out loud. Choose the plain, standard Android way over the clever
   one. No new library or pattern without saying what it is for.
3. Make small steps: one feature or concept at a time.
4. Afterwards, walk through what each changed file does, in plain language.
5. Add new concepts to `docs/mentor-notes.md`, which is the study material for February to June.
6. Offer a few check-yourself questions about what was just written.

## Conventions

- Java, not Kotlin. XML layouts, not Compose.
- Lists use the RecyclerView "Big 4": model, row XML, ViewHolder, adapter.
- User-visible text goes in `res/values/strings.xml`.
- Check the build with `./gradlew assembleDebug`.

## Docs

- `docs/progress.md`: **read first.** Current state and next steps; update it at the end of each session
- `docs/december-plan.md`: steps and dates for the Firebase alpha
- `docs/architecture.md`: Screen Flow and UML class diagram (keep in step with the code)
- `docs/mentor-notes.md`: concepts, decisions and open threads
- `app/3 ספרינט נובמבר.pdf`: the mentor's November sprint plan
