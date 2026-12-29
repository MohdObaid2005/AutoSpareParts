# Auto Spare Parts Management System

A desktop application for an auto spare parts company with two branches.
University database course project by a team of two, built with AI assistance.

## Technologies
Java 17, JavaFX, JDBC, MySQL 8, Maven

## Features
- Spare parts, inventory, purchases and sales
- Returns, customer payments and debts
- Different permissions for the owner, managers and employees
- 28 reports and 3 charts

## Database
- 17 tables in 3NF
- `sql/full_database.sql` creates the database and the sample data
- `sql/queries.sql` has the 28 queries

## How to run
1. Run `sql/full_database.sql` in MySQL Workbench.
2. Create a database user:

```sql
CREATE USER 'spare_user'@'localhost' IDENTIFIED BY 'your_password';
GRANT ALL PRIVILEGES ON auto_spare_parts.* TO 'spare_user'@'localhost';
```

3. Create a file named `config.properties` in the project folder:

```properties
db.url=jdbc:mysql://localhost:3306/auto_spare_parts
db.user=spare_user
db.password=your_password
```

4. Open the project in Eclipse as a Maven project and run `Main.java`.
5. Log in with `issa` / `issa123` (manager) or `owner` / `owner123` (owner).
