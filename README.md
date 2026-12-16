# Wyntrix Library

Wyntrix Library is a small lending-desk app for one library counter. It keeps the catalogue, the
members and the loan records in one place, and you use it in a browser.

Start it and open `http://localhost:8080`. That is the whole setup.

The app is one Spring Boot process. It serves a JSON API and the HTML/CSS/JS front end from the
same jar, and it stores everything in an embedded H2 database file next to the launcher. There is
no database server to install, no Node build step and no account to create. The ready-made
packages for Windows and Linux carry their own Java runtime, so the target machine does not need a
JDK.

If you want the longer story — what the app does, how it is put together and what is still
missing — see [PROJECT_REPORT.md](PROJECT_REPORT.md).

## Quick start

### Windows package

1. Unpack `wyntrix-library-1.0.0-windows-x64.zip` anywhere you like.
2. Double-click `run.cmd`.

A console window opens with the server log. The browser opens a few seconds later, once Spring
has started. Keep the console open while you use the app. Press Ctrl+C or close the window to
stop the server.

Windows SmartScreen may warn the first time because `run.cmd` is an unsigned file from the
internet. Choose "More info" and then "Run anyway" if you trust where the folder came from.

### Linux package

```sh
tar -xzf wyntrix-library-1.0.0-linux-x64.tar.gz
cd wyntrix-library-1.0.0-linux-x64
chmod +x run.sh
./run.sh
```

The launcher restores the executable bit on the bundled runtime if unzipping dropped it, then
tries `xdg-open` (or `open` on a Mac) after five seconds. If it cannot find a browser opener, open
`http://localhost:8080` yourself. The server is already running.

### From source

You need a JDK 17 or newer. The project carries a Maven wrapper, so Maven itself does not need to
be installed.

```sh
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Then open `http://localhost:8080`. For a jar you can move around:

```sh
./mvnw -DskipTests package
java -jar target/library-management-1.0.0.jar
```

The first build downloads Maven and the dependencies, so it needs an internet connection and
takes a few minutes. Later builds are much quicker.

## The screens

There are four screens in one page. A fixed sidebar on the left switches between them, and the
header on the right holds Refresh and the Dark mode switch.

### Dashboard

The landing screen shows six counters: titles, copies on the shelf, books on loan, overdue loans,
members and completed loans. Under them are two panels. "Latest borrowing" lists the six most
recent loan records, newest first. "Needs attention" lists the overdue loans, each with a Return
button.

### Books

The catalogue. The search box filters on title, author, ISBN and category as you type. It waits
200 ms after the last keystroke before it calls the API, so a fast typist does not fire a request
per character. The category and availability dropdowns narrow the list further.

Each row has Borrow, Edit and Delete. Borrow is greyed out when every copy of that title is out,
so you cannot start a loan that would fail.

The Add and Edit dialogs have these fields:

| Field | Required | Notes |
| --- | --- | --- |
| Title | yes | up to 200 characters |
| Author | yes | up to 150 characters |
| ISBN | yes | up to 20 characters, must be unique |
| Category | no | up to 80 characters; free text, also drives the filter dropdown |
| Publisher | no | up to 120 characters |
| Year | no | 0 to 2100 |
| Total copies | yes | 1 to 10000 |
| Description | no | up to 1000 characters |

### Members

Everyone who can borrow, with email, phone, role, the date they joined and how many books they
hold right now. The search box looks at name, email and phone. Borrow on a member row opens the
loan dialog with that person already selected, which is how the desk works: the reader is standing
in front of you.

A member has a name (up to 120 characters), an email (valid format, unique, up to 160 characters),
an optional phone number (up to 30 characters) and a role: Member or Librarian. The role is
informational for now. Both roles can borrow and both appear in the same list.

### Borrowing

The loan ledger. Tabs filter it to All, Active, Overdue or Returned. Open loans have a Return
button; returned loans stay in the list with their return date so the history does not disappear.
"Borrow a book" opens the loan dialog with a book, a member and a loan period (1 to 365 days,
default 14).

### Dialogs and errors

The add, edit and confirm dialogs are native browser `<dialog>` elements. Validation runs on the
same record types the services use, so the rule in the form and the rule in the backend are the
same rule. When a service refuses something (a duplicate ISBN, a book that still has copies on
loan), the dialog stays open, shows the message, and you keep everything you typed. Field errors
also mark the offending input.

## How it is built

The backend is Spring Boot 3.3.5 on Java 17, split into the usual packages:

| Package | Job |
| --- | --- |
| `domain` | JPA entities: `Book`, `User`, `Loan`, `Role` |
| `repository` | Spring Data interfaces with the search and count queries |
| `service` | The rules: duplicate checks, copy counting, borrowing and returning |
| `dto` | Request and response records, with the validation annotations |
| `web` | REST controllers and one exception handler |
| `config` | `DataSeeder`, which fills an empty database with sample data |
| `error` | `BusinessException` and `NotFoundException` |

The front end is plain HTML, CSS and JavaScript in `src/main/resources/static`. No framework and
no bundler: for four screens, a build step costs more than it saves. Everything lives in three
files:

- `index.html` holds the shell: sidebar, header, an empty `<main>` and one `<dialog>`.
- `assets/styles.css` holds the layout and the colour tokens for both themes.
- `assets/app.js` holds a tiny router and a render function per screen. It talks to the API with
  `fetch` and rebuilds only the table bodies when a filter changes, so typing in a search box
  never loses focus.

Spring Boot serves `index.html` at `/` and the two assets under `/assets/` from the same jar as
the API. There is no CORS setup, because there is only one origin.

## The API

Every endpoint returns JSON. Errors come back in one shape:

```json
{"message": "A book with ISBN 9780132350884 already exists", "fieldErrors": {}}
```

`fieldErrors` maps a form field name to its message when the problem is about a field; otherwise
it is `{}`.

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/api/stats` | Counters for the dashboard |
| `GET` | `/api/books?q=&category=&availability=` | Search the catalogue; `availability` is `all`, `available` or `unavailable` |
| `GET` | `/api/books/categories` | The distinct categories, for the filter |
| `GET` | `/api/books/{id}` | One book |
| `POST` | `/api/books` | Add a book, `201` on success |
| `PUT` | `/api/books/{id}` | Change a book |
| `DELETE` | `/api/books/{id}` | Delete a book, `204` on success |
| `GET` | `/api/members?q=` | Search members |
| `GET` | `/api/members/{id}` | One member |
| `POST` | `/api/members` | Add a member, `201` on success |
| `PUT` | `/api/members/{id}` | Change a member |
| `DELETE` | `/api/members/{id}` | Delete a member, `204` on success |
| `GET` | `/api/loans?status=` | The ledger; `status` is `all`, `active`, `overdue` or `returned` |
| `POST` | `/api/loans` | Borrow a copy |
| `POST` | `/api/loans/{id}/return` | Mark a loan returned |

A book body looks like this:

```json
{
  "title": "Clean Code",
  "author": "Robert C. Martin",
  "isbn": "9780132350884",
  "category": "Technology",
  "publisher": "Prentice Hall",
  "publishedYear": 2008,
  "totalCopies": 4,
  "description": "A handbook of agile software craftsmanship."
}
```

A member body: `{"name": "...", "email": "...", "phone": "...", "role": "MEMBER"}`, where `role`
is `MEMBER` or `LIBRARIAN`.

Borrow a copy:

```sh
curl -X POST http://localhost:8080/api/loans \
  -H "Content-Type: application/json" \
  -d '{"bookId":1,"userId":2,"dueInDays":14}'
```

`dueInDays` is optional; without it the loan runs for 14 days. A loan response has `status` set
to `ACTIVE`, `OVERDUE` or `RETURNED`, plus `daysOverdue` for late loans.

Status codes:

- `400` for a broken business rule (no copies left, duplicate ISBN, a member who still holds
  books, lowering copies below what is on loan) or failed validation. The `message` is a sentence
  you can show as-is.
- `404` when a record does not exist, when the path is unknown ("This address does not exist"),
  or when the method is wrong for that path.
- `500` only for a real unexpected failure. It is logged on the server and comes back as
  "The server could not complete this request".

The public word is "member" even though the entity is called `User`, because that is what the desk
says. The rename is confined to `MemberController`.

## Business rules

- A book needs a title, an author and an ISBN. The ISBN must be unique, compared without case.
- A book has `totalCopies` and `availableCopies`. Available copies cannot be negative, and the
  total cannot drop below the number of copies currently on loan. A new book starts with every
  copy available.
- You can borrow only when the book has at least one free copy and the member exists. Borrowing
  lowers the available count by one.
- A loan is overdue when it is still open and its due date is before today.
- Returning a loan sets the return date to today and adds one copy back, capped at the total. A
  loan can be returned once; a second try gets a message with the original return date.
- You cannot delete a book while any copy of it is on loan, and you cannot delete a member who
  still holds a book. Deleting either one also removes its returned loan history. That is a
  limitation, not a feature — see "Known limits".
- A member email must look like an email address and must be unique, compared without case.

## Light and dark themes

The header carries a Dark mode switch on the right, next to Refresh. It flips the whole page at
once: cards, tables, dialogs, form fields, dropdowns and the toast. The choice is kept in
`localStorage`, so your next visit opens the way you left it. If you have never chosen, the page
follows your operating system setting on the first visit.

The styling takes Material 3 as inspiration rather than a theme library bolted on. The top of
`styles.css` declares the palette as custom properties — `--primary`, `--surface`, `--on-surface`,
`--outline`, `--error` and so on — and every rule below uses those names and never a literal
colour. `[data-theme="dark"]` redefines the same names, so the switch is one attribute on `<html>`.

Adding a colour means adding one token to both blocks and using it in the rules. There is no list
of per-component dark overrides to keep in step. The dark palette is not the light one inverted:
the surfaces stay nearly neutral (about `#101614`), the accent is lifted to `#4dd0b8` so it reads
on charcoal, and table dividers, badges and shadows are tokens too.

## Where the data lives

H2 stores everything in one file: `data/librarydb.mv.db` next to the launcher. Back up that one
file, or copy the whole folder, and the library moves to another machine with its records intact.
Set `LIBRARY_DATA_DIR` to keep the database somewhere else.

The database starts empty on a fresh install. The seeder then adds eight books, four members
(three members and one librarian) and four loans — two of them overdue — so the screens are not
blank on a first run. It seeds only when both the books table and the members table are empty.
To start again from scratch, stop the app and delete the `data` folder.

H2 runs in file mode with `AUTO_SERVER=TRUE`. That lets a second process open the same file, so
you can stop the app, inspect the data with a database tool, and start it again without unlocking
anything.

### Backing up and moving

1. Stop the app so the database is closed cleanly.
2. Copy the `data` folder (or just `librarydb.mv.db`).
3. To restore, put the file back in the `data` folder and start the app.

## Configuration

| Variable | Default | What it does |
| --- | --- | --- |
| `LIBRARY_PORT` | `8080` | Port the server listens on |
| `LIBRARY_ADDRESS` | `127.0.0.1` | Network interface to bind. `0.0.0.0` exposes the app to other machines |
| `LIBRARY_DATA_DIR` | `./data` | Folder that holds `librarydb.mv.db` |
| `JAVA_OPTS` | unset | Extra Java flags for the launchers, for example `-Xmx256m` |

Examples:

```sh
LIBRARY_PORT=8081 ./run.sh
LIBRARY_ADDRESS=0.0.0.0 LIBRARY_PORT=8080 ./run.sh
```

The server listens on localhost only by default. There is no login, so treat `0.0.0.0` as a
decision about who you trust on your network, not as a convenience.

## Building a package

```sh
sh scripts/build-dist.sh
```

The script builds the jar with `mvn clean package` (so stale files in `target/` cannot end up
inside the jar), downloads a Temurin 21 runtime once into `.tools/runtime-cache`, and writes:

- `dist/wyntrix-library-1.0.0-windows-x64.zip`
- `dist/wyntrix-library-1.0.0-linux-x64.tar.gz`

Each package holds the jar under `app/`, both launchers, a short `README.txt`, an empty `data/`
folder and a private `jre/` runtime. The target machine needs nothing installed.

What the build machine needs: a JDK (the script picks `JAVA_HOME` or a JDK under `.tools/jdk-*`),
`curl`, `tar`, `unzip` and — on a machine where `zip` exists — `zip`. Without `zip` it falls back
to the JDK's `jar` tool. A package build takes two to three minutes, mostly the runtime download
and compression. The first build downloads the jar dependencies too.

## Project layout

```
pom.xml                         Spring Boot parent, web + JPA + validation
mvnw, mvnw.cmd                  Maven wrapper
run.cmd, run.sh                 Launchers: start the jar, open the browser
scripts/build-dist.sh           Builds the portable packages
scripts/README-dist.txt         The README that ships inside a package
README.md                       This file
PROJECT_REPORT.md               Longer project report: design, data model, testing, future work
src/main/java/.../domain        JPA entities
src/main/java/.../repository    Spring Data queries
src/main/java/.../service       Business rules
src/main/java/.../dto           Request and response records
src/main/java/.../error         Business and not-found exceptions
src/main/java/.../web           REST controllers and the error handler
src/main/java/.../config        Sample data seeder
src/main/resources/static       The front end: index.html, assets/styles.css, assets/app.js
src/main/resources/application.properties
data/                           H2 database (created on first run, not in version control)
dist/                           Built packages (not in version control)
.tools/                         Local JDK, runtime cache and logs (not in version control)
```

## Troubleshooting

**The port is already in use.** Start with another port, for example
`LIBRARY_PORT=8081 ./run.sh` on Linux, or `set LIBRARY_PORT=8081 && run.cmd` on Windows. Then
open the matching address.

**"Java 17 or newer is required and none was found."** The launcher looked in `./jre`,
`JAVA_HOME` and `PATH` and found nothing. Install a JDK 17 or newer, or use a package download,
which carries its own runtime.

**The browser did not open by itself.** That is not fatal. Open `http://localhost:8080` by hand;
the server is already running if the console shows the startup log. On Linux the launcher needs
`xdg-open` (or `open`).

**The console closes at once on Windows.** Something failed before the server started; the
window stays open on an error so you can read it. If it still closes, run `run.cmd` from a
Command Prompt to see the text.

**The data looks empty after moving the folder.** Check that the `data` folder came along. The
app always looks in `./data` relative to the launcher unless `LIBRARY_DATA_DIR` says otherwise.

**A book or member will not delete.** Open loans block deletion. Return the books first. A book
with copies on loan shows the same message with the number of copies.

**The screen shows "Could not load this page".** The server is not answering. Check the console
window and press Refresh once the server is back.

## Known limits

- One desk, no accounts. Anyone who can reach the port can edit the catalogue. There is no login
  and no permission check; the Librarian role is just a label for now.
- Search is a `like` query. That is plenty for a few thousand titles and would need an index or a
  search engine beyond that.
- Loans are counted per copy, not per copy number: the catalogue keeps a count, not a shelf of
  individual copy IDs.
- There is no renewal yet. A loan either runs its course or comes back.
- Deleting a book or member also deletes its closed loan history. Nothing is kept as an archive.
- The API has no pagination. The screens load the whole list, which is fine at desk scale.
- There are no automated tests yet. The `spring-boot-starter-test` dependency is already in
  `pom.xml`, so adding the first test is a small step.

`PROJECT_REPORT.md` has the full list of possible next steps, ranked by value.
