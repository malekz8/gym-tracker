# Gym CLI

A terminal workout tracker that stores your workout templates and tells you what weight to lift next.

## The Problem

Progressive overload means lifting a little more over time, but tracking it in notes means digging
through old sessions to see what I did last time and whether I've earned a weight jump. Gym CLI keeps
my templates and every logged set in one place and does that calculation for me, so at the gym I
can see the weight to use and log the session in under a minute.

## How It Works

![System diagram](docs/system-diagram.png)

- **Main menu**: shows today's scheduled workout and links to everything else.
- **Workout template manager**: create and edit templates (e.g. "Push Day"). Each exercise has a
  number of sets, a rep range (e.g. 8–12) and a weight increment (default 2.5).
- **Workout input manager**: walks through each exercise and set, asking for weight and reps.
  The weight is prefilled with the suggested weight, so you just press Enter if you lifted it.
- **Weight progression calculator**: uses *double progression* on the heaviest weight from last session:

  | Last session at that weight | Next suggestion |
    |---|---|
  | Every planned set reached the top of the rep range | weight + increment |
  | Every set fell below the bottom of the rep range | weight − increment |
  | Anything in between | same weight |

- **Weekly schedule**: assign a template to each weekday. The app shows today's workout, offers
  to log it, and can export the week as a `.ics` file for Google, Apple or Outlook calendars.
- **Data storage**: one SQLite file (`gym.db`) created automatically on first run.

### Changes from the original plan
- "Calendar sync" became a weekly schedule plus `.ics` export instead of live Google Calendar API
  sync. The API needs OAuth credentials and network access, which would stop the app from running
  straight after a clone.
- Each exercise stores a rep range and weight increment, because the calculator needs them.
- Template editing gained "change an exercise", which keeps logged history attached (removing
  and re-adding the exercise would delete it).

## Tech Stack

- **Language:** Java 17
- **Build:** Maven (through the included Maven Wrapper), maven-shade-plugin for a runnable jar
- **Data storage:** SQLite through the xerial `sqlite-jdbc` driver
- **Testing:** JUnit 5
- **Editor:** IntelliJ IDEA

## Setup

### Prerequisites
- JDK 17 or newer (`java -version` to check)
- Git

You don't need to install Maven: `./mvnw` downloads it the first time you run it.

### Run it
```bash
git clone [<your-repo-url> gym-tracker](https://github.com/malekz8/gym-tracker)
cd gym-tracker
./mvnw package          # Windows: mvnw.cmd package   (also runs the unit tests)
java -jar target/gym-cli.jar
```

Data is saved to `gym.db` in the current folder. To use a different file (handy for trying it out):
```bash
java -jar target/gym-cli.jar demo.db
```

Run only the tests: `./mvnw test`

In IntelliJ: **File → Open → pom.xml → Open as Project**, then run `gymcli.Main`.

### Example session

Creating a template:
```
=== Gym CLI ===
Today (Monday): rest day
1) Manage workout templates
2) Log a workout
3) Weekly schedule
0) Quit
> 1

--- Workout templates ---
1) List templates
2) Create template
3) Edit template
0) Back
> 2
Template name (e.g. Push Day): Push Day
  Exercise name: Bench Press
  Number of sets: 3
  Bottom of rep range: 8
  Top of rep range: 12
  Weight to add when you progress [2.5]:
Add another exercise? (y/n): n
Saved 'Push Day' with 1 exercise(s).
```

Logging a workout after a session where every set hit 12 reps (bad input gets re-prompted):
```
> 2
Which workout are you logging?
  1) Push Day
Number (0 to cancel): 1
Logging Push Day. Press Enter to accept a weight shown in [brackets].

Bench Press - 3 x 8-12 reps, +2.5 per jump
  Last time: 60x12, 60x12, 60x12
  Suggestion: every set hit 12 reps, go up to 62.5
  Set 1 weight [62.5]:
  Set 1 reps: 10
  Set 2 weight [62.5]:
  Set 2 reps: abc
Enter a whole number from 0 to 100.
  Set 2 reps: 9
  Set 3 weight [62.5]:
  Set 3 reps: 8
Workout saved.
```

Exporting the weekly schedule:
```
--- Weekly schedule ---
  Monday     Push Day   <- today
  Tuesday    rest day
  Wednesday  Pull Day
  Thursday   rest day
  Friday     Leg Day
  Saturday   rest day
  Sunday     rest day

1) Assign a workout to a day
2) Make a day a rest day
3) Export schedule to calendar (.ics)
0) Back
> 3
File name [gym-schedule.ics]:
Wrote /Users/you/gym-tracker/gym-schedule.ics
Import it into Google Calendar, Apple Calendar or Outlook.
```

## Roadmap

**Milestones**
- [x] Initialize git repository and project skeleton
- [x] Workout template creator and editor
- [x] Weight progression input
- [x] Weight progression calculator
- [x] Connect the app to the date for workout schedule sync

**Do (MVP)**
- [x] Workout template creation
- [x] Workout template editing
- [x] Weight progression inputs

**Schedule**
- [x] Calendar sync (weekly schedule + `.ics` export)
- [ ] Data import/export
- [ ] Backups

**Later**
- [x] Weight progression calculations
- [ ] In-app usage instructions
- [ ] Keyboard shortcuts
- [ ] Terminal themes / color customization
- [ ] Progression charts

## Demo

[Video walkthrough](https://youtu.be/fbSdHmQoYhE)
