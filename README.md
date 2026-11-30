# AgriMatch

Farm Surplus and Buyer Matching System with Shelf-Life Prioritization and Distance Calculation.

A JavaFX desktop app backed by MariaDB. Farmers list harvested batches, buyers post requests, and the
system ranks which batch should fill which request, favouring produce that is close to expiry, close to
the buyer and within the buyer's price limit.

## Requirements

- JDK 26 (the project is compiled with `maven.compiler.release` 26)
- Maven (bundled with NetBeans, or install your own)
- MariaDB or MySQL, for example XAMPP
- JavaFX 25.0.1 and the MariaDB JDBC driver (downloaded automatically by Maven)

## Setup

1. Start MariaDB (in XAMPP, start the MySQL module).
2. Open phpMyAdmin and create a database named `agrimatch_db`
   (collation `utf8mb4_general_ci`).
3. Import the database export (`db/agrimatch_db.sql`, or your latest `agrimatch_db.sql` dump) into it.
   It contains the tables, the `v_available_batches` view, sample data and the demo accounts.
4. If your database was created before the roles and `source` columns existed, run `db/01_patch.sql` once.
5. The app connects to `localhost:3306` as `root` with an empty password (XAMPP defaults).
   If yours differ, edit `src/main/java/com/mycompany/agrimatch/db/DBConnection.java`.

## Run

From a terminal in the project folder:

```
mvn clean javafx:run
```

In NetBeans: Clean and Build, then Run the project.

## Demo accounts

| Username | Password    | Role        | Sees                                                        |
|----------|-------------|-------------|-------------------------------------------------------------|
| admin    | admin123    | Coordinator | Everything                                                  |
| farmer1  | farmer123   | Farmer #1   | Own batches, reservations on them, own sales and losses     |
| buyer1   | buyer123    | Buyer #1    | Own requests, matches, reservations on them, own purchases  |

## Screens

- **Dashboard** (staff): farmer, buyer, batch and request counts, and the batches closest to expiry.
- **Farmers / Buyers** (staff): register and search records.
- **Batches**: list a harvested batch. A farmer can only list for themselves.
- **Requests**: record what a buyer wants. A buyer can only request for themselves.
- **Matches**: ranked batches for one request. Staff can also use **Plan all requests** to see a proposed
  allocation for every open request, then **Apply plan** to create the reservations.
- **Reservations**: staff confirm, complete (records the sale) or cancel a reservation, and can mark
  expired batches as spoiled.
- **Reports**: sales, revenue, spoilage losses, request fulfilment rate and average delivery distance.
  Each role sees only its own figures.

## How matching works

A batch can fill a request only if it is the same crop, has kilograms left, is not expired and is within
the buyer's maximum price. Each candidate gets a score from 0 to 1:

| Factor   | Weight | Meaning                                                      |
|----------|--------|--------------------------------------------------------------|
| Urgency  | 0.5    | The less shelf life is left, the higher the score            |
| Distance | 0.3    | Straight-line (haversine) distance; 0 at 50 km or more      |
| Price    | 0.2    | The cheaper compared with the buyer's limit, the higher      |

Ties go to the batch closer to expiry.

## Sale lifecycle

Reservation: `PENDING` then `CONFIRMED` then `COMPLETED`, or `CANCELLED` at any point before completion.
Reserving, completing and cancelling each run as one database transaction, so a failure leaves nothing
half-saved. Cancelling frees the kilograms again. Expired batches become `SPOILED`.

## Project layout

```
src/main/java/com/mycompany/agrimatch/
  AgriMatch.java     app entry point and screen switching
  controller/        one controller per screen
  db/                database access, services, login and role rules (Access, AuthService)
  matching/          scoring, ranking and the allocation planner
  model/             records for database rows
src/main/resources/.../fxml/   screen layouts
src/main/resources/.../css/    styles
db/                  SQL patches
```

## Notes

- The classes named `*Test` in `db/` and `matching/` are small runnable checks (each has a `main`).
  Several of them write to the database, so run them against test data, not data you want to keep.
- Passwords are stored as SHA-256 hashes in `users.password_hash`.