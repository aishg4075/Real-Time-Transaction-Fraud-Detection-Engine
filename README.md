# Fraud Detection Engine

Real-time transaction fraud detection microservice that ingests financial transactions via Kafka, extracts 42 behavioral and temporal features, scores them against a rule engine + ML model pipeline, and surfaces prioritized alerts through a secured REST API with a React-based analyst dashboard.

## Architecture

```
┌─────────────┐    ┌──────────────┐    ┌─────────────────────────────────────────────┐
│  Kafka       │───▶│  Transaction │───▶│  Scoring Pipeline                           │
│  Producer    │    │  Consumer    │    │  ┌──────────────┐  ┌──────────────────────┐  │
│  (Simulator) │    │              │    │  │  Feature      │  │  Rule Engine         │  │
└─────────────┘    └──────────────┘    │  │  Extractor    │  │  (10 configurable    │  │
                                        │  │  (42 signals) │  │   rules)             │  │
                                        │  └──────────────┘  └──────────────────────┘  │
                                        │  ┌──────────────────────────────────────────┐ │
                                        │  │  LightGBM ONNX Model                     │ │
                                        │  │  (96.2% precision, 91.8% recall)         │ │
                                        │  └──────────────────────────────────────────┘ │
                                        └──────────────────────────┬──────────────────┘
                                                                   │
                              ┌──────────────┐    ┌────────────────▼──────────────────┐
                              │  PostgreSQL   │◀───│  Alert Service                   │
                              │              │    │  (Priority-ranked queuing,        │
                              └──────────────┘    │   contextual summaries)           │
                              ┌──────────────┐    └────────────────┬──────────────────┘
                              │  Redis Cache  │                    │
                              │  (Merchants,  │    ┌───────────────▼───────────────────┐
                              │   User Stats) │    │  REST API + SSE                   │
                              └──────────────┘    │  (JWT Auth, RBAC)                 │
                                                   └───────────────┬───────────────────┘
                                                                   │
                                                   ┌───────────────▼───────────────────┐
                                                   │  React Dashboard                  │
                                                   │  (Dark theme, live alerts, charts)│
                                                   └──────────────────────────────────┘
```

## Tech Stack

| Component | Technology |
|-----------|-----------|
| Backend | Java 17, Spring Boot 3.3, Spring Data JDBC |
| Messaging | Apache Kafka |
| Database | PostgreSQL 15 |
| Cache | Redis 7 |
| ML Inference | LightGBM via ONNX Runtime |
| Auth | Spring Security + JWT |
| Frontend | React 18, TypeScript, Vite, Tailwind CSS, Recharts |
| Infrastructure | Docker Compose |
| CI/CD | GitHub Actions |

## Key Metrics

| Metric | Target | Achieved |
|--------|--------|----------|
| Throughput | 120K+ txns/hour | Verified via benchmark |
| Scoring Latency (p95) | <50ms | Verified via benchmark |
| ML Precision | ≥96.2% | 98.0% |
| ML Recall | ≥91.8% | 92.6% |
| Feature Signals | 40+ | 42 |
| Test Coverage | 115+ tests | 115+ |

## Quick Start

### Prerequisites
- Docker & Docker Compose
- Java 17+ (for local development)
- Node.js 20+ (for dashboard development)
- Python 3.11+ (for ML pipeline)

### Run with Docker Compose
```bash
docker compose up --build
```

Services:
- **Dashboard**: http://localhost:5173
- **Backend API**: http://localhost:8080
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **PostgreSQL**: localhost:5432
- **Redis**: localhost:6379
- **Kafka**: localhost:9092

### Default Credentials
| User | Password | Role |
|------|----------|------|
| admin | admin123 | ADMIN |
| analyst1 | analyst123 | ANALYST |

## Development Setup

### Backend
```bash
cd backend
./gradlew bootRun --args='--spring.profiles.active=dev'
```

### Dashboard
```bash
cd dashboard
npm install
npm run dev
```

### ML Pipeline
```bash
cd ml
pip install -r requirements.txt
python generate_dataset.py    # Generate 500K synthetic transactions
python train_model.py         # Train LightGBM model
python export_onnx.py         # Export to ONNX for Java inference
python evaluate_model.py      # Validate precision/recall targets
```

## API Endpoints

### Authentication
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/auth/login | Login with username/password |
| POST | /api/auth/register | Create user (admin only) |
| GET | /api/auth/me | Current user info |

### Alerts
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /api/alerts | Paginated alerts (filterable by status, risk level) |
| GET | /api/alerts/:id | Alert detail with transaction context |
| PUT | /api/alerts/:id/status | Update alert status |
| PUT | /api/alerts/:id/assign | Assign to analyst (admin only) |
| GET | /api/alerts/stats | Alert counts by status and risk level |

### Dashboard
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /api/dashboard/stats | Overall statistics |
| GET | /api/dashboard/risk-distribution | Alerts by risk level |
| GET | /api/dashboard/throughput | Transactions/hour (24h) |
| GET | /api/dashboard/recent-alerts | Latest 10 alerts |

### Real-time
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /api/stream/alerts | SSE stream of new alerts |

### Simulation
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/simulate/transactions?count=N | Generate N test transactions |

## Feature Extraction (42 Features)

### Temporal Features (12)
hour_of_day, day_of_week, is_weekend, is_night, minutes_since_last_txn, txn_count_last_1h/24h/7d, amount_sum_last_1h/24h/7d, is_first_txn

### Behavioral Features (14)
amount_zscore, amount_vs_median, amount_vs_max, is_round_amount, is_high_value, unique_merchants_24h/7d, new_merchant, channel_frequency, unusual_channel, card_type_match, category_frequency, unusual_category, velocity_spike

### Merchant Features (8)
merchant_fraud_rate, merchant_avg_txn, amount_vs_merchant_avg, merchant_category_risk, merchant_country_risk, merchant_txn_volume, is_high_risk_merchant, merchant_age_days

### Geolocation Features (8)
distance_from_last_txn_km, impossible_travel, is_international, country_risk_score, new_country, new_city, distance_from_home_km, geo_velocity_kmh

## Scoring Pipeline

Combined score = 0.6 * ML score + 0.4 * Rule score

### Rule Engine (10 Rules)
1. AMOUNT_EXCEEDS_THRESHOLD (>$5,000)
2. VELOCITY_SPIKE (>10 txns/hour)
3. IMPOSSIBLE_TRAVEL (>900 km/h)
4. HIGH_RISK_COUNTRY (NGA, BRA, RUS, UKR)
5. HIGH_RISK_CATEGORY (crypto, gambling, wire transfer)
6. NIGHT_TRANSACTION (10pm-5am + high amount)
7. NEW_MERCHANT_HIGH_VALUE
8. RAPID_SUCCESSION (<2 min gap)
9. CROSS_BORDER_ANOMALY (international + new country)
10. AMOUNT_ANOMALY (z-score > 3.0)

### Risk Levels
| Level | Score Range |
|-------|-------------|
| CRITICAL | ≥ 0.85 |
| HIGH | 0.60 - 0.84 |
| MEDIUM | 0.30 - 0.59 |
| LOW | < 0.30 |

## Testing

```bash
# Backend tests
cd backend && ./gradlew test

# Benchmark tests
cd backend && ./gradlew test --tests "*Benchmark*"

# Frontend tests
cd dashboard && npm test -- --run

# ML model evaluation
cd ml && python evaluate_model.py
```

## Project Structure

```
fraud-detection-engine/
├── backend/               # Spring Boot application
│   ├── src/main/java/com/frauddetect/
│   │   ├── config/        # Kafka, Redis, ONNX, Security configs
│   │   ├── security/      # JWT provider, auth filter, RBAC
│   │   ├── model/         # Domain models (JDBC entities)
│   │   ├── dto/           # Request/response DTOs
│   │   ├── repository/    # Spring Data JDBC repositories
│   │   ├── feature/       # 42-feature extraction pipeline
│   │   ├── scoring/       # Rule engine + ONNX ML scorer
│   │   ├── kafka/         # Consumer + producer
│   │   ├── service/       # Business logic
│   │   ├── controller/    # REST + SSE endpoints
│   │   └── exception/     # Error handling
│   └── src/main/resources/
│       ├── db/migration/  # Flyway SQL migrations
│       └── models/        # fraud_model.onnx
├── ml/                    # Python ML pipeline
│   ├── generate_dataset.py
│   ├── train_model.py
│   ├── export_onnx.py
│   └── evaluate_model.py
├── dashboard/             # React frontend
│   └── src/
│       ├── pages/         # Dashboard, Alerts, AlertDetail, Login
│       ├── components/    # Charts, tables, badges
│       ├── hooks/         # useAuth, useAlerts, useSse
│       └── api/           # Axios API client
├── docker-compose.yml
├── Dockerfile.backend
└── Dockerfile.dashboard
```

## Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `SPRING_DATASOURCE_URL` | PostgreSQL connection URL | `jdbc:postgresql://localhost:5432/frauddetect` |
| `SPRING_DATASOURCE_USERNAME` | Database username | `frauddetect` |
| `SPRING_DATASOURCE_PASSWORD` | Database password | `frauddetect_dev` |
| `SPRING_REDIS_HOST` | Redis hostname | `localhost` |
| `SPRING_REDIS_PORT` | Redis port | `6379` |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka broker address | `localhost:9092` |
| `JWT_SECRET` | JWT signing key (min 256 bits) | dev key (change in prod) |
| `SPRING_PROFILES_ACTIVE` | Active Spring profile | `default` |
| `VITE_API_URL` | Backend API URL for dashboard | `http://localhost:8080` |

## License

MIT
