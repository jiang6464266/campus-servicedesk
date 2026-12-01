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
schema and seeds three accounts, four categories and a five-ticket backlog that
covers the whole lifecycle (NEW, IN_PROGRESS, RESOLVED, REOPENED, CLOSED) so the
state-driven buttons and the Flags column are visible straight away.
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
              filter own tickets by status, search them by keyword, add extra
              info, reopen, view work log.
Staff:        see the open queue, claim, start work, add a repair note (only the
              assigned technician, only while the job is open), resolve, view work log.
Administrator:assign/reassign tickets, close, reopen any, manage categories
              (with SLA hours) and delete users.

The ticket table has a Flags column that shows "duplicate" (BR-7) and
"SLA breach" (FR-12) next to an open ticket, and "closed" once it is CLOSED.
Action buttons follow the selected ticket's state (Claim only for NEW/REOPENED,
Start work only for ASSIGNED, Resolve only for IN_PROGRESS, Close only for
RESOLVED, and so on), so the GUI never offers a step the state machine would
reject. Closing a ticket and deleting a category or a user ask for confirmation
first; any remaining invalid input is reported in a dialog rather than crashing
the program. Double-clicking a row opens its work log.


TESTS
-----
    mvn test
Runs 47 JUnit 4 tests against a fresh in-memory Derby database:
  - TicketServiceTest (12): state machine, SLA, duplicate warning, audit log, queries, repair note
  - DaoTest (6): user/category/ticket DAO reads and writes, delete round-trips
  - UserFactoryTest (3): Factory creates all roles and is really used by the DAO
  - ObserverTest (2): listeners fire, detach cleanly and never register twice
  - EdgeCaseTest (20): boundaries, illegal transitions, blank input, persistence
  - PanelConstructionTest (3): panels build, and buttons follow the ticket state
  - SubmissionValidationTest (1): the new-ticket form guard rejects blank fields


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
