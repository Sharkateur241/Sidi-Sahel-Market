# sahelmarket-web-user

A new **web page** frontend for the macro sahelmarket project, built with **Java + Spring Boot + Thymeleaf**.

This is meant to be easier to run in **VS Code** than `sahelmarket-app-web`, and it works beside your existing:

- `sahelmarket-admin` backend
- `sahelmarket-admin-web` frontend
- `sahelmarket-portal` backend for user-side APIs

## What this project does

- Home page using `sahelmarket-portal` APIs
- Login/logout using `/sso/login` and `/sso/info`
- Product search and product detail
- Add to cart and cart list
- Basic profile page
- Basic orders page

## Important

This project needs the **user backend** (`sahelmarket-portal`) running.

Default backend URL is:

```yaml
sahelmarket:
  api:
    base-url: http://localhost:8085
```

If your `sahelmarket-portal` runs on another port, change it in:

```text
src/main/resources/application.yml
```

## Run in VS Code

### 1. Start the backend user module

From your backend project:

```bash
cd Thesis-Backend/sahelmarket/sahelmarket-portal
mvn spring-boot:run
```

### 2. Run this web project

Open this folder in VS Code, then run:

```bash
mvn spring-boot:run
```

### 3. Open in browser

```text
http://localhost:8090
```

## Notes

- Session token is stored in the Spring session, not in browser localStorage.
- Styling is intentionally simple so you can edit it easily.
- This is a clean web replacement idea for `sahelmarket-app-web`, inspired by its API structure.

## Good next upgrades

- order detail page
- address management page
- coupon page
- better product gallery
- checkout flow
- registration page
