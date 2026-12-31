# LeViTiM Hotel Management

[![Tests](https://github.com/Hqminh2k4/levitim-hotel-management/actions/workflows/test.yml/badge.svg)](https://github.com/Hqminh2k4/levitim-hotel-management/actions/workflows/test.yml)

A desktop app for hotel receptionists and managers, covering a guest's stay from booking to invoice.

Built by a team of four for the Application Development course at Industrial University of Ho Chi Minh City (IUH), 2026.

## Features

- **Stays:** booking, check-in, room change, stay extension and checkout
- **Rooms:** live room status, from vacant to occupied, dirty and cleaning
- **Billing:** invoices, PDF export and payOS payment
- **Staff:** accounts, roles, shifts and shift handover
- **Extras:** reports, service association analysis and a Gemini chatbot

## Tech stack

| Area | Tools |
| --- | --- |
| App | Java 17, JavaFX, Maven |
| Database | SQL Server, JDBC, HikariCP |
| Documents | iText (PDF), Apache POI (Office files), ZXing (QR codes) |
| Services | payOS, Gemini API, email over SMTP |
| Other | BCrypt, Weka, JUnit 5 |

## Run it locally

You need JDK 17 and SQL Server. You don't need to install Maven: the Maven Wrapper (`mvnw`) downloads it on first run.

1. Create the database by running `docs/final.sql` in SQL Server Management Studio. It creates a database named `HotelManagementSystem`.

   > [!WARNING]
   > `docs/final.sql` **drops the existing `HotelManagementSystem` database** before creating it again. All data in that database is lost. Back it up first if you need it.

2. Copy `.env.example` to `.env`, then fill in your database settings.
3. Start the app:

   ```bash
   ./mvnw clean javafx:run      # macOS / Linux
   .\mvnw.cmd clean javafx:run   # Windows
   ```

To run the tests, use `./mvnw test` (or `.\mvnw.cmd test` on Windows). They don't need a database.

Email, payOS and Gemini are optional. Each one needs its own keys in `.env`.

## Project structure

```text
src/main/java/com/levitim/
  app/          start-up classes
  config/       settings and database connection
  controller/   JavaFX screens
  services/     business rules
  dao/          database access
  entities/     data model
docs/           database script and business rules
```

The full business rules are in [`docs/bussinessRule.md`](docs/bussinessRule.md) (Vietnamese).

## My contribution

I'm Ho Quang Minh. I worked with my teammates on booking, check-in, room change and stay extension.

We shared the work as a team, and the code was committed from teammates' accounts, so the early commit history does not show each person's part. Changes I make after the course project are committed under my own name.

## About this copy

This is my copy of our team project, published with the team's agreement. Private settings and course reports were removed from its history.
