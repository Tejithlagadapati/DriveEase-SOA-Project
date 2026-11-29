# DriveEase-SOA Backend → Frontend Handoff

## ⚠️ Agent rule: frontend only

The backend is already built and must be treated as a **fixed API
contract**.

**Do NOT modify backend code.**

Do not change: - Java files - Spring Security - JWT configuration -
Eureka - Gateway routes - Feign clients - database schemas - existing
API paths or request/response contracts

If CORS is required, **tell the developer exactly what backend change is
needed and let the developer add it manually. Do not edit backend code
yourself.**

The task is to build a basic but polished React frontend with good CSS,
reusable components, pages, routing, authentication, and API
integration.

------------------------------------------------------------------------

## 1. Architecture

``` text
React Frontend
      |
      v
API Gateway :8090
      |
      +-------------------+-------------------+
      |                   |                   |
      v                   v                   v
User Service          Vehicle Service     Booking Service
:8083                  :8081              :8082
      |                   |                   |
   user_db             vehicle_db        booking_db
   PostgreSQL           PostgreSQL        PostgreSQL

Eureka Server :8761
(service discovery)
```

The frontend should call **only the API Gateway**:

``` text
VITE_API_BASE_URL=http://localhost:8090
```

Do not call ports 8081/8082/8083 directly from React.

------------------------------------------------------------------------

## 2. Backend services

  Service             Port Purpose
  ----------------- ------ ---------------------------------------
  Eureka              8761 Service discovery
  API Gateway         8090 Frontend entry point + JWT validation
  Vehicle Service     8081 Vehicle CRUD/status
  Booking Service     8082 Booking lifecycle
  User Service        8083 Registration/login/users/JWT

Each microservice has its own PostgreSQL database.

------------------------------------------------------------------------

## 3. `.env`

Create:

``` env
VITE_API_BASE_URL=http://localhost:8090
```

Use:

``` js
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL;
```

Do not hard-code the Gateway URL throughout components.

------------------------------------------------------------------------

## 4. Axios setup

Create one central Axios instance:

``` js
import axios from "axios";

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL,
  headers: {
    "Content-Type": "application/json"
  }
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem("token");

  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }

  return config;
});

export default api;
```

Store login data simply:

``` js
localStorage.setItem("token", response.data.token);
localStorage.setItem("userId", response.data.userId);
localStorage.setItem("name", response.data.name);
localStorage.setItem("email", response.data.email);
localStorage.setItem("role", response.data.role);
```

Logout should remove these values.

------------------------------------------------------------------------

# 5. Authentication

## Register

``` http
POST /api/auth/register
```

``` json
{
  "name": "Tejith",
  "email": "tejith@example.com",
  "password": "Test@123"
}
```

Registration creates a **CUSTOMER**. Do not provide an ADMIN selector.

## Login

``` http
POST /api/auth/login
```

``` json
{
  "email": "tejith@example.com",
  "password": "Test@123"
}
```

Response:

``` json
{
  "token": "<JWT>",
  "userId": 2,
  "name": "Tejith",
  "email": "tejith@example.com",
  "role": "CUSTOMER"
}
```

Admin login:

``` json
{
  "email": "admin@driveease.com",
  "password": "Admin@123"
}
```

The admin account is for the current local-development setup.

After login: - CUSTOMER → customer dashboard - ADMIN → admin dashboard

------------------------------------------------------------------------

# 6. User API

``` http
GET /api/users/{id}
```

Example response:

``` json
{
  "id": 2,
  "name": "Tejith",
  "email": "tejith@example.com",
  "role": "CUSTOMER",
  "createdAt": "...",
  "updatedAt": "..."
}
```

**Password must never be displayed in the frontend.**

------------------------------------------------------------------------

# 7. Vehicle APIs

  ----------------------------------------------------------------------------------------------
  Method            Endpoint                                 Access            Purpose
  ----------------- ---------------------------------------- ----------------- -----------------
  POST              `/api/vehicles`                          ADMIN             Add vehicle

  GET               `/api/vehicles`                          CUSTOMER/ADMIN    List vehicles

  GET               `/api/vehicles/{id}`                     CUSTOMER/ADMIN    Vehicle details

  PUT               `/api/vehicles/{id}`                     ADMIN             Edit vehicle

  DELETE            `/api/vehicles/{id}`                     ADMIN             Delete vehicle

  GET               `/api/vehicles/status/available`         CUSTOMER/ADMIN    Available
                                                                               vehicles

  PATCH             `/api/vehicles/{id}/status?status=...`   ADMIN             Change status
  ----------------------------------------------------------------------------------------------

Statuses:

``` text
AVAILABLE
RESERVED
RENTED
MAINTENANCE
INACTIVE
```

Example create:

``` http
POST /api/vehicles
```

``` json
{
  "registrationNumber": "AP39AB1234",
  "brand": "Toyota",
  "model": "Innova",
  "vehicleType": "SUV",
  "year": 2025,
  "dailyRate": 2500.00,
  "status": "AVAILABLE"
}
```

If the current backend `VehicleRequest` does not accept `status`, omit
it. **Do not modify the backend DTO.**

------------------------------------------------------------------------

# 8. Booking APIs

  ----------------------------------------------------------------------------------------------
  Method            Endpoint                                 Access            Purpose
  ----------------- ---------------------------------------- ----------------- -----------------
  POST              `/api/bookings`                          CUSTOMER/ADMIN    Create booking

  GET               `/api/bookings`                          CUSTOMER/ADMIN    List bookings

  GET               `/api/bookings/{id}`                     CUSTOMER/ADMIN    Get booking

  PATCH             `/api/bookings/{id}/status?status=...`   ADMIN             Change status

  POST              `/api/bookings/{id}/cancel`              CUSTOMER/ADMIN    Cancel

  POST              `/api/bookings/{id}/return`              CUSTOMER/ADMIN    Return
  ----------------------------------------------------------------------------------------------

Create:

``` http
POST /api/bookings
```

``` json
{
  "vehicleId": 1,
  "userId": 2,
  "startDate": "2026-09-21",
  "endDate": "2026-09-21"
}
```

The normal customer UI should automatically use the logged-in user's
`userId`; do not ask customers to type it.

Same-day booking is valid:

``` text
startDate = endDate
```

The backend rejects an end date earlier than the start date.

------------------------------------------------------------------------

# 9. Booking lifecycle

``` text
PENDING
   |
   v
CONFIRMED
   |
   v
ACTIVE
   |
   v
COMPLETED

PENDING / CONFIRMED
        |
        v
    CANCELLED
```

Typical vehicle synchronization:

``` text
CONFIRMED -> vehicle RESERVED
ACTIVE    -> vehicle RENTED
COMPLETED -> vehicle AVAILABLE
CANCELLED -> vehicle AVAILABLE when no other relevant active booking remains
```

The backend is authoritative for these rules.

------------------------------------------------------------------------

# 10. Customer functionality

Build:

### Customer Dashboard

-   Welcome message
-   available vehicle count/list
-   active/recent bookings
-   quick actions

### Vehicles

Call:

``` http
GET /api/vehicles/status/available
```

Vehicle card should show: - brand - model - type - year - daily rate -
status - Book button

### Create Booking

Form: - vehicle - start date - end date

Call:

``` http
POST /api/bookings
```

### My Bookings

Call:

``` http
GET /api/bookings
```

Customer receives only their own bookings.

Show: - booking ID - vehicle - dates - status - actions

Actions: - PENDING/CONFIRMED → Cancel - ACTIVE → Return -
COMPLETED/CANCELLED → no action

### Booking details

``` http
GET /api/bookings/{id}
```

Customer can only access their own booking.

------------------------------------------------------------------------

# 11. Admin functionality

### Admin Dashboard

Show useful summary cards based on existing API data: - total vehicles -
available - reserved - rented - total bookings

Do not create new backend statistics APIs.

### Manage Vehicles

``` http
GET /api/vehicles
POST /api/vehicles
PUT /api/vehicles/{id}
DELETE /api/vehicles/{id}
PATCH /api/vehicles/{id}/status?status=...
```

Use a clean table with: - ID - registration - brand - model - type -
year - rate - status - actions

### Manage Bookings

``` http
GET /api/bookings
```

Admin sees all bookings.

Admin can change status:

``` http
PATCH /api/bookings/{id}/status?status=CONFIRMED
PATCH /api/bookings/{id}/status?status=ACTIVE
```

------------------------------------------------------------------------

# 12. Internal API --- never call from React

Do **not** use:

``` http
/api/internal/vehicles/{id}/status
```

This is only for Booking Service → Vehicle Service communication.

React should use the normal admin endpoint:

``` http
/api/vehicles/{id}/status
```

------------------------------------------------------------------------

# 13. Suggested frontend structure

``` text
src/
├── api/
│   ├── axios.js
│   ├── authApi.js
│   ├── userApi.js
│   ├── vehicleApi.js
│   └── bookingApi.js
│
├── components/
│   ├── Navbar.jsx
│   ├── ProtectedRoute.jsx
│   ├── RoleRoute.jsx
│   ├── LoadingSpinner.jsx
│   ├── ErrorMessage.jsx
│   ├── StatusBadge.jsx
│   ├── VehicleCard.jsx
│   ├── VehicleTable.jsx
│   ├── VehicleForm.jsx
│   ├── BookingCard.jsx
│   └── BookingTable.jsx
│
├── context/
│   └── AuthContext.jsx
│
├── pages/
│   ├── Home.jsx
│   ├── Login.jsx
│   ├── Register.jsx
│   ├── NotFound.jsx
│   ├── customer/
│   │   ├── CustomerDashboard.jsx
│   │   ├── Vehicles.jsx
│   │   ├── CreateBooking.jsx
│   │   ├── MyBookings.jsx
│   │   └── Profile.jsx
│   └── admin/
│       ├── AdminDashboard.jsx
│       ├── ManageVehicles.jsx
│       ├── AddVehicle.jsx
│       ├── EditVehicle.jsx
│       └── ManageBookings.jsx
│
├── utils/
│   └── formatters.js
│
├── App.jsx
├── main.jsx
└── index.css
```

This structure can be simplified if necessary, but keep API calls
separate from UI components.

------------------------------------------------------------------------

# 14. Suggested routes

``` text
/
 /login
 /register

/customer
/customer/vehicles
/customer/bookings
/customer/bookings/:id
/customer/profile

/admin
/admin/vehicles
/admin/vehicles/add
/admin/vehicles/edit/:id
/admin/bookings
```

Use protected routes.

Customers must not access admin pages.

Admins can access admin pages.

------------------------------------------------------------------------

# 15. API modules

Example `bookingApi.js`:

``` js
import api from "./axios";

export const createBooking = (data) =>
  api.post("/api/bookings", data);

export const getBookings = () =>
  api.get("/api/bookings");

export const getBooking = (id) =>
  api.get(`/api/bookings/${id}`);

export const updateBookingStatus = (id, status) =>
  api.patch(`/api/bookings/${id}/status`, null, {
    params: { status }
  });

export const cancelBooking = (id) =>
  api.post(`/api/bookings/${id}/cancel`);

export const returnBooking = (id) =>
  api.post(`/api/bookings/${id}/return`);
```

Create similar modules for auth, users and vehicles.

------------------------------------------------------------------------

# 16. Error handling

Handle these statuses:

    Status Meaning
  -------- -----------------------------------------
       200 Success
       201 Created
       400 Invalid request
       401 Missing/invalid JWT
       403 Authenticated but not authorized
       404 Resource not found
       409 Business conflict, e.g. booking overlap
       500 Server error

Example:

``` js
catch (error) {
  const status = error.response?.status;

  if (status === 401) {
    // redirect to login / clear session
  } else if (status === 403) {
    // show "Not authorized"
  } else if (status === 409) {
    // show booking conflict
  } else {
    // show generic error
  }
}
```

Do not depend on a specific error-message JSON shape.

------------------------------------------------------------------------

# 17. UI requirements

Build a clean, modern, responsive student-project UI.

Use: - consistent spacing - cards - tables - rounded corners - subtle
shadows - responsive navigation - status badges - loading states - empty
states - error messages - confirmation dialog before delete -
mobile-friendly layout

Suggested status appearance:

``` text
AVAILABLE    -> positive
RESERVED     -> warning
RENTED       -> active
MAINTENANCE  -> warning/error
INACTIVE     -> muted
PENDING      -> warning
CONFIRMED    -> positive
ACTIVE       -> active
COMPLETED    -> positive
CANCELLED    -> muted/error
```

Avoid excessive animations and unnecessary libraries.

------------------------------------------------------------------------

# 18. Do not duplicate backend business logic

The frontend may improve UX, but the backend is the source of truth.

Do not implement backend rules such as: - authorization - booking
overlap as the final validation - vehicle lifecycle enforcement -
customer ownership security - JWT validation - database logic -
service-to-service calls

For example, the frontend can hide Delete Vehicle from customers, but
the backend must still return 403 if they attempt it.

------------------------------------------------------------------------

# 19. Security cases the frontend should handle

### Customer tries admin operation

``` http
PATCH /api/vehicles/1/status?status=MAINTENANCE
```

Expected:

``` text
403 Forbidden
```

### Customer accesses another user's booking

``` http
GET /api/bookings/{other-booking-id}
```

Expected:

``` text
403 Forbidden
```

### Customer uses another user's ID

``` http
POST /api/bookings
```

Expected:

``` text
403 Forbidden
```

### Missing/invalid JWT

Expected:

``` text
401 Unauthorized
```

------------------------------------------------------------------------

# 20. Main end-to-end demo

The frontend should make this flow easy:

``` text
Login/Register
      |
      v
Customer Dashboard
      |
      v
Browse Available Vehicles
      |
      v
Select Vehicle + Dates
      |
      v
Create Booking
      |
      v
Admin Login
      |
      v
Admin sees Booking
      |
      v
Confirm -> Vehicle RESERVED
      |
      v
Activate -> Vehicle RENTED
      |
      v
Return -> Booking COMPLETED
      |
      v
Vehicle AVAILABLE
```

Also demonstrate: - booking overlap → 409 - unauthorized customer action
→ 403 - missing token → 401

------------------------------------------------------------------------

# 21. Build order

Implement in this order:

1.  Create/configure React app.
2.  Install Axios and React Router.
3.  Add `.env`.
4.  Create Axios instance.
5.  Add JWT interceptor.
6.  Create AuthContext.
7.  Build Login.
8.  Build Register.
9.  Add protected/role routes.
10. Build customer dashboard.
11. Build vehicle listing.
12. Build booking creation.
13. Build customer bookings.
14. Build cancellation/return.
15. Build admin dashboard.
16. Build vehicle CRUD.
17. Build admin booking management.
18. Add loading/error/empty states.
19. Add responsive CSS.
20. Run complete integration test.

------------------------------------------------------------------------

# 22. Completion checklist

-   [ ] `.env` works
-   [ ] Axios works
-   [ ] JWT interceptor works
-   [ ] Register works
-   [ ] Customer login works
-   [ ] Admin login works
-   [ ] Logout works
-   [ ] Customer dashboard works
-   [ ] Vehicle listing works
-   [ ] Create booking works
-   [ ] My bookings works
-   [ ] Cancellation works
-   [ ] Return works
-   [ ] Admin dashboard works
-   [ ] Vehicle CRUD works
-   [ ] Vehicle status management works
-   [ ] Admin booking management works
-   [ ] Customer/admin route protection works
-   [ ] 401/403/404/409 handling works
-   [ ] Responsive styling works
-   [ ] No backend files changed

------------------------------------------------------------------------

# 23. If a backend change is required

**STOP. Do not modify backend.**

Tell the developer:

``` text
BACKEND CHANGE REQUIRED

Problem:
<what is preventing the frontend>

Affected service:
<User / Vehicle / Booking / Gateway>

Required change:
<exact backend/config change>

Why:
<short reason>

Manual action:
<exact code/config change for the developer to apply>
```

CORS is the expected example. If the browser blocks the frontend because
of CORS, report it and provide the manual Spring/Gateway change; do not
apply it automatically.

------------------------------------------------------------------------

# 24. Final agent instruction

Build **only the React frontend**.

Use the existing backend exactly as documented.

Priorities:

1.  Correct API integration.
2.  Authentication.
3.  Customer workflow.
4.  Admin workflow.
5.  Clean component structure.
6.  Good CSS.
7.  Responsive design.
8.  Clear loading/error/empty states.
9.  Maintainable code.

Do not over-engineer.

**The backend is fixed. The frontend adapts to it.**
