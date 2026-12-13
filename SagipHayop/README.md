# SagipHayop: Stray Animal Rescue and Rabies Vaccination System

Maven project, Java 17+, SQLite.

## Run in IntelliJ IDEA
1. File > Open > select this folder (the one containing pom.xml) > Open as Project.
2. Wait for Maven to finish importing, then set File > Project Structure > Project SDK to JDK 17 or newer.
3. Run `src/main/java/com/sagiphayop/Main.java`. `students.db` is created in the project root.
   (Terminal alternative: `mvn compile exec:java`)

## Default Admin
username `admin` / password `admin123`

## Roles / statuses
Roles: ADMIN, VET_TECHNICIAN, PET_OWNER. Account statuses: PENDING, APPROVED.
New registrations stay PENDING until an admin approves them.
