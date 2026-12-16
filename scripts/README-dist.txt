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

SIGN IN
-------
The app asks for a username and password. The username is librarian. Set the
password before you start:
  Windows:  set LIBRARY_PASSWORD=my-desk-pass && run.cmd
  Linux:    LIBRARY_PASSWORD=my-desk-pass ./run.sh
If LIBRARY_PASSWORD is not set, the app makes a random password on each
start and prints it in the console. Set LIBRARY_VIEW_PASSWORD to add a
read-only account called viewer that can look but not change anything.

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

NETWORK ACCESS AND HTTPS
------------------------
The server listens on localhost only. To reach it from another machine on
your network, start it with LIBRARY_ADDRESS=0.0.0.0 and open the port in the
firewall. Traffic is plain HTTP. To turn on HTTPS, make a keystore once and
point the app at it:

  keytool -genkeypair -alias desk -keyalg RSA -storetype PKCS12 \
    -keystore desk.p12 -storepass changeit -dname "CN=localhost" -validity 365
  Windows: set LIBRARY_SSL_KEYSTORE=desk.p12 && set LIBRARY_SSL_PASSWORD=changeit && run.cmd
  Linux:   LIBRARY_SSL_KEYSTORE=./desk.p12 LIBRARY_SSL_PASSWORD=changeit ./run.sh

The app then opens at https://localhost:8080. A self-signed certificate makes
the browser show a warning until you accept it.

RETIRE, NOT DELETE
------------------
Retire on a book or a member takes the record out of the lists and keeps its
loan history. You cannot retire a book or member that still has a book on
loan.
