# 🎬 FrameHouse

**FrameHouse** is a full-stack OTT-style video streaming platform built with React, Spring Boot, MySQL, React Native/Expo, and Razorpay. It provides content discovery, movies and series, viewer profiles, age restrictions, watchlists, recommendations, subscriptions, reviews, streaming sessions, and administrative content management.

## 🌐 Live Demo

### [▶ Launch FrameHouse](https://framehouse-cloud-demo.vercel.app/login)



---

## 📸 Application Preview

### 🖥️ React Web Application

#### Content Discovery

![FrameHouse Web Home](docs/screenshots/web/web-home.png)

#### Video Details & Viewer Reviews

![FrameHouse Video Details](docs/screenshots/web/web-video-details.png)

### 📱 React Native Application

The mobile client provides the same FrameHouse viewer experience in a touch-friendly interface.

<table>
<tr>
<td align="center"><strong>Sign In</strong></td>
<td align="center"><strong>Browse</strong></td>
<td align="center"><strong>Account</strong></td>
</tr>
<tr>
<td><img src="docs/screenshots/mobile/mobile-login.jpeg" width="250" alt="FrameHouse React Native Login"></td>
<td><img src="docs/screenshots/mobile/mobile-browse.jpeg" width="250" alt="FrameHouse React Native Browse"></td>
<td><img src="docs/screenshots/mobile/mobile-account.jpeg" width="250" alt="FrameHouse React Native Account"></td>
</tr>
</table>

---

## ✨ Core Features

### 🔐 Authentication & Profiles

- User registration and login
- JWT-based authentication
- Remember Me support
- Multiple viewer profiles
- Default profile selection
- Profile photos
- Kids, Teen, Adult and All age restrictions
- Profile-aware content filtering

### 🎥 Streaming & Content

- Movies and series
- Categories and content discovery
- Seasons and episodes
- Video details
- Video playback
- Thumbnails and banner images
- Trailer URLs
- Search
- Continue watching and watch history
- Free, Elite and Premium content levels

### ❤️ Viewer Engagement

- Watchlist / My List
- Likes and dislikes
- Viewer reviews and ratings
- Content sharing
- Personalized recommendations based on viewer activity

### 💳 Subscriptions & Payments

- Multiple subscription plans
- Plan-specific video access levels
- Subscription duration and pricing
- Screen/device limits
- Current subscription information
- Razorpay order creation and payment verification
- Razorpay webhook support

### 🛠️ Administration

Administrators can manage videos, movies, series, categories, seasons, episodes, thumbnails, banners, trailer URLs, age restrictions, content-access levels and subscription plans through the web administration interface.

---

## 🏗️ Architecture

```text
                 FRAMEHOUSE

      ┌─────────────────────────┐
      │    React Web Frontend   │
      │         Vercel          │
      └────────────┬────────────┘
                   │ HTTPS / REST
                   │
React Native ──────┼──────► Spring Boot API
Android App ───────┘             │
                                 │ JDBC / SSL
                                 ▼
                         ┌───────────────┐
                         │     MySQL     │
                         │     Aiven     │
                         └───────────────┘

                   Spring Boot hosted on Render
```

---

## 🧰 Technology Stack

| Layer | Technologies |
| --- | --- |
| Web Frontend | React, JavaScript, React Router |
| Mobile | React Native, Expo |
| Native Mobile | Android |
| Backend | Java, Spring Boot, Spring Security, Spring Data JPA |
| Authentication | JWT |
| ORM | Hibernate / JPA |
| Database | MySQL |
| Payments | Razorpay |
| Frontend Deployment | Vercel |
| Backend Deployment | Render |
| Database Hosting | Aiven |

---

## 📁 Repository Structure

```text
FrameHouse/
├── Spring Boot Backend/
├── React Frontend/
├── React Native/
├── Android/
├── docs/
│   └── screenshots/
│       ├── web/
│       │   ├── web-home.png
│       │   └── web-video-details.png
│       └── mobile/
│           ├── mobile-login.jpeg
│           ├── mobile-browse.jpeg
│           └── mobile-account.jpeg
└── README.md
```

> Directory names can be adjusted to match the exact names used in the repository.

---

## ⚙️ Backend Configuration

The Spring Boot backend supports environment-based database configuration:

```properties
spring.datasource.url=${DB_URL:jdbc:mysql://localhost:3306/video_streaming_db?createDatabaseIfNotExist=true}
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD:manager}
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.jpa.hibernate.ddl-auto=${DDL_AUTO:update}
```

This allows local development to use a local MySQL server while the deployed backend can connect to hosted MySQL.

---

## 🔐 Environment Variables

### Backend

```env
DB_URL=
DB_USERNAME=
DB_PASSWORD=
DDL_AUTO=update

JWT_SECRET=
JWT_EXPIRATION_MS=

ADMIN_EMAIL=
ADMIN_PASSWORD=

RAZORPAY_KEY_ID=
RAZORPAY_KEY_SECRET=
RAZORPAY_WEBHOOK_SECRET=
RAZORPAY_CURRENCY=INR
```

### React Frontend

```env
VITE_API_URL=https://your-backend-domain
```

### React Native

```env
EXPO_PUBLIC_API_BASE_URL=https://your-backend-domain
```

> ⚠️ Never commit real database passwords, JWT secrets, Razorpay secrets, `.env` files, or other production credentials.

---

## 🚀 Run Locally

### Prerequisites

- Java/JDK
- Maven
- Node.js
- npm
- MySQL
- Git
- Expo/Android tooling for mobile development

### 1. Clone the repository

```bash
git clone <repository-url>
cd <repository-directory>
```

### 2. Configure MySQL

Use or create:

```text
video_streaming_db
```

Default local configuration:

```text
Host: localhost
Port: 3306
Database: video_streaming_db
```

### 3. Start Spring Boot

```bash
mvn clean install
mvn spring-boot:run
```

The local API normally runs on port `8080`.

### 4. Start the React frontend

```bash
npm install
npm run dev
```

### 5. Start the React Native application

```bash
npm install
npx expo start
```

Use the development workflow configured by the mobile project when a development build is required.

---

## 🗄️ Application Data

The MySQL database stores application information such as users, viewer profiles, videos, categories, movies, series, seasons, episodes, subscription plans, subscriptions, payments, reviews, likes/dislikes, watchlists, watch history, notifications, recommendations and streaming/session information.

---

## 🔒 Security

FrameHouse uses Spring Security, JWT authentication, role-based authorization, profile-level age restrictions, subscription access control, payment verification and environment-based secret management.

Production deployments should use HTTPS and keep all database, JWT and payment credentials outside source control.

---

## ☁️ Deployment

```text
React Frontend ──► Vercel
                       │
                       ▼
                 Spring Boot
                    Render
                       │
                       ▼
                  Aiven MySQL
```

The web frontend, backend API and database are deployed independently, allowing each layer to be managed and scaled separately.

---

## 🧪 Functional Areas

- Authentication and registration
- Viewer profiles and default profile
- Age-based content restrictions
- Movies, series, categories, seasons and episodes
- Search and browsing
- Personalized recommendations
- Playback and streaming sessions
- Watch history / Continue Watching
- Watchlist / My List
- Likes, dislikes and reviews
- Subscription plans and access levels
- Screen/device limits
- Razorpay payments
- Notifications
- Account management
- Administrative content management

---

## 🔮 Future Improvements

- HLS/DASH adaptive bitrate streaming
- Dedicated object storage for videos and images
- CDN-based media delivery
- More advanced recommendation models
- Improved search and discovery
- CI/CD automation
- Centralized logging and monitoring
- Performance/load testing
- Automated integration and end-to-end tests

---

## 🌐 Try FrameHouse

### [🎬 Open the Live Application](https://framehouse-cloud-demo.vercel.app/login)

---

## 📄 Project Purpose

FrameHouse was developed as a full-stack educational and demonstration project showcasing the integration of modern web, mobile, backend, database, payment and cloud-deployment technologies.

---

<div align="center">

# 🎬 FrameHouse

### Stream. Discover. Enjoy.

**React • Spring Boot • MySQL • React Native • Android • Razorpay**

[Launch FrameHouse](https://framehouse-cloud-demo.vercel.app/login)

</div>
