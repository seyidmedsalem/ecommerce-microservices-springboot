# E-commerce en microservices – Spring Boot, OpenFeign, Eureka, Config, Gateway, Docker

Boutique en ligne découpée en 3 services métiers (produits, clients, commandes) et 3 services techniques
(découverte, configuration, passerelle).

## Architecture

```mermaid
flowchart LR
  Client --> GW[api-gateway :8080]
  GW --> P[products-service]
  GW --> C[customers-service]
  GW --> O[orders-service]
  O -- "Feign : vérifie le client" --> C
  O -- "Feign : réserve / rend le stock" --> P
```

Tous les services s'enregistrent dans Eureka (`discovery-server`, 8761) et lisent leur configuration dans
`config-server` (8888), qui sert le dossier `config-repo/`.

## Stack
- Java 17, Spring Boot 3.2.6, Spring Cloud 2023.0.3
- Eureka, Spring Cloud Config (profil `native`), Spring Cloud Gateway, OpenFeign
- H2 en mémoire, une base par service (données de démo recréées à chaque démarrage)
- Swagger (springdoc), JUnit 5, GitHub Actions, Docker Compose

## Lancer avec Docker
```bash
docker compose up --build
```

## Lancer sans Docker
Prérequis : JDK 17 et Maven 3.9+. Une commande par terminal, depuis la racine :
```bash
mvn -f discovery-server/pom.xml spring-boot:run
mvn -f config-server/pom.xml spring-boot:run
mvn -f products-service/pom.xml spring-boot:run
mvn -f customers-service/pom.xml spring-boot:run
mvn -f orders-service/pom.xml spring-boot:run
mvn -f api-gateway/pom.xml spring-boot:run
```

## Liens utiles
- Swagger des trois services : http://localhost:8080/swagger-ui.html
- Eureka : http://localhost:8761

## API (via la gateway, http://localhost:8080)

| Méthode | Route | Rôle |
|---|---|---|
| `GET` | `/products-service/api/products?q=lap&category=Informatique` | Rechercher des produits |
| `POST` `PUT` `DELETE` | `/products-service/api/products[/{id}]` | Gérer le catalogue et le stock |
| `GET` `POST` `PUT` `DELETE` | `/customers-service/api/customers[/{id}]` | Gérer les clients (e-mail unique) |
| `POST` | `/orders-service/api/orders` | Passer une commande de un ou plusieurs produits |
| `GET` | `/orders-service/api/orders?customerId=1&status=PAID` | Filtrer les commandes |
| `PATCH` | `/orders-service/api/orders/{id}/status` | Faire avancer ou annuler une commande |

```bash
curl -X POST http://localhost:8080/products-service/api/products -H "Content-Type: application/json" \
  -d '{"name":"Tablet","category":"Informatique","price":350,"stock":8}'

curl -X POST http://localhost:8080/orders-service/api/orders -H "Content-Type: application/json" \
  -d '{"customerId":1,"items":[{"productId":1,"quantity":2},{"productId":2,"quantity":1}]}'

curl -X PATCH http://localhost:8080/orders-service/api/orders/1/status -H "Content-Type: application/json" \
  -d '{"status":"PAID"}'
```

## Règles métier
- **Stock** : une commande réserve tous ses produits ou aucun. Le décrément est atomique, donc pas de survente.
- **Prix** : le nom et le prix sont figés dans la commande au moment de l'achat.
- **Statuts** : `CREATED → PAID → SHIPPED → DELIVERED`. L'annulation (`CANCELLED`) est possible avant
  l'expédition et rend le stock. `PAID` est un simple statut : aucun paiement réel n'est effectué.
- **Erreurs** au format `application/problem+json` : `400` données invalides ou référence inconnue,
  `404` introuvable, `409` stock insuffisant, transition interdite ou e-mail déjà utilisé, `503` service injoignable.
- Les routes `/internal/**` ne sont pas exposées par la gateway.

## Tests
```bash
mvn verify
```

## Configuration

| Variable | Défaut |
|---|---|
| `EUREKA_URL` | `http://localhost:8761/eureka` |
| `CONFIG_SERVER_URL` | `http://localhost:8888` |
| `CONFIG_REPO` | `file:../config-repo` |

## Limites connues
- Pas d'authentification.
- Si `orders-service` perd la réponse d'une réservation (coupure réseau), le stock réservé n'est pas rendu automatiquement.
