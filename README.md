# Routine Timer (working name)

A calm, simple routine timer for people with ADHD (and anyone who loses track of time).
You set up a routine once, like "Morning", then the app walks you through it **one step at a time**
with a big timer that visibly shrinks, and rings when each step's time is up.

It is a helpful planning tool. It does not diagnose, treat or cure anything.

## What's in version 0.1

- **Routines** with steps, each with its own icon and time. Starts with a Morning routine; templates for
  Bedtime, Leaving the house, Start studying and After school.
- **Run mode**: one step on screen, a big shrinking ring, "+1 min", pause, and a big Done button.
  When time's up it doesn't rush you: it turns warm yellow and shows how far over you are.
- **Finish by**: set a time (e.g. 8:00 AM) and see "Done around 7:48 · 12 min early" or "3 min behind" live.
- **Alerts**: the phone rings when a step's time is up, even with the screen off. A countdown shows in the notification bar.
- **Streak** of days in a row with a finished routine, and a celebration at the end.
- **Free plan**: 2 routines, no ads. Premium (more routines and extras) is shown but not on sale yet.
- Everything stays on the phone. No account, no internet needed.

## Getting the app onto your phone

Every time code is pushed to GitHub, GitHub builds the app automatically.

1. On GitHub, open this repository and click the **Actions** tab.
2. Click the latest **Build app** run with a green check mark.
3. Scroll to **Artifacts** and download **RoutineTimer-apk**. It's a .zip; inside is `app-debug.apk`.
4. Send the .apk to your Android phone and open it. Allow installing from this source when Android asks.

Screenshots of every screen are rebuilt on each push and kept on the `screenshots` branch.

## Code layout

- `data/`: plain Kotlin (routines, timing rules). No Android code, so it can be shared with an iPhone version later.
- `storage/`: saves everything on the phone.
- `service/`: alarms and notifications.
- `ui/`: the screens (Jetpack Compose).
