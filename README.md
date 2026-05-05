<p align="center">
  <img src="https://img.shields.io/badge/🛡️_G--13_SENTINEL-Fraud_Detection_System-ef4444?style=for-the-badge&labelColor=0a0f1e" alt="G-13 Sentinel" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Spring_Boot-3.2.5-6DB33F?style=flat-square&logo=springboot&logoColor=white" />
  <img src="https://img.shields.io/badge/React-19.2-61DAFB?style=flat-square&logo=react&logoColor=black" />
  <img src="https://img.shields.io/badge/MySQL-8.0-4479A1?style=flat-square&logo=mysql&logoColor=white" />
  <img src="https://img.shields.io/badge/Redis-7.x-DC382D?style=flat-square&logo=redis&logoColor=white" />
  <img src="https://img.shields.io/badge/Vite-8.0-646CFF?style=flat-square&logo=vite&logoColor=white" />
  <img src="https://img.shields.io/badge/Java-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white" />
</p>

<p align="center">
  <b>Real-time, risk-based authentication engine that replaces static password login<br/>with intelligent fraud detection using behavioral analytics and geolocation intelligence.</b>
</p>

<p align="center">
  <a href="#-system-architecture">Architecture</a> •
  <a href="#-risk-scoring-engine">Risk Engine</a> •
  <a href="#-admin-dashboard">Dashboard</a> •
  <a href="#-api-reference">API</a> •
  <a href="#-quick-start">Quick Start</a> •
  <a href="#-demo-scenarios">Demo</a>
</p>

---

## 🔍 Overview

**G-13 Sentinel** is a next-generation fraud detection system that evaluates every login attempt in real time. Instead of static username/password checks, it captures rich metadata — IP address, geolocation, device fingerprint, login velocity — and feeds it through a **multi-rule risk scoring engine** that returns a score from `0–100`.

Based on the score, the system dynamically decides:

| Score Range | Action | What Happens |
|:-----------:|:------:|:-------------|
| `0 – 30` | ✅ **ALLOW** | Immediate access, device registered as trusted |
| `31 – 70` | 🔐 **MFA** | OTP sent via email, 5-minute verification window |
| `71 – 100` | 🚫 **BLOCK** | IP blocked for 30 minutes, security alert emailed |

---

## 🏗 System Architecture

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                          G-13 SENTINEL — SYSTEM OVERVIEW                    │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│   ┌──────────────┐         ┌──────────────────────────────────────────┐     │
│   │              │  HTTP   │          SPRING BOOT BACKEND             │     │
│   │    REACT     │◄───────►│              (Port 8080)                 │     │
│   │   FRONTEND   │  Vite   │                                          │     │
│   │  (Port 5173) │  Proxy  │  ┌─────────────────────────────────┐    │     │
│   │              │         │  │       AuthController            │    │     │
│   │  ┌────────┐  │         │  │    POST /api/auth/login         │    │     │
│   │  │ Login  │  │         │  └────────────┬────────────────────┘    │     │
│   │  │  Page  │  │         │               │                         │     │
│   │  └────────┘  │         │  ┌────────────▼────────────────────┐    │     │
│   │  ┌────────┐  │         │  │        AuthService              │    │     │
│   │  │  OTP   │  │         │  │   (Orchestration Pipeline)      │    │     │
│   │  │Verify  │  │         │  └────────────┬────────────────────┘    │     │
│   │  └────────┘  │         │               │                         │     │
│   │  ┌────────┐  │         │     ┌─────────▼──────────┐              │     │
│   │  │Blocked │  │         │     │  🧠 RISK ENGINE    │              │     │
│   │  │ Page   │  │         │     │   (Score 0–100)    │              │     │
│   │  └────────┘  │         │     │                    │              │     │
│   │  ┌────────┐  │         │     │  6 Scoring Rules   │              │     │
│   │  │ Admin  │──│─────────│─►   │  Additive Model    │              │     │
│   │  │Dashboard│ │         │     └────────┬───────────┘              │     │
│   │  └────────┘  │         │              │                          │     │
│   └──────────────┘         │   ┌──────────▼───────────────┐          │     │
│                            │   │  ALLOW │ MFA │ BLOCK     │          │     │
│                            │   └──────────────────────────┘          │     │
│                            └──────┬───────────────┬──────────────────┘     │
│                                   │               │                        │
│                          ┌────────▼──┐     ┌──────▼──────┐                 │
│                          │  MySQL    │     │   Redis     │                 │
│                          │  (3306)   │     │   (6379)    │                 │
│                          │           │     │             │                 │
│                          │ • users   │     │ • OTP codes │                 │
│                          │ • login   │     │ • Rate lmts │                 │
│                          │   attempts│     │ • Velocity  │                 │
│                          │ • blocked │     │   counters  │                 │
│                          │   _ips    │     │             │                 │
│                          │ • known   │     └─────────────┘                 │
│                          │   devices │                                     │
│                          │ • admin   │     ┌─────────────┐                 │
│                          │   _config │     │  ipinfo.io  │                 │
│                          └───────────┘     │  (GeoIP)    │                 │
│                                            └─────────────┘                 │
└─────────────────────────────────────────────────────────────────────────────┘
```

### Request Lifecycle

```
  User clicks "Log In"
        │
        ▼
┌───────────────────┐     ┌──────────────────┐     ┌─────────────────────┐
│  LoginMetadata    │────►│   Rate Limit     │────►│  IP Block Check     │
│  Filter           │     │   Check (Redis)  │     │  (MySQL)            │
│                   │     │                  │     │                     │
│  Captures:        │     │  Blocked? ──► 🚫 │     │  Blocked? ──► 🚫    │
│  • Client IP      │     └──────────────────┘     └─────────────────────┘
│  • User-Agent     │                                       │
│  • Timestamp      │                                       ▼
└───────────────────┘                              ┌─────────────────────┐
                                                   │  Credential Check   │
                                                   │  (BCrypt verify)    │
                                                   │                     │
                                                   │  Invalid? ──► ❌     │
                                                   │  (record velocity)  │
                                                   └─────────┬───────────┘
                                                             │ Valid ✓
                                                             ▼
  ┌──────────────┐    ┌──────────────┐    ┌──────────────────────────────┐
  │  ipinfo.io   │───►│  UA Parser   │───►│     🧠 RISK ENGINE          │
  │  GeoIP API   │    │  Device FP   │    │                              │
  │              │    │              │    │  Rule 1: Blacklisted IP +40  │
  │  Returns:    │    │  Returns:    │    │  Rule 2: Brute Force    +30  │
  │  • Country   │    │  • Device    │    │  Rule 3: New Device     +20  │
  │  • City      │    │  • Browser   │    │  Rule 4: New Country    +25  │
  │  • Lat/Long  │    │  • Finger-   │    │  Rule 5: Impossible     +35  │
  │              │    │    print     │    │           Travel             │
  └──────────────┘    └──────────────┘    │  Rule 6: Odd Hours     +10  │
                                          └──────────────┬───────────────┘
                                                         │
                                          ┌──────────────▼───────────────┐
                                          │      Score Resolution        │
                                          │                              │
                                          │  0–30  ──► ✅ ALLOW          │
                                          │  31–70 ──► 🔐 MFA → OTP     │
                                          │  71–100──► 🚫 BLOCK → Alert  │
                                          └──────────────────────────────┘
```

---

## 🧠 Risk Scoring Engine

The heart of G-13 is an **additive risk scoring model** with 6 independent rules. Each rule adds to a cumulative score, and the final score determines the action.

### Scoring Rules

| # | Rule | Score | Trigger Condition |
|:-:|:-----|:-----:|:------------------|
| 1 | **Blacklisted IP** | `+40` | IP matches known VPN / TOR / proxy CIDR ranges |
| 2 | **Brute Force** | `+30` | 5+ failed login attempts from same IP within 60s (Redis velocity tracking) |
| 3 | **New Device** | `+20` | User-Agent fingerprint not found in `known_devices` table |
| 4 | **New Country** | `+25` | GeoIP country differs from all logins in the past 90 days |
| 5 | **Impossible Travel** | `+35` | Haversine distance > 500km AND time elapsed < 3 hours from last login |
| 6 | **Odd Hours** | `+10` | Login > 6 hours away from user's historical average login hour |

### Example Scenarios

```
Scenario A: Normal login from known device
  Rule 3: Known device  → +0
  Rule 4: Same country   → +0
  Total: 0 → ✅ ALLOW

Scenario B: New device + new country  
  Rule 3: New device     → +20
  Rule 4: New country    → +25
  Total: 45 → 🔐 MFA REQUIRED

Scenario C: VPN + brute force + impossible travel
  Rule 1: Blacklisted IP → +40
  Rule 2: Brute force    → +30
  Rule 5: Impossible     → +35
  Total: 105 (capped 100) → 🚫 BLOCKED
```

### Impossible Travel Detection

Uses the **Haversine formula** to calculate the great-circle distance between two GPS coordinates:

```
a = sin²(Δlat/2) + cos(lat₁) · cos(lat₂) · sin²(Δlon/2)
distance = 2R · atan2(√a, √(1-a))
```

If `distance > 500km` AND `time_between_logins < 3 hours` → **Impossible Travel** flagged.

---

## 📊 Admin Dashboard

A real-time **Security Operations Center** accessible at `/admin` with 4 live sections:

### 1. Stats Bar
Auto-refreshes every **30 seconds**. Four metric cards with color-coded backgrounds:

| Card | Color | Data Source |
|:-----|:-----:|:-----------|
| Total Logins Today | 🟢 Green | `COUNT(*) WHERE timestamp > today` |
| Suspicious Attempts | 🟡 Yellow | `COUNT(*) WHERE risk_score > 30 AND timestamp > today` |
| Blocked IPs | 🔴 Red | `COUNT(*) FROM blocked_ips` |
| Active Threats | 🔴 Red (pulsing) | `COUNT(*) WHERE risk_score > 50 AND timestamp > 5min ago` |

### 2. Global Threat Map
Interactive world map built with **react-simple-maps** (no API key needed):

- 🟢 Green dots = `ALLOW`
- 🟡 Yellow dots = `MFA_REQUIRED`
- 🔴 Red dots = `BLOCKED`
- Click any dot → popup with IP, country, risk score, reasons, timestamp
- New dots animate in with a **pulse glow** effect
- Polls for new data every **10 seconds**
- Zoomable and pannable

### 3. Incident Log Table
Live table showing the last **100 login attempts**:

| Column | Details |
|:-------|:--------|
| Time | Monospace timestamp |
| User Email | Truncated with ellipsis |
| IP Address | Monospace font |
| Location | City, Country |
| Device | Device type |
| Browser | Browser name |
| Risk Score | Color-coded badge (green/yellow/red) |
| Action | `ALLOW` / `MFA` / `BLOCK` badge |
| Reasons | Risk rule triggers |

**Features:**
- Filter buttons: `ALL` / `ALLOW` / `MFA` / `BLOCK` (with counts)
- Sortable by **Risk Score** and **Timestamp** (ascending/descending)
- Color-coded row borders: green / yellow / red

### 4. Rule Configuration Panel
Live-tunable security parameters saved to MySQL:

| Control | Type | Default | Range |
|:--------|:-----|:-------:|:------|
| Block After Failed Attempts | Slider | `5` | 1 – 20 |
| Velocity Window (seconds) | Slider | `60` | 10 – 300 |
| Flagged Countries | Text Input | *(empty)* | Comma-separated |
| Impossible Travel Detection | Toggle | `ON` | On / Off |

Save button POSTs config to `/api/admin/config` with visual confirmation.

---

## 🔌 API Reference

### Authentication

| Method | Endpoint | Description |
|:------:|:---------|:------------|
| `POST` | `/api/auth/login` | Authenticate user → returns `ALLOW` / `MFA` / `BLOCK` |
| `POST` | `/api/auth/verify-otp` | Verify OTP code for MFA step-up |

### Admin Dashboard

| Method | Endpoint | Description |
|:------:|:---------|:------------|
| `GET` | `/api/admin/stats` | Returns 4 stat card numbers |
| `GET` | `/api/admin/attempts?limit=100` | Returns login attempt records |
| `GET` | `/api/admin/map-data` | Returns lat/long + action for today's map dots |
| `GET` | `/api/admin/config` | Retrieve current rule configuration |
| `POST` | `/api/admin/config` | Save rule configuration to database |

### Health

| Method | Endpoint | Description |
|:------:|:---------|:------------|
| `GET` | `/api/health` | System health check |

<details>
<summary><b>📋 Sample API Responses</b></summary>

**`GET /api/admin/stats`**
```json
{
  "totalLoginsToday": 47,
  "suspiciousAttempts": 12,
  "blockedIps": 3,
  "activeThreats": 2
}
```

**`GET /api/admin/map-data`** (single entry)
```json
[
  {
    "id": 142,
    "latitude": 35.6762,
    "longitude": 139.6503,
    "actionTaken": "BLOCKED",
    "ipAddress": "103.24.77.98",
    "country": "Japan",
    "city": "Tokyo",
    "riskScore": 85.0,
    "riskReasons": "Impossible Travel: 8,500km in 0.2h; New Country: Japan",
    "timestamp": "2026-05-05 14:32:18"
  }
]
```

**`POST /api/auth/login`** → MFA Response
```json
{
  "status": "MFA_REQUIRED",
  "message": "Additional verification required. Check your email for a verification code.",
  "riskScore": 45.0,
  "sessionToken": "abc-123-def",
  "userName": "Admin User",
  "reasons": ["New Device Detected: Desktop / Firefox", "New Country: Germany"]
}
```

</details>

---

## 🗄 Database Schema

```sql
┌──────────────────────────────────────────────────────────┐
│                    fraud_detection                        │
├──────────────────────────────────────────────────────────┤
│                                                          │
│  ┌─────────────┐       ┌──────────────────────────────┐  │
│  │   users      │       │       login_attempts          │  │
│  ├─────────────┤       ├──────────────────────────────┤  │
│  │ id       PK │◄──┐   │ id              PK           │  │
│  │ email       │   └──│ user_id         FK → users   │  │
│  │ full_name   │       │ ip_address                   │  │
│  │ password    │       │ user_agent                   │  │
│  │   _hash     │       │ country                      │  │
│  │ created_at  │       │ city                         │  │
│  └─────────────┘       │ latitude                     │  │
│                         │ longitude                    │  │
│  ┌──────────────┐      │ device_type                  │  │
│  │ blocked_ips   │      │ browser                      │  │
│  ├──────────────┤      │ timestamp                    │  │
│  │ id        PK │      │ risk_score                   │  │
│  │ ip_address   │      │ action_taken                 │  │
│  │ reason       │      │ risk_reasons                 │  │
│  │ blocked_at   │      └──────────────────────────────┘  │
│  │ expires_at   │                                        │
│  └──────────────┘      ┌──────────────────────────────┐  │
│                         │       known_devices           │  │
│  ┌──────────────┐      ├──────────────────────────────┤  │
│  │ admin_config  │      │ id              PK           │  │
│  ├──────────────┤      │ user_id         FK → users   │  │
│  │ id        PK │      │ device_fingerprint            │  │
│  │ max_failed   │      │ last_seen                    │  │
│  │  _attempts   │      └──────────────────────────────┘  │
│  │ velocity     │                                        │
│  │  _window_s   │                                        │
│  │ flagged      │                                        │
│  │  _countries  │                                        │
│  │ impossible   │                                        │
│  │  _travel_on  │                                        │
│  │ updated_at   │                                        │
│  └──────────────┘                                        │
└──────────────────────────────────────────────────────────┘
```

---

## 🛠 Tech Stack

| Layer | Technology | Purpose |
|:------|:-----------|:--------|
| **Frontend** | React 19 + Vite 8 | SPA with hot reload |
| **UI Maps** | react-simple-maps + d3-geo | Interactive threat map (no API key) |
| **Routing** | React Router v7 | Client-side navigation |
| **Backend** | Spring Boot 3.2.5 | REST API + business logic |
| **Security** | Spring Security | Stateless auth, CORS, endpoint protection |
| **ORM** | Spring Data JPA + Hibernate | Database access layer |
| **Database** | MySQL 8.0 | Persistent storage |
| **Cache** | Redis 7.x | OTP storage, rate limiting, velocity tracking |
| **GeoIP** | ipinfo.io API | IP → Country, City, Lat/Long resolution |
| **Device FP** | UAParser (uap-java) | User-Agent → Device, Browser, OS parsing |
| **Email** | Spring Mail + Thymeleaf | OTP and security alert emails |
| **Auth Tokens** | JWT (JSON Web Token) | Stateless session management |
| **Build** | Maven | Backend dependency management |
| **Styling** | Vanilla CSS | Dark-blue + red SOC theme (860 lines) |

---

## 🚀 Quick Start

### Prerequisites

| Requirement | Version | Purpose |
|:------------|:--------|:--------|
| **Java** | 17+ | Spring Boot runtime |
| **Node.js** | 18+ | React dev server |
| **MySQL** | 8.0+ | Primary database |
| **Redis** | 7.x | Caching + rate limiting |
| **Maven** | 3.8+ | Backend build tool |

### 1. Database Setup

```sql
CREATE DATABASE fraud_detection;
```

> The backend will auto-create all tables via JPA/Hibernate on first run.  
> A default admin user `admin@g13.com` / `password123` is seeded automatically.

### 2. Start Redis

```bash
redis-server
```

### 3. Start Backend

```bash
cd backend
mvn spring-boot:run
```

Wait for: `Tomcat started on port 8080`

### 4. Start Frontend

```bash
cd frontend
npm install
npm run dev
```

Access at: **http://localhost:5173**

### 5. Navigate

| URL | Page |
|:----|:-----|
| `/login` | User login page |
| `/dashboard` | Post-login dashboard |
| `/otp` | OTP verification (MFA flow) |
| `/blocked` | IP blocked screen |
| `/admin` | 🛡️ Security Admin Dashboard |

---

## 🎬 Demo Scenarios

### Scenario 1: Happy Path (ALLOW)
1. Open `http://localhost:5173/login`
2. Log in with `admin@g13.com` / `password123`
3. **Result:** Risk Scanner plays → Redirect to Dashboard → Score: `0`

### Scenario 2: Step-Up MFA
1. Open an **Incognito window** or different browser
2. Log in with the same credentials
3. **Result:** "New Device" detected (+20) → OTP page → Check email for 6-digit code → Verify → Dashboard

### Scenario 3: Brute Force Attack
1. Run the attack script:
   ```bash
   cd scripts
   bash brute_force_test.sh
   ```
2. **Result:** After 5 rapid failures, velocity rule triggers (+30) → Score jumps → `BLOCKED`
3. Try normal login → Redirected to Blocked page with 30-min countdown

### Scenario 4: Impossible Travel
1. Connect to a **VPN** (distant country, e.g., Japan)
2. Log in immediately after a local login
3. **Result:** Haversine detects 8,000km+ in < 3 hours → Impossible Travel (+35) + New Country (+25) + New Device (+20) = `80` → `BLOCKED`

---

## 📁 Project Structure

```
G-13_fraud_detection/
│
├── 📂 backend/                          # Spring Boot Application
│   ├── pom.xml                          # Maven dependencies
│   └── src/main/java/com/g13/frauddetection/
│       ├── FraudDetectionApplication.java
│       ├── 📂 config/
│       │   ├── SecurityConfig.java      # CORS, endpoint auth, filters
│       │   ├── RedisConfig.java         # Redis connection + templates
│       │   └── AsyncConfig.java         # Async email execution
│       ├── 📂 controller/
│       │   ├── AdminController.java     # 🛡️ Dashboard API (5 endpoints)
│       │   ├── AuthController.java      # POST /api/auth/login
│       │   ├── OtpController.java       # POST /api/auth/verify-otp
│       │   ├── RiskController.java      # Risk evaluation endpoint
│       │   └── HealthController.java    # System health check
│       ├── 📂 service/
│       │   ├── RiskEngineService.java   # 🧠 Core risk scoring (6 rules)
│       │   ├── AuthService.java         # Login orchestration pipeline
│       │   ├── VelocityService.java     # Redis-based brute force tracking
│       │   ├── RateLimitService.java    # IP rate limiting (Redis)
│       │   ├── BlacklistService.java    # VPN/TOR CIDR matching
│       │   ├── GeoLocationService.java  # ipinfo.io integration
│       │   ├── DeviceFingerprintService.java  # UA parsing
│       │   ├── OtpService.java          # OTP generation + Redis storage
│       │   └── EmailService.java        # OTP + alert email delivery
│       ├── 📂 model/
│       │   ├── User.java                # users table entity
│       │   ├── LoginAttempt.java        # login_attempts table entity
│       │   ├── BlockedIp.java           # blocked_ips table entity
│       │   ├── KnownDevice.java         # known_devices table entity
│       │   └── AdminConfig.java         # admin_config table entity
│       ├── 📂 repository/               # Spring Data JPA interfaces
│       ├── 📂 dto/                      # Request/Response objects
│       ├── 📂 filter/                   # LoginMetadataFilter
│       └── 📂 util/                     # HaversineUtil, JwtUtil
│
├── 📂 frontend/                         # React + Vite Application
│   ├── package.json
│   ├── vite.config.js                   # Proxy /api → :8080
│   ├── index.html
│   └── src/
│       ├── main.jsx                     # Entry point
│       ├── App.jsx                      # Router config
│       ├── index.css                    # Global design system (686 lines)
│       ├── admin.css                    # 🎨 SOC dark theme (860 lines)
│       ├── 📂 pages/
│       │   ├── Login.jsx                # Login form + risk scanner animation
│       │   ├── Dashboard.jsx            # Post-login user dashboard
│       │   ├── OtpVerification.jsx      # 6-digit OTP input with countdown
│       │   ├── Blocked.jsx              # IP blocked screen with timer
│       │   └── AdminDashboard.jsx       # 🛡️ Admin SOC command center
│       └── 📂 components/admin/
│           ├── StatsBar.jsx             # 4 metric cards
│           ├── ThreatMap.jsx            # Interactive world map
│           ├── IncidentLog.jsx          # Filterable/sortable log table
│           └── RuleConfig.jsx           # Live rule configuration panel
│
├── 📂 scripts/
│   └── brute_force_test.sh              # Automated attack simulator
│
└── DEMO_GUIDE.md                        # Step-by-step demo walkthrough
```

---

## 🎨 Design System

The admin dashboard uses a **Security Operations Center** aesthetic:

| Element | Value |
|:--------|:------|
| **Background** | `#080d1a` — Deep navy black |
| **Card Surface** | `#0c1527` with `#1e2d4a` borders |
| **Primary Accent** | `#ef4444` — Red (danger / CTAs) |
| **Allow (Green)** | `#22c55e` |
| **MFA (Yellow)** | `#f59e0b` |
| **Block (Red)** | `#ef4444` |
| **Heading Font** | Inter (600–800 weight) |
| **Data Font** | JetBrains Mono (monospace) |
| **Animations** | Live pulse, marker pop, stat throb, toggle slide |

---

## 👥 Team

**Team G-13** — Built for Hackathon Demonstration

---

<p align="center">
  <img src="https://img.shields.io/badge/STATUS-PRODUCTION_READY-22c55e?style=for-the-badge&labelColor=0a0f1e" />
</p>

<p align="center">
  <sub>Built with ❤️ and ☕ by Team G-13</sub>
</p>
