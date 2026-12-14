# Progress log

Read this first in a new session. Newest entry on top.

## Where we are (2026-12-15)

Steps 1 to 4 of `december-plan.md` are done. That is the alpha, due 31 December.

| Part | State |
|---|---|
| Home screen with 5 squares | Works |
| Projects: list, add, tick, delete | Works, saved in Firestore |
| Anonymous sign-in | Works |
| Security Rules (`firestore.rules`) | Published and tested |
| Upcoming Exams | Not started (step 5) |
| Weekly Schedule, Grades, 25-5, study agent | Not started |

## Next

1. **Step 5, Upcoming Exams.** The student writes the first draft of `Exam.java` (fields `subject`,
   `date`, `framework`; use `Project.java` as the model). Then Claude reviews it, and builds the
   adapter, the list screen and a form with a date picker. Add `exams()` to `FirestorePaths`, and open
   the screen only after sign-in, like `openProjects()` in `MainActivity`.
2. **Step 6 (28-31 December).** Fix bugs, update diagrams, the student explains the app out loud.

## 2026-12-15

- Created the Firebase project `student-hub-ac760` and its database (location `eur3`).
- Added the Firebase libraries (Firestore, Authentication) and the `google-services` plugin.
- Replaced the dummy project list with live data from Firestore.
- Added the "New project" screen, saving the checkbox, deleting with a confirmation, and the empty-list
  message.
- Turned on anonymous sign-in and published Security Rules.
- Tested on an emulator: add, tick, restart, delete. Tested the rules with two temporary users: a user
  reaches their own data, everyone else gets 403.

## Known gaps

- A project added by hand in the console with a wrong field type (for example `done` as text) crashes
  the app.
- Uninstalling the app loses the anonymous account, and with it access to the data.
- The text is English only and the visual design is basic.
- `docs/architecture-viewer.html` still shows the old diagrams.
- Old test data (`test` and `users/testUser`) may still be in the console. It can be deleted.

## Still open

- Put the diagrams into the project book (`Student Hub.docx`).
- Ask the mentor whether the study agent counts for the bagrut bonus.
- Check the age terms and free-tier limits of the Google AI service.
- The student has not yet answered the check-yourself questions. Go over them before step 5:
  1. What is the difference between a collection and a document?
  2. How does the list find out about a new project?
  3. Why does the listener stop in `onStop`?
  4. Why does `Project` need an empty constructor?
  5. What is the difference between authentication and authorization?
  6. Why are the rules on Google's server and not in the app?
