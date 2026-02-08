
# Microservices Exam – Spring Boot / OpenFeign / Eureka / Config / Gateway / Docker

Ce dépôt contient 3 services métiers (products, customers, orders) et 3 services techniques (discovery, config, gateway).

## Stack
- Spring Boot 3.2.6, Spring Cloud 2023.0.3
- Eureka Discovery, Spring Cloud Config (profil `native`), Spring Cloud Gateway
- OpenFeign (communication inter-services)
- H2 en mémoire (données démo via `data.sql`)
- Docker & docker-compose

## Lancer en local (Docker)
```bash
docker-compose up --build
```
Endpoints utiles :
- Eureka : http://localhost:8761
- Gateway : http://localhost:8080

Exemples d'appels via Gateway :
```bash
# Créer un produit
curl -X POST http://localhost:8080/products-service/api/products   -H "Content-Type: application/json"   -d '{"name":"Tablet","price":350}'

# Créer un client
curl -X POST http://localhost:8080/customers-service/api/customers   -H "Content-Type: application/json"   -d '{"name":"Alice","email":"alice@example.com"}'

# Créer une commande (Feign appelle products & customers)
curl -X POST http://localhost:8080/orders-service/api/orders   -H "Content-Type: application/json"   -d '{"productId":1,"customerId":1,"quantity":2}'
```

## Arborescence
```
microapp/
  discovery-server/
  config-server/
  api-gateway/
  products-service/
  customers-service/
  orders-service/
  config-repo/
  docker-compose.yml
```

> Package Java par défaut : `com.seyid.microapp`
