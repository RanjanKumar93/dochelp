# DocHelp: Comprehensive Telemedicine & Consultation API

## Project Overview

**DocHelp** is a robust, feature-rich telemedicine backend application built with Spring Boot and Java 21. It serves as a complete digital healthcare platform, facilitating seamless virtual consultations between doctors and patients, managing medical records, and automating scheduling and notifications.

## Problem Statement

Coordinating virtual healthcare securely and efficiently can be a logistical nightmare. **DocHelp** solves the complexities of scheduling overlaps, secure access to medical history, and communication gaps. By automating appointment conflict resolutions, dynamically generating virtual meeting rooms, and handling real-time email notifications, the platform allows doctors to focus strictly on patient care rather than administrative overhead.

## Key Features

* **Secure Authentication:** Multi-layered security featuring JWT (JSON Web Tokens) for traditional logins and Google OAuth2 integration for seamless social sign-on.


* **Role-Based Access Control (RBAC):** Strict separation of concerns between `PATIENT` and `DOCTOR` authorities, ensuring users only access permitted endpoints.


* **Smart Appointment Scheduling:** Prevents double-booking through advanced conflict detection and enforces a strict 1-hour advance booking rule.


* **Automated Telehealth Rooms:** Dynamically generates unique Jitsi meeting links (e.g., `[https://meet.jit.si/dochelp-](https://meet.jit.si/dochelp-){uuid}`) for every scheduled appointment.


* **Medical Consultation Notes:** Empowers doctors to record structured SOAP notes (Subjective, Objective, Assessment, Plan) directly linked to completed appointments.


* **Asynchronous Email Notifications:** Leverages Thymeleaf HTML templates and Spring's `@Async` to dispatch booking confirmations and cancellation emails in the background without blocking API responses.



---

## Tech Stack

* **Core Language:** Java 21


* **Framework:** Spring Boot (Web, Data JPA, Security, Mail, Validation)


* **Database:** PostgreSQL (with Hikari Connection Pooling)


* **Security:** Spring Security, OAuth2 Client, JJWT (0.13.0)


* **Templating:** Thymeleaf (for dynamic email layouts)


* **Mapping:** ModelMapper 3.2.6 (Entity to DTO conversion)


* **Containerization:** Docker & Docker Compose (postgres:17-alpine)



---

## Architecture & Complete Project Structure

The application follows a modular, package-by-feature architecture, promoting high cohesion and easy maintainability:

* **`com.ranjan.dochelp.appointment`**: Core scheduling logic. The `AppointmentServiceImpl` handles booking, conflict detection via `Instant` timestamps, and triggers notifications.


* **`com.ranjan.dochelp.consultation`**: Post-appointment workflow. Allows doctors to save clinical notes (`subjectiveNotes`, `objectiveFindings`) securely.


* **`com.ranjan.dochelp.doctor` & `patient**`: Domain logic for managing user profiles, specializations, blood groups, and genotypes.


* **`com.ranjan.dochelp.notification`**: Background service executing SMTP email dispatches using `JavaMailSender` and `TemplateEngine`.


* **`com.ranjan.dochelp.security`**: Security configuration including `AuthFilter` (JWT validation), `CustomOAuth2SuccessHandler` (Google login redirects), and CORS settings.


* **`com.ranjan.dochelp.users` & `role**`: Foundational entity management for system access and role assignment.


* **`com.ranjan.dochelp.exceptions`**: Global `@RestControllerAdvice` (`GlobalExceptionHandler`) that intercepts `NotFoundException` and `BadRequestException`, converting them into standardized JSON `ErrorResponse` payloads.



---

## Database Design & Relationships

The schema operates on a strictly normalized relational model via JPA/Hibernate:

* **User -> Patient/Doctor:** A `User` entity has a `@OneToOne` relationship with either a `Patient` or a `Doctor` profile.


* **Appointment:** Acts as a junction table, mapping a `Patient` to a `Doctor`. It contains temporal data (`startTime`, `endTime`) and the `meetingLink`.


* **Consultation:** Has a `@OneToOne` relationship with a completed `Appointment`.
* **Notification:** Bound by a `@ManyToOne` relationship to the `User`, keeping an audit trail of all emails sent out.



---

## Angular Frontend Integration

DocHelp is purpose-built to serve a modern Single Page Application (SPA), heavily customized for Angular running on `http://localhost:4200`.

### Architectural Fit & Data Flow

1. **OAuth2 Login Flow:** When a user logs in via Google, the Spring Backend's `CustomOAuth2SuccessHandler` intercepts the successful auth, generates a JWT, and issues a `302 Redirect` to `http://localhost:4200/home?token=...&roles=...`. The Angular app's `ActivatedRoute` captures these query parameters and saves the token to `localStorage`.


2. **HTTP Interceptors:** Angular uses an `HttpInterceptor` to attach the JWT token as a `Bearer` token to the `Authorization` header for all outgoing API calls, passing the backend's `AuthFilter`.


3. **Component Responsibilities:**
* **Booking Component:** Uses Angular Reactive Forms to select a `startTime` and `doctorId`. The backend throws a 400 Bad Request if the doctor is booked; Angular catches this via an `HttpErrorResponse` and displays the error message.


* **Dashboard Component:** Dynamically renders UI based on the user's role (e.g., Doctors see a "Complete Appointment" button, Patients see their Medical Profile).





---

## API Design & Core Endpoints

### Authentication & Profiles

* **OAuth2 Login:** `GET /oauth2/authorization/google` (Handled by Spring Security)


* **Patient Profile:** `GET /api/patients/me` (Requires `PATIENT` authority)


* **Doctor Search:** `GET /api/doctors/filter?specialization={spec}`


### Scheduling & Consultation

* **Book Appointment:** `POST /api/appointments`
* *Payload:* `doctorId`, `startTime`, `initialSymptoms`, `purposeOfConsultation`.




* **Complete Appointment:** `PUT /api/appointments/complete/{id}` (Requires `DOCTOR` authority)


* **Save SOAP Notes:** `POST /api/consultations`


---

## Engineering Decisions & Patterns

* **Conflict Prevention Engine:** Instead of trusting client-side validation, the backend queries the database for overlapping `startTime` and `endTime` blocks specific to the requested `doctorId` before saving the record.


* **Zero-Dependency Virtual Meetings:** By utilizing Jitsi Meet's open architecture, the system generates secure, unique URLs instantly without requiring heavy SDK integrations or expensive third-party API keys.


* **Decoupled Notification System:** The `@Async` email service prevents the API from hanging while SMTP servers connect. If the email takes 3 seconds to send, the user still gets an instant API response.



---

## Configuration & Deployment

### Environment Variables (`.env`)

The application relies heavily on dynamic configuration:

* `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`: PostgreSQL credentials.
* `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`: OAuth2 credentials.
* `JWT_SECRET`, `JWT_EXPIRATION_MS`: Security tokens.
* `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`: SMTP Server.

### Running via Docker

The project includes a `docker-compose.yml` to instantly spin up the required database environment:

```bash
docker-compose up -d

```

This mounts `postgres:17-alpine` on port 5432 and utilizes a persistent volume (`postgres_data`).

### Local Build & Execution

```bash
./mvnw clean install
./mvnw spring-boot:run

```