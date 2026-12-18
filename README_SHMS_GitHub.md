# Smart Hospitality Management System (SHMS)

**A web-based hotel management application built with Java and Spring Boot, combining practical hospitality workflows with seven software design patterns.**

The Smart Hospitality Management System (SHMS) is a hotel-management web application developed as a Software Design and Architecture project. It brings guest-facing booking features and hotel staff operations into one application, while demonstrating how established design patterns can support a modular, maintainable system.

## Overview

SHMS provides a digital workflow for browsing hotel rooms, checking availability, creating and managing reservations, handling payments, and coordinating hotel services. It also includes operational views for staff, such as booking management, housekeeping, and an administrative dashboard.

Alongside its web functionality, the project demonstrates how design patterns can be applied to real application responsibilities rather than implemented as isolated examples.

## Key Features

### Guest experience
- Browse room categories and view room details.
- Search for room availability using check-in and check-out dates.
- Create room reservations.
- Register and sign in to a guest account.
- View and manage account and booking information.
- Access payment confirmation and payment history pages.
- Use hotel room-service features and review service orders.
- Access loyalty-related functionality.
- Submit inquiries through the contact page.

### Hotel operations
- Staff sign-in and protected staff functionality.
- Booking management.
- Housekeeping and room-status management.
- Administrative dashboard with booking, room-status, payment, and financial information.
- Email-related functionality, including booking cancellation and verification workflows.

> Availability of database-backed and email features depends on the required PostgreSQL and SMTP configuration.

## Technology Stack

| Area | Technology |
|---|---|
| Language | Java 17 |
| Application framework | Spring Boot 3.5.7 |
| Web layer | Spring Web / Spring MVC |
| View rendering | Thymeleaf |
| Security | Spring Security |
| Database access | Spring JDBC |
| Database | PostgreSQL |
| Email | Spring Boot Mail with Gmail SMTP configuration |
| Build tool | Apache Maven |
| Static analysis | SpotBugs with Find Security Bugs plugin |

## Design Patterns

Seven design patterns form the architectural foundation of SHMS:

| Pattern | Where it is applied | Purpose |
|---|---|---|
| **Factory Method** | `factory` | Creates the supported room types through dedicated factories, reducing direct dependencies on concrete room classes. |
| **Builder** | `builder` | Builds booking objects step by step, including optional services and booking details. |
| **Observer** | `observer` | Notifies guests, staff, and managers about relevant system events without tightly coupling the event source to recipients. |
| **Strategy** | `strategy` | Makes billing rules interchangeable, including regular pricing, member discounts, and seasonal pricing. |
| **Template Method** | `template` | Defines consistent check-in and check-out workflows while allowing individual steps to vary. |
| **Singleton** | `singleton` | Provides a shared system configuration instance. |
| **Adapter** | `adapter` | Connects the application's payment interface to a legacy payment service through an adapter. |

### How the patterns work together

A typical hotel workflow demonstrates the collaboration between the patterns:

1. **Singleton** provides shared hotel configuration.
2. **Factory Method** creates the requested room type.
3. **Builder** assembles the guest's booking and optional services.
4. **Observer** publishes booking-related events to subscribed recipients.
5. **Template Method** controls the check-in workflow.
6. **Strategy** calculates the bill using the selected pricing policy.
7. **Adapter** translates the payment request for the legacy payment component.
8. **Template Method** controls the check-out workflow, and **Observer** can publish completion events.

## Project Structure

The main application source code is organized by responsibility:

```text
src/
└── main/
    ├── java/
    │   ├── adapter/       # Payment integration adapter
    │   ├── builder/       # Booking construction
    │   ├── controller/    # Web controllers and request handling
    │   ├── database/      # Database connection utilities
    │   ├── factory/       # Room factories
    │   ├── main/          # Application entry points
    │   ├── model/         # Domain and view models
    │   ├── observer/      # Event and notification components
    │   ├── service/       # Application and business services
    │   ├── singleton/     # Shared system configuration
    │   ├── strategy/      # Billing strategies
    │   └── template/      # Check-in and check-out workflows
    └── resources/
        ├── static/        # CSS, images, and static assets
        ├── templates/     # Thymeleaf HTML pages
        └── application.properties
```

## Getting Started

### Prerequisites

Make sure the following tools are installed:

- Java Development Kit (JDK) 17
- Apache Maven (or use the Maven wrapper if one is added to the project)
- PostgreSQL
- An IDE such as IntelliJ IDEA (optional)

### 1. Clone the repository

```bash
git clone <YOUR_REPOSITORY_URL>
cd <YOUR_PROJECT_DIRECTORY>
```

Open the directory containing the `pom.xml` file as the Maven project.

### 2. Create and configure the database

Create a PostgreSQL database named `shms_database`, or change the JDBC URL in `src/main/resources/application.properties` to match your database.

The application expects the database tables required by its services to be available. Configure the database schema before using database-backed features. A database schema or migration script is not included in this README, so use the SQL scripts supplied with your project if available.

### 3. Configure environment variables

The application reads credentials from environment variables rather than storing them directly in the properties file.

Configure the following variables in your run configuration or operating-system environment:

| Variable | Purpose |
|---|---|
| `DB_PASSWORD` | Password for the PostgreSQL user configured in the JDBC settings. |
| `SHMS_STAFF_PASSWORD` | Password for the configured staff account. |
| `SHMS_STAFF_USERNAME` | Staff username; defaults to `staff` if not set. |
| `SHMS_MAIL_USERNAME` | Gmail address used for SMTP. |
| `SHMS_MAIL_APP_PASSWORD` | Gmail App Password used for SMTP authentication. |
| `SHMS_TEST_EMAIL` | Test recipient used by the email verification configuration. |

Keep real credentials private. Do not commit passwords, app passwords, or other secrets to GitHub.

### 4. Build the application

From the directory containing `pom.xml`, run:

```bash
mvn clean package
```

### 5. Run the application

```bash
mvn spring-boot:run
```

By default, the application is configured to use port `8080`. Once it has started, open:

```text
http://localhost:8080
```

Database-dependent functionality requires PostgreSQL and a correctly configured schema. Email functionality additionally requires valid SMTP settings.

## Main Application Pages

The Thymeleaf templates include pages for:

- Home page and room browsing
- Room categories and room details
- Room availability search and booking
- Booking confirmation, management, and cancellation
- Guest account and loyalty features
- Payments, payment confirmation, and payment history
- Room services and room-service orders
- Staff login, housekeeping, and administration
- Contact page

## Software Design Principles

The architecture aims to support the following principles:

- **Single Responsibility Principle (SRP):** classes and packages are separated by their primary responsibilities.
- **Open/Closed Principle (OCP):** extension points such as room factories and billing strategies help introduce new behavior with limited changes to existing code.
- **Separation of Concerns:** controllers, services, models, and pattern-specific components have distinct roles.
- **Loose Coupling:** event subscribers and payment integration are separated from the components that initiate those operations.
- **High Cohesion:** related functionality is grouped into focused packages.

## Security and Configuration Notes

- Configure credentials through environment variables.
- Do not publish database passwords or Gmail App Passwords.
- Use a dedicated test database when developing or demonstrating the application.
- Review and configure Spring Security settings before deploying the application to a public environment.
- The included SpotBugs Maven plugin is configured with Find Security Bugs for static analysis.

## Project Purpose

SHMS was developed to demonstrate the practical integration of software design patterns in a realistic hotel-management scenario. It combines a web application structure with domain workflows such as room creation, booking, notifications, billing, payment integration, and hotel operations.

The project highlights how design patterns can improve modularity, extensibility, maintainability, and separation of responsibilities in a Java application.

## Future Improvements

Possible next steps include:

- Add automated unit and integration tests for core workflows.
- Introduce database migration scripts for repeatable setup.
- Add API documentation and deployment instructions.
- Expand payment integration and notification providers.
- Add deployment configuration for a production environment.

## License

No license is specified in the provided project files. Add a `LICENSE` file if you intend to distribute or reuse this project publicly.
