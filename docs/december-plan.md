# December sprint plan: Firebase alpha

Written 2026-12-14. **Goal by 31 December:** Projects and Upcoming Exams read from and write to
Firestore, with basic Security Rules and no dummy data.

Claude writes the code, following "How we work" in `CLAUDE.md`. A step is done when it works on a
phone or emulator **and** the student can explain it.

## Steps

| # | Dates | Claude does | Student does | Done when | To understand |
|---|---|---|---|---|---|
| 1 | 14-16 Dec | Adds the Firebase libraries | Creates the Firebase project, adds `google-services.json` to `app/`, creates the database | A test item shows up in the Firebase console | What a cloud database is; collections and documents |
| 2 | 17-18 Dec | Reads the project list from Firestore, removes dummy data | Adds items in the console and watches the app update | The list comes from the cloud | Listeners, asynchronous code |
| 3 | 19-21 Dec | "Add project" form, saving the checkbox, deleting | Tests add, tick, delete | Changes survive closing the app | Create, read, update, delete |
| 4 | 22-23 Dec | Anonymous sign-in and Security Rules | Enables Anonymous sign-in, publishes the rules | One user cannot read another's data | Authentication vs. authorization |
| 5 | 24-27 Dec | Upcoming Exams screen: model, adapter, form with date picker | Writes the first draft of the `Exam` class | Exams can be added and are sorted by date | The Big 4 again, on your own |
| 6 | 28-31 Dec | Fixes bugs, updates the diagrams | Tests everything, explains the app out loud, commits and pushes | Alpha is submitted | The whole flow from tap to database |

## Data design

- `users/{userId}/projects/{projectId}`: `title`, `dueDate`, `done`, `framework`
- `users/{userId}/exams/{examId}`: `subject`, `date`, `framework`
- Dates are saved as `yyyy-MM-dd` text, so they sort correctly and the study agent can use them later.

## Risks

- Test-mode rules let anyone read and write, and expire. Step 4 replaces them.
- An anonymous account is lost if the app is uninstalled. A real login can come later.
- If time runs short, step 5 moves to January. Steps 1 to 4 are the alpha.

## Not in December

Weekly Schedule, Grades, 25-5, the study agent, Hebrew text and visual design.
