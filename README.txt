===============================================================
CAMPUS SERVICE DESK  -  Project 2 (COMP603 / ENSE600)
===============================================================

A Swing GUI maintenance ticket system for a university campus.
This is Project 2: a direct extension of Project 1's console system.
It adds a Graphical User Interface, an Apache Derby Embedded database,
a DAO data-access layer, design patterns and JUnit 4 tests.

Ticket lifecycle: NEW -> ASSIGNED -> IN_PROGRESS -> RESOLVED -> CLOSED,
with REOPENED. Each category carries its own SLA response/resolve deadline.


HOW TO BUILD AND RUN  (zero manual configuration)
-------------------------------------------------
Requires JDK 17+ and Maven 3.6+ (both bundled with IntelliJ IDEA).

    cd campus-servicedesk
    mvn clean package
    java -jar target/campus-servicedesk.jar

Or from IntelliJ IDEA: open the folder as a Maven project, run Main.java.
The fat JAR bundles Derby, so no libraries need to be added manually and
NO database service is started - Derby runs in EMBEDDED mode inside the app.

On first launch the app creates ./data/campusdb (Derby embedded), builds the
schema and seeds three accounts, four categories and one sample ticket.
Delete the ./data folder to reset to the seeded state.


LOGIN
-----
Role-based login with no passwords (carried over from Project 1). Select a
seeded account from the drop-down on the login screen:

    Alice Student     (U-STU-1)  - Student
    Bob Technician    (U-STF-1)  - Maintenance Staff
    Carol Admin       (U-ADM-1)  - Administrator

You can close a role window to return to login and switch roles.


WHAT EACH ROLE CAN DO
---------------------
Student:      create a ticket (priority is suggested from the category),
              filter/search own tickets, add extra info, reopen, view work log.
Staff:        see the open queue, claim, start work, resolve, view work log.
Administrator:assign/reassign tickets, close, reopen any, manage categories
              (with SLA hours) and delete users.

The ticket table shows status and an SLA / duplicate indicator. Action buttons
follow the selected ticket's state (Claim only for NEW/REOPENED, Start work only
for ASSIGNED, Resolve only for IN_PROGRESS, Close only for RESOLVED, and so on),
so the GUI never offers a step the state machine would reject. Closing a ticket
and deleting a category or a user ask for confirmation first; any remaining
invalid input is reported in a dialog rather than crashing the program.


TESTS
-----
    mvn test
Runs 44 JUnit 4 tests against a fresh in-memory Derby database:
  - TicketServiceTest (9): state machine, SLA, duplicate warning, audit log, queries
  - DaoTest (6): user/category/ticket DAO reads and writes, delete round-trips
  - UserFactoryTest (3): Factory creates all roles and is really used by the DAO
  - ObserverTest (2): listeners fire, detach cleanly and never register twice


ARCHITECTURE (MVC-style layering)
---------------------------------
    src/main/java/com/cjlu/campusdesk/
        Main.java            entry point, wiring, schema + seed setup
        model/               domain entities and enums
        state/               ticket lifecycle enum (State logic)
        persistence/         DatabaseManager (Singleton) + DAO interfaces/impls
        factory/             UserFactory (Factory pattern)
        service/             TicketService (business logic / Controller)
        observer/            TicketChangeListener (Observer pattern)
        ui/                  Swing views: login, role panels, table model
        util/                SeedData

Design patterns used: Singleton (DatabaseManager), DAO (UserDao, CategoryDao,
TicketDao), Factory (UserFactory), Observer (TicketChangeListener), plus the
State logic in TicketStatus and MVC separation between ui/service/persistence.


PROJECT REPORT AND VIDEO
------------------------
See the report/ and video/ folders next to this source folder.
