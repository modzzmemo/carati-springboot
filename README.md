# Carati – Spring Boot edition

A jewellery shop and its staff panel, rebuilt in **Java 17 + Spring Boot 4** from the original
Node.js / Express / TypeScript project (`carati-phase-1`).
Shoppers browse one-of-a-kind gold pieces, put up to 5 in a basket and **reserve** them for 30 minutes.
They can **register** for an account to keep the history of their reservations. Staff confirm the payment,
manage pieces, categories and the daily gold rate, and see everything that happened on the site.

### The course requirements (CCS2304 / CS244 project description)

| Mandatory technology | Where it is in this project |
|---|---|
| **Spring Boot + Spring Web** | `pom.xml` (`spring-boot-starter-webmvc`); controllers in `web/shop`, `web/admin`, and a JSON REST API in `web/api/ApiController.java` |
| **Spring MVC (Model-View-Controller)** | **Model** = `model/` entities + the `Model` object filled by each controller; **View** = Thymeleaf pages in `templates/`; **Controller** = the `@Controller` classes in `web/` |
| **Spring Data JPA** | Entities in `model/`, repositories in `repository/` (Spring writes the SQL) |
| **A relational database** | **H2**, a relational SQL database, stored in the `data/` folder. 9 tables with primary keys, foreign keys and unique constraints: see `docs/schema.sql`. Browse it at http://localhost:8080/h2-console |
| **Thymeleaf** | Every page in `src/main/resources/templates` |
| **Git version control** | This folder is a git repository (`.gitignore` leaves out `target/` and `data/`) |

| Functional requirement | How it is done |
|---|---|
| **1. Registration, login, logout, sessions** | Customers: `/register`, `/login`, `/logout` (`web/shop/AccountController.java`). Staff: `/admin/login`, `/admin/logout`. Who is signed in is kept in the `HttpSession`; a new session id is issued at every sign-in. Passwords are stored only as PBKDF2 hashes; 5 wrong passwords lock an account for 15 minutes |
| **2. Input validation on all fields** | Every form is a class in `web/form/` with Bean Validation rules (`@NotBlank`, `@Size`, `@Email`, `@Pattern`, `@AssertTrue` for "passwords match") and two custom rules in `validation/` (`@ValidPhone`, `@SupportedKarat`). Controllers use `@Valid` + `BindingResult`, and each page shows the message under its field |
| **3. Two user roles** | **CUSTOMER** (`/account/**`, checked by `CustomerAuthInterceptor`) and **STAFF** (`/admin/**`, checked by `AdminAuthInterceptor`). Each role has its own home page (`/account` and `/admin`) and its own profile page (`/account/profile` and `/admin/profile`). Neither can open the other's pages |
| **4. Database integration** | Spring Data JPA + H2, with transactions and row locks (see `ReservationService`) |
| **5. Operations / transactions history** | Every sign-in, sign-out, reservation, payment confirmation, cancellation, price change and profile change writes a row to `activity_log` (`service/ActivityService.java`). Customers see their reservations and activity at `/account/history`; staff see theirs on `/admin/profile`; the owner sees everyone's at `/admin/activity` |

| Bonus task | Done? |
|---|---|
| **The website sends an email** | Yes: reservation, payment confirmed, cancelled and expired emails (`service/EmailNotifier.java`, `MailGateway.java`, SMTP settings in `application.properties`) |
| **Cookie handling** | Yes: `web/shop/ShopCookies.java`, the consent banner and http://localhost:8080/cookies |
| **Multithreading** | Yes, in four places: `@Async` email thread pool, `@Scheduled` expiry job, the dashboard's 7 parallel queries (`CompletableFuture`), and row locks proven by a 10-thread test |
| Spring Security form login | No. Sign-in is written by hand with sessions and interceptors instead |

Also used: **Spring Boot DevTools** (automatic restart) and **Validation** (`spring-boot-starter-validation`).

---

## Deliverables

| | |
|---|---|
| Source code | this folder (ZIP it without `target/` and `data/`), and the GitHub repository |
| Database schema | `docs/schema.sql` |
| Short report (idea, features, UML, roles and permissions) | `docs/Carati-Project-Report.docx` |
| UML diagrams | `docs/uml-class-diagram.png`, `docs/uml-use-case-diagram.png` (and `.svg`) |
| Presentation | `presentation/Carati-Spring-Boot-Presentation.pptx` |

---

## 1. Run it

You need **Java 17** (already installed on this computer: Eclipse Temurin 17). Maven is **not** needed:
the project carries its own copy (`mvnw.cmd`), which downloads itself the first time.

### From a terminal (PowerShell)

```powershell
cd D:\carati-springboot
.\mvnw.cmd spring-boot:run
```

Wait for `Started CaratiApplication`, then open:

| | |
|---|---|
| The shop | http://localhost:8080 |
| Customer sign in / register | http://localhost:8080/login and http://localhost:8080/register |
| The customer's home page | http://localhost:8080/account |
| The staff panel | http://localhost:8080/admin |
| The REST API | http://localhost:8080/api/products |
| The database | http://localhost:8080/h2-console (JDBC URL `jdbc:h2:file:./data/carati;AUTO_SERVER=TRUE`, user `sa`, no password) |

If you see **"Port 8080 was already in use"**, the app is already running in another window: stop that
one with Ctrl + C first.

Stop it with **Ctrl + C**.

**Staff login:** the first account is created from `carati.admin.email` / `carati.admin.password` in
`src/main/resources/application.properties`. Change them there **before** the first run if you want your own.

**Demo customer login:** a customer account is created from `carati.demo-customer.email` /
`carati.demo-customer.password` in the same file, or register a new one at http://localhost:8080/register.

### From IntelliJ IDEA

1. *File > Open* and choose the `D:\carati-springboot` folder (IntelliJ sees `pom.xml` and imports it).
2. If asked for an SDK, choose **17** (Eclipse Temurin).
3. Open `src/main/java/com/carati/CaratiApplication.java` and click the green ▶ next to `main`.

### Run the tests

```powershell
.\mvnw.cmd test
```

19 tests: pricing, phone numbers, the whole confirm / expire flow, the cookie rules, registering and
signing in, each role being kept out of the other's pages, a validation message for every bad Register
field, and **ten threads reserving the same piece at once, of which exactly one wins**.

### Start again with fresh demo data

Stop the app and delete the `data` folder. The next start recreates the 14 demo pieces, the gold rates
and the staff and demo customer accounts.

---

## 2. Try it (a 3-minute demo)

1. Open the **Shop**, open a piece: the price is worked out from today's gold rate.
2. **Add to basket** and press **Reserve** with the form empty: every validation message appears.
   Type `12345` as the phone: the custom `@ValidPhone` rule refuses it. Use `01012345678`.
3. You get a private code and a 30-minute countdown. In the console you see the email,
   written by a thread called `mail-1`: that is `@Async`.
4. Go to **/admin**, sign in. The dashboard says its numbers came from 7 queries run in parallel.
5. Open the order and press **Payment verified – confirm sale**: the piece is sold, the customer's
   total spend goes up, another email goes out.
6. **Gold rates:** try to change 18K from 5000 to 58000. It is refused ("changes the rate by 1060%")
   until you tick *Confirm*, a guard against typos.
7. Reserve another piece, wait 30 minutes (or press **Run expiry check now** on the Orders page after the
   time is up): the background job marks it EXPIRED and the piece is for sale again.
8. **Accounts and history (customer role):** open **Sign in → Create an account** and press the button
   with the form empty: a message under every field. Register with a mobile number you have **not** used
   for a reservation yet (or with the same email you gave that reservation): a number already used by
   someone else is refused, so nobody can read another person's history. Register, put a piece in the basket: the form is
   already filled in. Reserve it, then open **My account → History**: the reservation and every action
   (registered, signed in, reserved) are listed.
9. **Staff role:** at **/admin → My profile** the staff member sees their details, changes their
   password and sees the payments they confirmed. **/admin → Activity** shows the history of everyone,
   with a filter per role. A customer who opens /admin is sent to the staff sign-in page.
10. **Cookies:** on the first visit a banner asks Accept / Decline. Accept, open two pieces, go back
   Home: they appear under **Recently viewed**. Put a piece in the basket, close the browser
   completely and open the shop again: the basket is still there. Press F12 → Application → Cookies
   to show the cookies themselves.

---

## 3. How the code is organised

```
src/main/java/com/carati
├── CaratiApplication.java      starts everything (@EnableAsync, @EnableScheduling)
├── config/
│   ├── AsyncConfig.java        the two thread pools: mail- and stats-
│   ├── DataSeeder.java         demo data on first start
│   └── WebConfig.java          puts the sign-in checks in front of /admin (staff) and /account (customers)
├── model/                      @Entity classes = database tables
│   Piece, Category, GoldRate, ShopOrder, OrderItem, Customer, StaffUser, ContactMessage, ActivityLog
├── repository/                 interfaces; Spring Data JPA implements them
├── service/                    the business rules
│   ├── PricingService          price = (gold rate + making) × weight + stones
│   ├── ReservationService      checkout, with row locks (the "two shoppers, one piece" problem)
│   ├── OrderService            confirm / cancel / expire
│   ├── ReservationExpiryJob    @Scheduled, every minute
│   ├── EmailNotifier           @Async + @TransactionalEventListener: emails after the commit
│   ├── MailGateway             SMTP (or the console when SMTP is off)
│   ├── DashboardService        CompletableFuture, 7 queries in parallel
│   ├── CustomerAccountService  register, sign in, profile, password (CUSTOMER role)
│   ├── ActivityService         the operations history (activity_log table)
│   └── ...                     categories, pieces, gold rates, staff login, contact
├── validation/                 the custom @ValidPhone and @SupportedKarat rules
└── web/
    ├── form/                   what each HTML form sends, with its validation rules
    ├── shop/                   the shop's controllers, and AccountController (customer accounts)
    ├── admin/                  the staff panel's controllers, login check, profile and activity pages
    └── api/                    the REST API (JSON)

src/main/resources
├── application.properties      every setting, commented
├── templates/                  Thymeleaf pages (shop/, account/, admin/, fragments/)
└── static/                     css/carati.css (shared + staff panel), css/shop.css (storefront look,
                              rebuilt from the React shop), assets/ and catalogue/ (photos, film)
```

**How one request travels** (the pattern for every page):
browser → **Controller** (`web/...`) → **Service** (`service/...`, the rules, inside a transaction)
→ **Repository** (`repository/...`) → **H2 database**, then the controller puts data in the `Model`
and returns a **Thymeleaf template** name, which becomes the HTML page.

### Cookies

| Cookie | What it keeps | Kind | Lifetime |
|---|---|---|---|
| `JSESSIONID` | the session (basket, staff login), made by Tomcat | necessary | until the browser closes |
| `carati_consent` | `accepted` or `declined` | necessary | 6 months |
| `carati_basket` | the piece ids in the basket, e.g. `3-7` | necessary | 30 days |
| `carati_recent` | the last 4 pieces opened, newest first | optional: only set after **Accept**, deleted on **Decline** | 30 days |

They never hold personal data, only piece numbers. All are `HttpOnly` (page scripts can't read them)
and `SameSite=Lax`. A cookie can be edited by the shopper, so the app never trusts it: anything that
isn't a number is ignored, and a basket restored from the cookie only gets pieces that still exist
and are still for sale (`web/GlobalModel.java`). Accept / Decline only redirects back to a page of
this site, never to another website.

---

## 4. Sending real emails (SMTP)

By default `carati.mail.enabled=false`: emails are written to the console, so the app runs anywhere.
To send real ones, edit `application.properties`:

```properties
carati.mail.enabled=true
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=your.address@gmail.com
spring.mail.password=your-16-letter-app-password
```

For Gmail, use an **App password** (Google Account > Security > 2-Step Verification > App passwords),
not your normal password, and never commit it to Git. For a safe test inbox use https://mailtrap.io
(free): it gives you a host, port, username and password to paste in the same lines.

---

## 5. What was converted, and what was left out

The original is a large production system (63 database migrations, a payment ledger, analytics and
session recording). This edition keeps the **core shop** and its rules:

| Kept, with the same rules | Left out (too big for this project) |
|---|---|
| Catalogue, categories, karats 9–24, piece limits | Payment receipts ledger, store credit, refunds |
| Price formula and the 14 demo pieces with their photos | Pre-orders and quotes |
| Basket of max 5, 30-minute reservation at a frozen price | Analytics, click maps, session replay |
| Two shoppers / one piece handled with row locks | Several staff roles (one OWNER staff role here) |
| Confirm / cancel / automatic expiry | Redis rate limiting, S3 photo uploads |
| Gold-rate changes over 10% need confirming | Idempotency keys on every command |
| Staff login with lockout after 5 wrong passwords | |
| Contact page, customers with CUS- codes and loyalty tiers | |
| Public REST API (products, categories, gold rates, reservations) | |

| Node.js / Express | Spring Boot |
|---|---|
| Express routes + controllers | `@Controller` / `@RestController` |
| React storefront and admin | Thymeleaf templates |
| Drizzle ORM + PostgreSQL | Spring Data JPA + H2 |
| zod schemas | Bean Validation annotations |
| node-cron worker | `@Scheduled` |
| JWT sessions | `HttpSession` + a `HandlerInterceptor` |
| decimal.js | `BigDecimal` |
| bcrypt | PBKDF2 (built into Java) |
