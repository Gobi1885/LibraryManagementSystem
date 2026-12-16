Wyntrix Library 1.0.0
=====================

A small lending-desk app for one library counter. It keeps the catalogue,
the members and the loans in one place and runs as a local web app in your
browser.

START IT
--------
Windows: double-click run.cmd
Linux:   chmod +x run.sh && ./run.sh

A console window stays open with the server log. The browser opens at
http://localhost:8080 a few seconds later. If it does not open by itself,
type the address into your browser. Press Ctrl+C in the console, or close the
window, to stop the server.

If port 8080 is already in use, pick another one:
  Windows:  set LIBRARY_PORT=8081 && run.cmd
  Linux:    LIBRARY_PORT=8081 ./run.sh

WHERE THE DATA LIVES
--------------------
Everything is stored in one file: data\librarydb.mv.db on Windows,
data/librarydb.mv.db on Linux, next to this README. Back up that file, or
copy the whole folder, to move the library to another machine with its
records intact.

The folder also holds a private Java 21 runtime in jre\, so Java does not
need to be installed. Nothing is written to the Windows registry.

FIRST RUN
---------
The database starts with eight books, four members and four loans so the
screens are not empty. To start again from scratch, close the app and delete
the data folder.

DARK MODE
---------
Use the Dark mode switch in the top right corner. The app remembers your
choice. Until you pick one, it follows your system setting.

NETWORK ACCESS
--------------
The server listens on localhost only. To reach it from another machine on
your network, start it with LIBRARY_ADDRESS=0.0.0.0 and open the port in the
firewall. There is no login, so do that only on a network you trust.
