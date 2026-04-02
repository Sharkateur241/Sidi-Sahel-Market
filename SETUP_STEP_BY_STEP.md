# Thesis Project Step-by-Step Local Setup

This guide gets the full project ready on your machine:
- Backend: `sahelmarket-admin` + `sahelmarket-portal`
- Frontend admin: `sahelmarket-admin-web`
- Frontend user: `sahelmarket-web-user`

## 1. Prerequisites

Make sure these are installed and running:
- JDK 8
- Maven 3.8+
- Node.js 20+
- MySQL 5.7+ (database: `sahelmarket`)
- Redis (port `6379`)
- MongoDB (port `27017`)
- RabbitMQ (port `5672`, vhost `/sahelmarket`, user/pass `sahelmarket`)

## 2. Import Database

Import SQL file:
- `Thesis-Backend/sahelmarket/document/sql/sahelmarket.sql`

Create DB first if needed:
```sql
CREATE DATABASE sahelmarket DEFAULT CHARACTER SET utf8mb4;
```

## 3. Check Key Local Configs

Already aligned in your project:
- `sahelmarket-admin` API base for admin web: `http://localhost:8080`
- `sahelmarket-portal` server port: `8085`
- `sahelmarket-web-user` backend base URL: `http://localhost:8085`
- `sahelmarket-web-user` server port: `8090`

Files:
- `Thesis-Frontend/sahelmarket-admin-web/.env`
- `Thesis-Backend/sahelmarket/sahelmarket-portal/src/main/resources/application-dev.yml`
- `Thesis-Frontend/sahelmarket-web-user/src/main/resources/application.yml`

## 4. Start Backend Services

Open terminal A (admin API):
```powershell
cd Thesis-Backend/sahelmarket/sahelmarket-admin
mvn spring-boot:run
```

Open terminal B (user API):
```powershell
cd Thesis-Backend/sahelmarket/sahelmarket-portal
mvn spring-boot:run
```

Health checks:
- `http://localhost:8080/admin/login` (POST endpoint for admin login)
- `http://localhost:8085/home/content` (GET should return JSON)

## 5. Start Frontend Admin

Open terminal C:
```powershell
cd Thesis-Frontend/sahelmarket-admin-web
npm install
npm run dev
```

Open:
- `http://localhost:5173`

Admin login (seed default):
- username: `admin`
- password: `123456`

## 6. Start Frontend User

Open terminal D:
```powershell
cd Thesis-Frontend/sahelmarket-web-user
mvn spring-boot:run
```

Open:
- `http://localhost:8090`

User login (verified):
- username: `test`
- password: `123456`

## 7. What Was Already Fixed

`sahelmarket-web-user` had a 500 on home page because `sahelmarket-portal` list APIs return:
- `{"data":[...]}`

But controller expected:
- `{"data":{"list":[...]}}`

Fix was applied in:
- `Thesis-Frontend/sahelmarket-web-user/src/main/java/com/example/sahelmarketwebuser/controller/WebController.java`

## 8. Quick Troubleshooting

If admin frontend cannot login:
- confirm `sahelmarket-admin` is running on `8080`
- check `Thesis-Frontend/sahelmarket-admin-web/.env` has:
  - `VITE_BASE_SERVER_URL = http://localhost:8080`

If user frontend cannot login:
- confirm `sahelmarket-portal` is running on `8085`
- test:
```powershell
Invoke-RestMethod -Uri "http://localhost:8085/sso/login" -Method Post -Body @{username='test';password='123456'} -ContentType "application/x-www-form-urlencoded"
```

If home page shows error:
- restart `sahelmarket-web-user` after latest code changes

