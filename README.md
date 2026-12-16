# Wyntrix Library

Wyntrix Library is a small lending-desk app for one library counter. It keeps the catalogue, the
members and the loan records in one place, and you use it in a browser.

Start it and open `http://localhost:8080`. That is the whole setup.

The ready-made packages for Windows and Linux carry their own Java runtime, so you can start the
app on a normal computer with nothing to install. All records live in one database file next to
the launcher, so a backup is a single file copy.

## Features

- **Catalogue:** add, edit and retire books with title, author, ISBN, category, publisher, year,
  copy count and description.
- **Members:** keep a list of borrowers with name, email, phone, role and join date.
- **Borrowing:** lend a copy, set the loan period, mark a loan returned, and see open, overdue
  and returned loans at a glance.
- **Overdue tracking:** loans past their due date show as overdue with the number of days late.
- **Dashboard:** counters for titles, copies on the shelf, books on loan, overdue loans, members
  and completed loans, plus the latest borrowing and the overdue list.
- **Search and filters:** search books by title, author, ISBN or category; filter by category and
  availability; search members by name, email or phone.
- **Paged lists:** the catalogue, members and loan ledger show 25 rows per page with Previous and
  Next buttons.
- **Sign-in and roles:** a sign-in page protects the desk. A librarian account can view and edit;
  an optional viewer account can look but not change anything.
- **Dark mode:** a switch in the header flips the whole page, and the app remembers your choice.
- **History kept on retire:** retiring a book or member takes it off the active lists and keeps
  its past loans in the ledger.
- **Portable data:** everything is stored in one file, easy to back up, move or copy.
- **HTTPS option:** turn on secure connections with a keystore file.

## Quick start

### Windows package

1. Unpack `wyntrix-library-1.0.0-windows-x64.zip` anywhere you like.
2. Double-click `run.cmd`.

A console window opens with the server log. The browser opens a few seconds later, once the
server has started. Keep the console open while you use the app. Press Ctrl+C or close the window
to stop the server.

Windows SmartScreen may warn the first time because `run.cmd` is an unsigned file from the
internet. Choose "More info" and then "Run anyway" if you trust where the folder came from.

### Linux package

```sh
tar -xzf wyntrix-library-1.0.0-linux-x64.tar.gz
cd wyntrix-library-1.0.0-linux-x64
chmod +x run.sh
./run.sh
```

The launcher opens the browser after five seconds with `xdg-open` (or `open` on a Mac). You can
also open `http://localhost:8080` yourself. The server is already running.

### From source

You need a JDK 17 or newer and an internet connection for the first build. The project carries a
Maven wrapper, so Maven itself does not need to be installed.

```sh
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Then open `http://localhost:8080`. For a jar you can move around:

```sh
./mvnw -DskipTests package
java -jar target/library-management-1.0.0.jar
```

## Signing in

The app asks for a username and a password before it shows any data. Set the password before you
start it:

```sh
LIBRARY_PASSWORD=my-desk-pass ./run.sh          # Linux
set LIBRARY_PASSWORD=my-desk-pass && run.cmd    # Windows
```

Sign in with the username `librarian` and that password. If `LIBRARY_PASSWORD` is not set, the
app makes a random password on each start and prints it in the console:

```
LIBRARY_PASSWORD is not set. Sign in as librarian with this password: Xh3k...
```

The Sign out button sits in the header. After a restart, sign in again.

For a read-only account, set `LIBRARY_VIEW_PASSWORD`. The username is `viewer`. That account sees
the pages without the add, borrow, edit, retire and return buttons.

## Using the app

There are four screens in one page. The sidebar on the left switches between them. The header on
the right holds the signed-in account, Sign out, Refresh and the Dark mode switch.

### Dashboard

The landing screen shows six counters: titles, copies on the shelf, books on loan, overdue loans,
members and completed loans. Under them are two panels. "Latest borrowing" lists the six most
recent loan records, newest first. "Needs attention" lists the overdue loans, each with a Return
button.

### Books

The catalogue. The search box filters on title, author, ISBN and category as you type. The
category and availability dropdowns narrow the list further.

Each row has Borrow, Edit and Retire. Borrow is greyed out when every copy of that title is out.
Retire takes the book out of the catalogue and keeps its loan history.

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

The list shows 25 titles per page, with Previous and Next under the table. The count line shows
the total that matches the current filters.

### Members

Everyone who can borrow, with email, phone, role, the date they joined and how many books they
hold right now. The search box looks at name, email and phone. Borrow on a member row opens the
loan dialog with that person already selected.

A member has a name (up to 120 characters), an email (valid format, unique, up to 160 characters),
an optional phone number (up to 30 characters) and a role: Member or Librarian. Retire takes a
member off the borrowers list and keeps their loan history. The list is paged 25 rows at a time,
like the catalogue.

### Borrowing

The loan ledger. Tabs filter it to All, Active, Overdue or Returned. Open loans have a Return
button; returned loans stay in the list with their return date. "Borrow a book" opens the loan
dialog with a book, a member and a loan period (1 to 365 days, default 14). The ledger is paged
25 loans at a time.

### Dialogs and messages

Add, edit, borrow and confirm dialogs open in place over the page. When a rule blocks an action
(for example a duplicate ISBN, or a book that still has copies on loan), the dialog stays open,
shows the reason, and you keep everything you typed. Field errors mark the input to fix.

## Light and dark themes

The header carries a Dark mode switch on the right, next to Refresh. It flips the whole page at
once: cards, tables, dialogs, form fields, dropdowns and the toast. The choice is kept in the
browser, so your next visit opens the way you left it. If you have never chosen, the page follows
your operating system setting on the first visit.

## Where the data lives

Everything is stored in one file: `data/librarydb.mv.db` next to the launcher. Back up that one
file, or copy the whole folder, and the library moves to another machine with its records intact.
Set `LIBRARY_DATA_DIR` to keep the database somewhere else.

On a fresh start, the database is filled with sample data: eight books, four members (three
members and one librarian) and four loans, two of them overdue. To start again from scratch, stop
the app and delete the `data` folder.

### Backing up and moving

1. Stop the app so the database is closed cleanly.
2. Copy the `data` folder (or just `librarydb.mv.db`).
3. To restore, put the file back in the `data` folder and start the app.

## Settings

| Variable | Default | What it does |
| --- | --- | --- |
| `LIBRARY_PORT` | `8080` | Port the server listens on |
| `LIBRARY_ADDRESS` | `127.0.0.1` | Network interface to listen on. `0.0.0.0` lets other machines reach the app |
| `LIBRARY_DATA_DIR` | `./data` | Folder that holds `librarydb.mv.db` |
| `LIBRARY_PASSWORD` | unset | Password for the `librarian` account. When unset, a random one is printed at start |
| `LIBRARY_VIEW_PASSWORD` | unset | Adds a read-only `viewer` account with this password |
| `LIBRARY_SSL_KEYSTORE` | unset | Path to a PKCS12 keystore. When set, the server speaks HTTPS |
| `LIBRARY_SSL_PASSWORD` | unset | Password of that keystore |
| `LIBRARY_SSL_KEY_ALIAS` | unset | Key alias inside the keystore, if it is not the only key |
| `JAVA_OPTS` | unset | Extra Java flags for the launchers, for example `-Xmx256m` |

Examples:

```sh
LIBRARY_PORT=8081 ./run.sh
LIBRARY_ADDRESS=0.0.0.0 LIBRARY_PORT=8080 ./run.sh
```

### Using HTTPS

Make a keystore once, then start the app with it:

```sh
keytool -genkeypair -alias desk -keyalg RSA -storetype PKCS12 \
  -keystore desk.p12 -storepass changeit -dname "CN=localhost" -validity 365
LIBRARY_SSL_KEYSTORE=./desk.p12 LIBRARY_SSL_PASSWORD=changeit ./run.sh
```

The app then opens at `https://localhost:8080`, and the launchers open the `https` address. A
self-signed certificate makes the browser show a warning until you accept it. On a shared network,
use a certificate that the client machines trust.

## Building a package

```sh
sh scripts/build-dist.sh
```

The script builds the jar, downloads a Temurin 21 runtime once, and writes:

- `dist/wyntrix-library-1.0.0-windows-x64.zip`
- `dist/wyntrix-library-1.0.0-linux-x64.tar.gz`

Each package holds the jar under `app/`, both launchers, a short `README.txt`, an empty `data/`
folder and a private `jre/` runtime, so the target machine needs nothing installed.

What the build machine needs: a JDK (the script picks `JAVA_HOME` or a JDK under `.tools/jdk-*`),
`curl`, `tar`, `unzip` and — on a machine where `zip` exists — `zip`. A package build takes two to
three minutes.
