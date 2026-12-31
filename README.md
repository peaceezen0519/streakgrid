# Streakgrid

[![Tests](https://github.com/peaceezen0519/streakgrid/actions/workflows/ci.yml/badge.svg)](https://github.com/peaceezen0519/streakgrid/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/peaceezen0519/streakgrid)](https://github.com/peaceezen0519/streakgrid/releases/latest)
[![Licence: MIT](https://img.shields.io/badge/licence-MIT-blue)](LICENSE)

A small habit tracker that runs on your own computer. Click a day to mark it as done, and
see how many days in a row you have managed.

![Two habits, each with a row of the last 14 days, their current streak and their best one](docs/screenshot.png)

Inspired by [beaverhabits](https://github.com/daya0576/beaverhabits) by daya0576, which can
do much more. Streakgrid is written from scratch, with Spring Boot and
[htmx](https://htmx.org), using the
[htmx-spring-boot](https://github.com/wimdeblauwe/htmx-spring-boot) library by Wim Deblauwe.

## Run

Get [streakgrid.jar](https://github.com/peaceezen0519/streakgrid/releases/latest/download/streakgrid.jar)
from the latest release. It needs Java 21 or later, and nothing else:

```
java -jar streakgrid.jar
```

Then open <http://localhost:8080>. If that port is taken, add `--server.port=8081`.

Your habits are saved in a folder called `data`, inside the folder you start it from. To
back them up, stop the program and copy that folder.

## Build it yourself

Needs a JDK, version 21 or later. Maven is downloaded by the wrapper.

```
./mvnw package
```

This runs the tests and makes `target/streakgrid.jar`.

## What it does

- Shows the last 14 days of each habit.
- Counts the current streak and the best one. The current streak doesn't break before a day
  is over, so an open today is fine.
- Renames a habit without losing its days.
- Works with the keyboard, on small screens, and in light and dark mode.

## Limits

- There is no login. That is why it only accepts connections from the same computer. Don't
  change `server.address` unless you put something in front that asks for a password.
- It only answers to `localhost` and `127.0.0.1`. To use another name, for example with
  something in front, add `--streakgrid.hosts=habits.example`.
- Habits are daily. There are no weekly goals or reminders.

## How it works

The server sends finished HTML. When you click, htmx asks for only the part that changed
and puts it into the page, so there is no JavaScript to write.

- `HabitController` answers requests with the page or a part of it.
- `Habits` stores everything in an H2 database.
- `Streaks` counts days in a row.
- `templates/index.html` has the page and its parts.

Requests that change data need a header that htmx adds. Browsers don't let other websites
send it, so they cannot change your habits in the background. `WebsiteFilter` stops websites
that pretend to be Streakgrid by making their name lead to your computer.

## Licence

MIT. See [LICENSE](LICENSE).
