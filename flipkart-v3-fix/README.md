# 🛒 Flipkart Platform

A Dockerized Spring Boot microservices demo platform for learning service discovery, Kafka SAGA flows, observability, and environment-driven deployment.

---

## 📐 Architecture Overview

```
                           ┌─────────────────────────────────────┐
Internet ──────────────────│         API Gateway :8080           │
                           │  (JWT Auth, Rate Limiting, Routing) │
                           └──────────────┬──────────────────────┘
                                          │
         ┌────────────────────────────────┼────────────────────────────────┐
         │                               │                                │
   ┌─────▼──────┐  ┌───────────┐  ┌─────▼──────┐  ┌──────────┐  ┌──────▼──────┐
   │ user-svc   │  │product-svc│  │ order-svc  │  │payment   │  │ cart-svc    │
   │  :8081     │  │  :8082    │  │  :8083     │  │  :8084   │  │  :8086      │
   └────────────┘  └───────────┘  └─────┬──────┘  └────┬─────┘  └─────────────┘
         │                              │               │
         │                    ┌─────────▼───────────────▼──────────────────────┐
         │                    │              Apache Kafka                       │
         │                    │  (SAGA Choreography - Order→Inventory→Payment)  │
         │                    └────────────────────────────────────────────────┘
         │                                          │
   ┌─────▼──────┐  ┌────────────┐  ┌──────────────┐│
   │inventory   │  │notification│  │ review-svc   ││
   │  :8087     │  │  :8085     │  │  :8088       ││
   └────────────┘  └────────────┘  └──────────────┘│
                                                    │
   ┌─────────────────────────────────────────────────┘
   │ Infrastructure
   │   PostgreSQL (8 databases)  Redis  Elasticsearch  Kibana
   │   Zipkin  Prometheus  Grafana  Eureka  Config Server
   └──────────────────────────────────────────────────────────────
```

---

## 🗃️ Database Mapping

| Service              | Database                    | Port |
|---------------------|----------------------------|------|
| user-service         | `flipkart_users_db`        | 8081 |
| product-service      | `flipkart_products_db`     | 8082 |
| order-service        | `flipkart_orders_db`       | 8083 |
| payment-service      | `flipkart_payments_db`     | 8084 |
| notification-service | `flipkart_notifications_db`| 8085 |
| cart-service         | `flipkart_cart_db`         | 8086 |
| inventory-service    | `flipkart_inventory_db`    | 8087 |
| review-service       | `flipkart_reviews_db`      | 8088 |

---

## 🔄 SAGA Choreography Flow

```
1. User places order  →  order-service creates order (PENDING)
                         └─ Publishes: flipkart.order.created

2. inventory-service listens
   ├─ Stock available   → Reserves stock
   │                     └─ Publishes: flipkart.inventory.reserved (status=RESERVED)
   └─ Stock unavailable → Publishes: flipkart.inventory.reserved (status=FAILED)

3. order-service listens to inventory.reserved
   ├─ RESERVED → Updates order to CONFIRMED
   │             └─ Publishes: flipkart.payment.initiated
   └─ FAILED   → Updates order to CANCELLED (compensation)

4. payment-service listens to payment.initiated
   ├─ SUCCESS → Updates payment to SUCCESS
   │            └─ Publishes: flipkart.payment.processed (status=SUCCESS)
   └─ FAILED  → Publishes: flipkart.payment.processed (status=FAILED)

5. order-service listens to payment.processed
   ├─ SUCCESS → Updates order to PROCESSING
   │            └─ Publishes: flipkart.notification.email (PAYMENT_SUCCESS)
   └─ FAILED  → Updates order to PAYMENT_FAILED
                └─ Publishes: flipkart.inventory.release (compensation)
                └─ Publishes: flipkart.notification.email (PAYMENT_FAILED)
```

---

## 🚀 Quick Start

### Option 1: Docker Compose (Recommended for Development)

```bash
# Clone the repo
git clone https://github.com/your-org/flipkart-platform.git
cd flipkart-platform

# Set environment variables
cp .env.example .env
# Edit .env with your real secrets. AWS keys are optional; without them product images fall back to placeholder URLs.

# Start entire stack
docker compose up -d --build

# Wait ~2 minutes for all services to be healthy
docker-compose ps

# Check Eureka dashboard
open http://localhost:8761

# Check API Gateway
curl http://localhost:8080/actuator/health

# Check Kibana
open http://localhost:5601

# Check Zipkin traces
open http://localhost:9411

# Check Grafana
open http://localhost:3000  # admin/flipkart2024

# Check Kafka UI
open http://localhost:8090
```

### Option 2: Kubernetes

```bash
# For a local cluster using locally loaded images
kubectl apply -k k8s/overlays/local

# For a real deployment after pushing images to a registry
kubectl apply -k k8s/overlays/prod

# Check status
kubectl get pods -n flipkart
kubectl get svc -n flipkart
```

See `k8s/DEPLOYMENT.md` for the image build/push flow and secret updates.

---

## 📡 API Reference

### Authentication APIs (api-gateway → user-service)
| Method | Endpoint                      | Description           |
|--------|-------------------------------|----------------------|
| POST   | /api/v1/auth/register         | Register new user    |
| POST   | /api/v1/auth/login            | Login, get JWT       |
| POST   | /api/v1/auth/refresh          | Refresh access token |
| POST   | /api/v1/auth/logout           | Logout               |
| POST   | /api/v1/auth/forgot-password  | Send reset email     |
| POST   | /api/v1/auth/reset-password   | Reset password       |
| GET    | /api/v1/auth/verify-email     | Verify email         |
| POST   | /api/v1/auth/send-otp         | Send phone OTP       |
| POST   | /api/v1/auth/verify-otp       | Verify phone OTP     |

### Product APIs
| Method | Endpoint                              | Description              |
|--------|---------------------------------------|-------------------------|
| GET    | /api/v1/products                      | Get all products         |
| GET    | /api/v1/products/{id}                 | Get product by ID        |
| GET    | /api/v1/products/slug/{slug}          | Get product by slug      |
| GET    | /api/v1/search/products?q=keyword     | Full-text search         |
| GET    | /api/v1/products/filter               | Filter by category/price |
| GET    | /api/v1/products/featured             | Featured products        |
| POST   | /api/v1/admin/products                | Create product (SELLER)  |
| POST   | /api/v1/admin/products/{id}/images    | Upload S3 images         |

### Order APIs
| Method | Endpoint                          | Description               |
|--------|-----------------------------------|--------------------------|
| POST   | /api/v1/orders                    | Place order (SAGA start) |
| GET    | /api/v1/orders                    | My orders                |
| GET    | /api/v1/orders/{id}               | Order details            |
| POST   | /api/v1/orders/{id}/cancel        | Cancel order             |
| POST   | /api/v1/orders/{id}/items/{id}/return | Return item          |

### Payment APIs
| Method | Endpoint                      | Description           |
|--------|-------------------------------|----------------------|
| POST   | /api/v1/payments/verify       | Verify mock payment result |
| GET    | /api/v1/payments/order/{id}   | Payment by order      |
| GET    | /api/v1/payments/my           | My payment history    |
| POST   | /api/v1/payments/{id}/refund  | Initiate refund       |
| POST   | /api/v1/payments/create       | Create mock payment order |

---

## 🔧 Kafka Topics

| Topic                         | Producer         | Consumer            | Purpose                 |
|-------------------------------|-----------------|---------------------|------------------------|
| flipkart.order.created        | order-svc       | inventory-svc       | SAGA Step 1            |
| flipkart.inventory.reserved   | inventory-svc   | order-svc           | SAGA Step 2            |
| flipkart.payment.initiated    | order-svc       | payment-svc         | SAGA Step 3            |
| flipkart.payment.processed    | payment-svc     | order-svc, inventory-svc | SAGA Step 4      |
| flipkart.inventory.release    | order-svc       | inventory-svc       | SAGA Compensation      |
| flipkart.notification.email   | all services    | notification-svc    | Email notifications    |
| flipkart.notification.sms     | all services    | notification-svc    | SMS notifications      |
| flipkart.review.created       | review-svc      | notification-svc    | New review alert       |
| flipkart.review.approved      | review-svc      | product-svc         | Update product rating  |

---

## 🏗️ Tech Stack

| Technology       | Purpose                                  | Version    |
|-----------------|------------------------------------------|-----------|
| Spring Boot      | Core framework                           | 3.2.5     |
| Spring Cloud     | Service discovery, config, gateway       | 2023.0.1  |
| Apache Kafka     | Event streaming, SAGA choreography       | 3.7       |
| Zookeeper        | Kafka coordination                       | 3.7       |
| PostgreSQL       | Primary databases (8 separate DBs)       | 16        |
| Redis            | Caching, session, rate limiting          | 7.2       |
| Elasticsearch    | Log storage, full-text search            | 8.13      |
| Kibana           | Log visualization dashboard              | 8.13      |
| Logstash         | Log aggregation and transformation       | 8.13      |
| Filebeat         | Log shipping agent                       | 8.13      |
| Zipkin           | Distributed tracing                      | Latest    |
| Micrometer       | Metrics collection                       | 1.12      |
| Prometheus       | Metrics storage                          | 2.50      |
| Grafana          | Metrics visualization                    | 10.4      |
| AWS S3           | Product image storage                    | SDK 2.25  |
| JWT (jjwt)       | Authentication tokens                    | 0.12.5    |
| Docker           | Containerization                         | 24+       |
| Kubernetes       | Container orchestration                  | 1.28+     |
| Mock Payment Flow| Demo payment integration                 | In repo   |
| Swagger/OpenAPI  | API documentation                        | 2.5.0     |
| MapStruct        | Object mapping                           | 1.5.5     |

---

## 📊 Monitoring Dashboards

- **Kibana**: http://localhost:5601 — All service logs with traceId/spanId
- **Zipkin**: http://localhost:9411 — Distributed traces across services
- **Grafana**: http://localhost:3000 — JVM metrics, request rates, error rates
- **Prometheus**: http://localhost:9090 — Raw metrics
- **Eureka**: http://localhost:8761 — Service registry
- **Kafka UI**: http://localhost:8090 — Topic and consumer group monitoring
- **Swagger UI**: http://localhost:{port}/swagger-ui.html — Each service

---

## 🗝️ Environment Variables Reference

| Variable               | Description                        | Default                |
|-----------------------|-----------------------------------|------------------------|
| DB_HOST               | PostgreSQL host                   | localhost              |
| DB_USER               | PostgreSQL user                   | postgres               |
| DB_PASSWORD           | PostgreSQL password               | required               |
| REDIS_HOST            | Redis host                        | localhost              |
| REDIS_PORT            | Redis port                        | 6379                   |
| REDIS_PASSWORD        | Redis password                    | required               |
| KAFKA_SERVERS         | Kafka bootstrap servers           | localhost:9092         |
| EUREKA_URI            | Eureka server URL                 | http://localhost:8761/eureka |
| JWT_SECRET            | JWT signing secret (256-bit)      | (required)             |
| ZIPKIN_URL            | Zipkin tracing endpoint           | http://localhost:9411/api/v2/spans |
| S3_BUCKET             | AWS S3 bucket for product images  | flipkart-product-images|
| AWS_REGION            | AWS region                        | ap-south-1             |
| AWS_ACCESS_KEY        | AWS access key                    | optional               |
| AWS_SECRET_KEY        | AWS secret key                    | optional               |
| MAIL_HOST             | SMTP host                         | smtp.gmail.com         |
| MAIL_USERNAME         | SMTP username                     | (required)             |
| MAIL_PASSWORD         | SMTP password                     | (required)             |
