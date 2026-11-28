# DriveEase Testing Guide

This guide covers the available API endpoints, simple Postman requests, configuration, and how to run the comprehensive JUnit 5 and Mockito test suites.

## 1. Start the Services

Requirements: Java 21, PostgreSQL 17+, and the Maven wrappers.
Databases: `driveease_user`, `driveease_vehicle`, and `driveease_booking`.

Start each service from `driveease-backend` in this order:

1. `eureka-server` — port `8761`
2. `user-service` — port `8083`
3. `vehicle-service` — port `8081`
4. `booking-service` — port `8082`
5. `api-gateway` — port `8090`

Example:
```powershell
cd eureka-server; .\mvnw.cmd spring-boot:run
cd user-service; .\mvnw.cmd spring-boot:run
cd vehicle-service; .\mvnw.cmd spring-boot:run
cd booking-service; .\mvnw.cmd spring-boot:run
cd api-gateway; .\mvnw.cmd spring-boot:run
```

All microservices register with Eureka at `http://localhost:8761/eureka/`.

---

## 2. API Gateway Endpoints (`http://localhost:8090`)

Base URL: `http://localhost:8090`

Use **Authorization: Bearer <token>** for protected endpoints.

### Authentication (User Service)
- `POST {{baseUrl}}/api/auth/register` — Public
- `POST {{baseUrl}}/api/auth/login` — Public (returns JWT with `role` and `userId`)

### Vehicle Management (Vehicle Service)
- `GET {{baseUrl}}/api/vehicles` — CUSTOMER, ADMIN
- `GET {{baseUrl}}/api/vehicles/{id}` — CUSTOMER, ADMIN
- `GET {{baseUrl}}/api/vehicles/available` — CUSTOMER, ADMIN
- `POST {{baseUrl}}/api/vehicles` — ADMIN only (supports `ratePerKm`, `dailyRate`, `driverId`)
- `PUT {{baseUrl}}/api/vehicles/{id}` — ADMIN only
- `DELETE {{baseUrl}}/api/vehicles/{id}` — ADMIN only
- `PATCH {{baseUrl}}/api/vehicles/{id}/status?status=...` — ADMIN only

### Driver Management (Vehicle Service)
- `POST {{baseUrl}}/api/drivers` — ADMIN only
  ```json
  {
    "name": "Ramesh Kumar",
    "phone": "9876543210",
    "licenseNumber": "DL-IND-001"
  }
  ```
- `GET {{baseUrl}}/api/drivers` — CUSTOMER, ADMIN
- `GET {{baseUrl}}/api/drivers/{id}` — CUSTOMER, ADMIN
- `PUT {{baseUrl}}/api/drivers/{id}` — ADMIN only
- `DELETE {{baseUrl}}/api/drivers/{id}` — ADMIN only (fails if driver is assigned to a vehicle)

### Driver-to-Vehicle Assignment (Vehicle Service)
- `PUT {{baseUrl}}/api/vehicles/{vehicleId}/driver/{driverId}` — ADMIN only
  - Assigns or reassigns driver to vehicle.
  - Automatically releases previous vehicle assignment if driver was already assigned elsewhere (1-to-1 unique mapping).
- `GET {{baseUrl}}/api/vehicles/{vehicleId}/driver` — CUSTOMER, ADMIN
  - Returns the assigned driver for the vehicle.

### Booking Service (Distance-Based Pricing & Historical Driver Snapshot)
- `POST {{baseUrl}}/api/bookings` — CUSTOMER, ADMIN
  ```json
  {
    "vehicleId": 1,
    "userId": 10,
    "startDate": "2026-12-01",
    "endDate": "2026-12-05",
    "sourcePlace": "Hyderabad",
    "destinationPlace": "Vijayawada"
  }
  ```
  - **Authoritative Cost Calculation**: `cost = distanceKm × vehicle.ratePerKm`
  - Validates source and destination places.
  - Resolves actual road distance via configurable road routing provider (`OSRM` / fallback road distance table).
  - Captures `driverId` at time of booking as an immutable historical snapshot.
  - Rejects creation if vehicle has no assigned driver or non-positive `ratePerKm`.
  - Rejects customer attempting to book on behalf of another user ID.
  - Client-supplied `cost` or `distanceKm` fields are ignored.
- `GET {{baseUrl}}/api/bookings` — CUSTOMER (own bookings), ADMIN (all bookings)
- `GET {{baseUrl}}/api/bookings/{id}` — CUSTOMER (own booking), ADMIN
- `PATCH {{baseUrl}}/api/bookings/{id}/status?status=CONFIRMED` — ADMIN only
- `POST {{baseUrl}}/api/bookings/{id}/cancel` — CUSTOMER (own booking), ADMIN
- `POST {{baseUrl}}/api/bookings/{id}/return` — CUSTOMER (own booking), ADMIN

---

## 3. Distance Calculation Provider Configuration

In `booking-service/src/main/resources/application.properties`:

```properties
driveease.distance.provider.url=${ROUTING_API_URL:https://router.project-osrm.org}
driveease.distance.provider.api-key=${ROUTING_API_KEY:}
driveease.distance.provider.timeout-ms=${ROUTING_TIMEOUT_MS:5000}
driveease.distance.provider.enabled=${ROUTING_PROVIDER_ENABLED:true}
```

The service uses an extensible `DistanceCalculationService` interface. The implementation `RoadDistanceCalculationServiceImpl` supports:
1. Coordinate-based road routing (`lat,lon` -> OSRM API).
2. City-based road routing with coordinate resolution and OSRM integration.
3. Resilient road distance fallback table between major Indian hubs (e.g. Hyderabad, Bangalore, Mumbai, Pune, Delhi, Jaipur, Chennai, Vijayawada).

---

## 4. Swagger UI Verification

| Service | Port | Swagger UI URL |
| :--- | :--- | :--- |
| **User Service** | `8083` | [http://localhost:8083/swagger-ui/index.html](http://localhost:8083/swagger-ui/index.html) |
| **Vehicle Service** | `8081` | [http://localhost:8081/swagger-ui/index.html](http://localhost:8081/swagger-ui/index.html) |
| **Booking Service** | `8082` | [http://localhost:8082/swagger-ui/index.html](http://localhost:8082/swagger-ui/index.html) |

---

## 5. Automated Test Suites & Results

All tests run locally using the Maven wrapper without needing external microservices running:

```powershell
cd vehicle-service; .\mvnw.cmd test
cd booking-service; .\mvnw.cmd test
cd user-service; .\mvnw.cmd test
cd api-gateway; .\mvnw.cmd test
cd eureka-server; .\mvnw.cmd test
```

### Test Results Breakdown

| Microservice | Tests Executed | Passed | Failures | Errors | Skipped | Status |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| **Vehicle Service** | 74 | 74 | 0 | 0 | 0 | **PASSED** |
| **Booking Service** | 61 | 61 | 0 | 0 | 0 | **PASSED** |
| **User Service** | 26 | 26 | 0 | 0 | 0 | **PASSED** |
| **API Gateway** | 7 | 7 | 0 | 0 | 0 | **PASSED** |
| **Eureka Server** | 5 | 5 | 0 | 0 | 0 | **PASSED** |
| **Total** | **173** | **173** | **0** | **0** | **0** | **100% SUCCESS** |
