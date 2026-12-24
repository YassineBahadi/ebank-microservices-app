# E-Bank — Microservices bancaires, demandes de crédit & assistant IA (Telegram / MCP)

## 1. Présentation

**E-Bank** est une application bancaire construite sur une **architecture microservices** (Spring Boot), avec un frontend **Angular**, une sécurité **Keycloak / OAuth 2.0**, des échanges asynchrones **Apache Kafka** et un **assistant conversationnel IA** (Spring AI + MCP) accessible depuis **Telegram** et **Discord**.

Ce dépôt couvre le projet complémentaire du Pr. Mohamed YOUSSFI : un **parcours sécurisé de demande de crédit**, du dépôt par le client jusqu'à la décision du conseiller, avec **deux modes de dépôt** :

- **Depuis Angular** : le client connecté saisit montant et durée, confirme, et reçoit la référence de sa demande.
- **Depuis Telegram via MCP** : le client associe son compte Telegram à son identité E-Bank (login Keycloak), le chatbot recueille montant et durée, récapitule, attend une **confirmation explicite**, puis appelle un **outil MCP** qui transmet la demande au microservice de crédit.

Les deux canaux passent par **le même microservice**, qui rattache chaque demande à l'identité vérifiée du client.

---

## 2. Objectifs du projet

- Microservices Spring Boot indépendants (clients, comptes, crédit, notifications, bot).
- Découverte de services (Eureka) et point d'entrée unique (Spring Cloud Gateway).
- Communication inter-services (OpenFeign) avec circuit breaker.
- **Microservice de demandes de crédit** avec sa propre base de données.
- **Événements Kafka** : publication à la création et à la décision, après enregistrement en base, avec la référence comme clé.
- **Microservice de notifications** idempotent (un seul enregistrement par événement).
- **Sécurité Keycloak / OIDC** côté Angular, **OAuth 2.0 + Spring Security** côté API, droits appliqués côté serveur.
- **Tableau de bord conseiller** (en attente / acceptées / refusées, délai moyen, filtre par période).
- Assistant IA avec Spring AI et outils MCP, accessible via REST, Discord et Telegram.

---

## 3. Architecture

### 3.1 Schéma d'architecture

```mermaid
flowchart TB
    Client[Client]
    Advisor[Conseiller]
    Angular[Frontend Angular<br/>:4200]
    Telegram[Client Telegram]
    Discord[Client Discord]
    KC[Keycloak<br/>:8080 - realm ebank]
    Gateway[Spring Cloud Gateway<br/>:9999]
    Eureka[Eureka<br/>:8761]

    Customer[Customer Service<br/>:8056]
    EBank[eBank Service<br/>:8057]
    Credit[Credit Service<br/>:8059]
    Notif[Notification Service<br/>:8060]
    Bot[eBank Bot<br/>:8058<br/>Spring AI + MCP client]
    LLM[LLM<br/>OpenAI / Groq]
    Kafka[(Apache Kafka<br/>:9092)]
    DBC[(DB crédit)]
    DBN[(DB notifications)]

    Client --> Angular
    Advisor --> Angular
    Angular -- "OIDC (code + PKCE)" --> KC
    Angular -- "JWT Bearer" --> Gateway
    Gateway --> Customer
    Gateway --> EBank
    Gateway --> Credit
    Gateway --> Notif

    Telegram --> Bot
    Discord --> Bot
    Bot -- "/login (OIDC)" --> KC
    Bot --> LLM
    Bot -- "Outil MCP : submitCreditRequest<br/>(après confirmation explicite)" --> Credit
    Bot -- "MCP" --> Customer
    Bot -- "MCP" --> EBank

    Credit --> DBC
    Credit -- "credit-request-created<br/>credit-request-decided<br/>(clé = référence)" --> Kafka
    Kafka -- "credit-request-decided" --> Notif
    Notif --> DBN

    Credit -. valide le JWT .-> KC
    Notif -. valide le JWT .-> KC
    Customer -. enregistrement .-> Eureka
    EBank -. enregistrement .-> Eureka
    Credit -. enregistrement .-> Eureka
    Notif -. enregistrement .-> Eureka
    Bot -. enregistrement .-> Eureka
    Gateway -. découverte .-> Eureka
```


### 3.2 Les deux parcours de dépôt

| Étape | Parcours Angular | Parcours Telegram (MCP) |
|---|---|---|
| Authentification | Login Keycloak (OIDC) dans Angular | `/login` : lien Keycloak → callback `localhost:8058/auth/callback` → compte Telegram associé |
| Saisie | Formulaire montant + durée | Dialogue avec le chatbot |
| Confirmation | Bouton « Soumettre ma demande » | Réponse explicite « Oui » après récapitulatif |
| Appel | `POST /credit-requests` via la Gateway (JWT) | Outil MCP → `POST /credit-requests` (identité Keycloak associée) |
| Résultat | Référence affichée + historique | Référence renvoyée dans le chat |
| Annulation | — | « Non » ou échange interrompu → **aucune demande créée** |

### 3.3 Composants principaux

| Composant | Port | Responsabilité |
|---|---|---|
| Customer Service | 8056 | Gestion des clients (+ outils MCP) |
| eBank Service | 8057 | Gestion des comptes bancaires (+ outils MCP) |
| eBank Bot | 8058 | Assistant IA, endpoint de chat, Discord, Telegram, client MCP |
| **Credit Service** | **8059** | **Demandes de crédit, décisions, statistiques, publication Kafka** |
| **Notification Service** | **8060** | **Consommation des événements de décision et notifications client** |
| Eureka Discovery Server | 8761 | Enregistrement et découverte des services |
| Spring Cloud Gateway | 9999 | Point d'entrée centralisé des API |
| **Keycloak** | **8080** | **Identité, rôles `CLIENT` / `ADVISOR`, OIDC** |
| **Apache Kafka** | **9092** | **Bus d'événements** |
| Frontend Angular | 4200 | Espace client + tableau de bord conseiller |

---

## 4. Stack technique

**Backend** : Java, Spring Boot, Spring Web, Spring Data JPA, Spring Cloud (Eureka, Gateway, OpenFeign, Circuit Breaker), **Spring Security (OAuth2 Resource Server)**, **Spring Kafka**.
**Frontend** : Angular (Keycloak / OIDC).
**Sécurité** : Keycloak, OpenID Connect, OAuth 2.0 (JWT).
**Messagerie** : Apache Kafka 4.1.1 (mode KRaft).
**IA / chatbot** : Spring AI, OpenAI GPT-4o / Groq, Model Context Protocol (MCP), Spring AI ChatMemory, Telegram, Discord.
**Outils** : Maven, Docker, Git, IntelliJ IDEA, Postman.

---

## 5. Les microservices

### 5.1 Customer Service (8056)

Outils MCP : `getAllCustomers`, `findCustomerById(Long)`, `saveCustomer(Customer)` — endpoint MCP `http://localhost:8056/mcp`.

| Méthode | Route | Description |
|---|---|---|
| GET | `/customers` | Liste des clients |
| POST | `/customers` | Création d'un client |
| GET | `/customers/{id}` | Détail d'un client |

![Swagger — Customer Service](images/01-swagger-customer-service.png)

*Documentation OpenAPI du Customer Service.*

Accès via la Gateway : `http://localhost:9999/CUSTOMER-SERVICE/customers`

![Liste des clients via la Gateway](images/02-gateway-customers.png)

### 5.2 eBank Service (8057)

Outils MCP : `getAllAccounts`, `findAccountById(Long)`, `saveAccount(Account)` — endpoint MCP `http://localhost:8057/mcp`.

| Méthode | Route | Description |
|---|---|---|
| GET | `/accounts` | Liste des comptes |
| POST | `/accounts` | Création d'un compte |
| GET | `/accounts/{id}` | Détail d'un compte |

![Swagger — eBank Service](images/08-swagger-ebank-service.png)

Accès via la Gateway : `http://localhost:9999/EBANK-SERVICE/accounts`

![Liste des comptes via la Gateway](images/03-gateway-accounts.png)

### 5.3 Eureka (8761) et Gateway (9999)

Eureka assure l'enregistrement/découverte ; la Gateway route vers `/<NOM-DU-SERVICE>/**` (ex. `/CUSTOMER-SERVICE/**`, `/EBANK-SERVICE/**`, `/CREDIT-SERVICE/**`).

### 5.4 Credit Service (8059)

Microservice Spring Boot avec **sa propre base de données**.

- Une demande enregistrée reçoit une **référence** (UUID) et le statut **`PENDING`** (« En attente »).
- Le conseiller peut **accepter** ou **refuser** (motif obligatoire pour un refus). Une demande traitée **conserve sa décision**.
- Les demandes des deux canaux sont validées par le même service et rattachées à l'identité du client issue du JWT.
- Publication Kafka **après enregistrement en base**, avec la **référence comme clé**.

Exemple de réponse (`201 Created`) :

```json
{
  "id": 1,
  "reference": "03be07a7-7c29-495f-9afb-0944d1f6c454",
  "customerId": 1,
  "amount": 50000.0,
  "duration": 36,
  "status": "PENDING",
  "decisionReason": null,
  "submissionDate": "2026-12-19T15:16:34.7786109",
  "decisionDate": null
}
```

![Création d'une demande via Postman](images/test_creation_creditRequest.png)

![Récupération via la Gateway](images/test_getCreditRequestsViaGateway.png)

> Les routes exactes du Credit Service doivent être consultées dans ses contrôleurs ou dans sa documentation OpenAPI. Ne pas utiliser les chemins indicatifs ci-dessous sans les comparer au code actuel.

| Méthode | Route | Rôle requis |
|---|---|---|
| POST | `/credit-requests` | `CLIENT` |
| GET | `/credit-requests/mine` *(chemin à confirmer dans le contrôleur)* | `CLIENT` |
| GET | `/credit-requests` | `ADVISOR` |
| PUT/POST | `/credit-requests/{id}/decision` *(chemin et méthode à confirmer)* | `ADVISOR` |
| GET | `/credit-requests/stats` *(chemin à confirmer dans le contrôleur)* | `ADVISOR` |

### 5.5 Notification Service (8060)

- Consomme les événements de **décision** (`credit-request-decided`).
- Enregistre une **notification** consultable par le client dans Angular.
- **Idempotence** : chaque événement a un `eventId` unique ; un événement reçu plusieurs fois ne crée qu'**une seule** notification (vérification `event_id` avant insertion).

#### Extension — Journal d'audit Kafka

Le Notification Service héberge également un consommateur d'audit indépendant du consommateur de notifications :

- Groupe Kafka : `credit-audit-service-group` (distinct de `notification-service-group`).
- Topics consommés : `credit-request-created` et `credit-request-decided`.
- Chaque événement est enregistré dans la table H2 `audit_events`, avec sa référence, son `eventId`, son type, son statut et les informations de la demande/décision.
- **Idempotence** : `eventId` est unique ; un rejeu du même événement ne crée pas une deuxième entrée d'audit.
- Consultation réservée au rôle `ADVISOR` : `GET http://localhost:8060/audit/{reference}`.
- Un utilisateur `CLIENT` reçoit `403 Forbidden` sur cette API.

Le consommateur d'audit possède son propre groupe Kafka : il peut donc lire les événements indépendamment du consommateur qui crée les notifications client.

### 5.6 eBank Bot (8058)

- Reçoit les questions en langage naturel (REST, Discord, Telegram).
- Utilise le `ChatClient` Spring AI, un prompt système et la mémoire de conversation.
- Se connecte aux services via **MCP** (clients, comptes, crédit).
- Gère l'association **compte Telegram ↔ identité Keycloak** (`/login`, `/me`, `/logout`).

Connexions MCP :

```
Customer MCP : http://localhost:8056/mcp
eBank MCP    : http://localhost:8057/mcp
Credit MCP   : endpoint MCP du Credit Service (vérifier l'URL configurée dans le bot)
```

---

## 6. Événements Kafka

### 6.1 Topics et événements

| Topic | Publié par | Moment | Clé Kafka | Consommé par |
|---|---|---|---|---|
| `credit-request-created` | Credit Service | Après enregistrement d'une demande (Angular ou Telegram) | référence | Journal d'audit (`credit-audit-service-group`) |
| `credit-request-decided` | Credit Service | Après la décision du conseiller | référence | Notification Service + journal d'audit (`credit-audit-service-group`) |

Exemple de message `CREATED` observé avec `kafka-console-consumer` :

```json
{"eventId":"29d19e22-...","eventType":"CREATED","reference":"108eead1-3f9d-4b91-8d3d-e5d5da4dedb4",
 "customerId":3,"amount":10001.0,"duration":12,"status":"PENDING","decisionReason":null,
 "submissionDate":[2026,12,20,17,0,32,837701000],"decisionDate":null}
```

### 6.2 Configuration Kafka (Docker)

```yaml
services:
  kafka:
    image: apache/kafka:4.1.1
    container_name: ebank-kafka
    ports:
      - "9092:9092"
    environment:
      KAFKA_NODE_ID: 1
      KAFKA_PROCESS_ROLES: broker,controller
      KAFKA_LISTENERS: PLAINTEXT://:9092,CONTROLLER://:9093
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://localhost:9092
      KAFKA_CONTROLLER_LISTENER_NAMES: CONTROLLER
      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT
      KAFKA_CONTROLLER_QUORUM_VOTERS: 1@localhost:9093
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_MIN_ISR: 1
      KAFKA_GROUP_INITIAL_REBALANCE_DELAY_MS: 0
    volumes:
      - kafka_data:/var/lib/kafka/data
    restart: unless-stopped

volumes:
  kafka_data:
```

Démarrage : `docker compose up -d kafka`

Création des topics *(si la création automatique est désactivée)* :

```bash
docker exec -it ebank-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 \
  --create --topic credit-request-created --partitions 1 --replication-factor 1
docker exec -it ebank-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 \
  --create --topic credit-request-decided --partitions 1 --replication-factor 1
```

Lecture des événements :

```bash
docker exec -it ebank-kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic credit-request-created --from-beginning \
  --property print.key=true
```

### 6.3 Configuration du consommateur (Notification Service)

```properties
# Kafka Consumer
spring.kafka.bootstrap-servers=localhost:9092
spring.kafka.consumer.group-id=notification-service-group
spring.kafka.consumer.auto-offset-reset=earliest

spring.kafka.consumer.key-deserializer=org.apache.kafka.common.serialization.StringDeserializer
spring.kafka.consumer.value-deserializer=org.springframework.kafka.support.serializer.JacksonJsonDeserializer

# Type Java attendu pour les messages reçus
spring.kafka.consumer.properties[spring.json.value.default.type]=com.yassine.notificationservice.events.CreditRequestEvent

# Utiliser le type défini ci-dessus plutôt que celui de l'en-tête Kafka
spring.kafka.consumer.properties[spring.json.use.type.headers]=false
spring.kafka.consumer.properties[spring.json.trusted.packages]=com.yassine.notificationservice.events
```

Le `group-id` permet à Kafka de conserver les offsets du consommateur. Au redémarrage, le service reprend à partir du dernier offset validé. `auto-offset-reset=earliest` s'applique lorsqu'aucun offset n'a encore été enregistré pour ce groupe.

> Le producteur du Credit Service utilise la référence comme clé Kafka et publie les événements après validation de la transaction en base. Pour les détails de sérialisation, consulter la configuration Kafka du module `credit-service`.

Le consommateur d'audit utilise le groupe `credit-audit-service-group`, défini directement sur son `@KafkaListener`. Il écoute les deux topics (`credit-request-created` et `credit-request-decided`) indépendamment du groupe `notification-service-group`. Lors de sa première exécution, en l'absence d'offset validé, `auto-offset-reset=earliest` lui permet de relire les événements disponibles.


### 6.4 Preuves

![Dépôt Angular — référence et statut PENDING](images/test_kafka1.png)

![Log « Événement publié dans credit-request-created »](images/test_kafka2.png)

![Message lu dans le topic avec kafka-console-consumer](images/test_kafka3.png)

![Log « Événement publié dans credit-request-decided » après la décision](images/test_notification3.png)

### 6.5 Extension — Journal d'audit : preuves

Consultation de l'historique d'une demande par un conseiller (`ADVISOR`) :

![Historique détaillé d'une demande de crédit](<images/gettingDetailsOfARequest.png>)

Authentification conseiller et accès autorisé au journal :

![Authentification du conseiller pour consulter le journal d'audit](<images/journaleTestingAdviorAuthentication.png>)

Contrôle d'accès : un client ne peut pas consulter le journal d'audit (`403 Forbidden`) :

![Accès au détail d'une demande interdit au client](<images/gettingDetailsOfARequestIsForbiddenForClient.png.png>)

![Authentification client et refus d'accès au journal d'audit](<images/journaleTestingClientAuthentication.png>)

---

## 7. Sécurité avec Keycloak

### 7.1 Configuration

- Realm : `ebank` (Keycloak sur `http://localhost:8080`).
- Client **`ebank-angular`** : OpenID Connect, *Standard flow* (code + PKCE), client public.
    - Root URL / Home URL : `http://localhost:4200`
    - Valid redirect URIs : `http://localhost:4200/*`
    - Valid post logout redirect URIs : `http://localhost:4200/*`
    - Web origins : `http://localhost:4200`
- Client du bot (callback Telegram) : redirection `http://localhost:8058/auth/callback`.
- Rôles realm : **`CLIENT`** et **`ADVISOR`**.

![Création du client Angular — étape 1](images/createClientAngular1.png)
![Création du client Angular — étape 2](images/createClientAngular2.png)
![Création du client Angular — URLs de redirection](images/createClientAngular3.png)
![Redirections Keycloak pour l'eBank Bot](images/ConfigurerLesRedirectionsKeycloakEbankBot.png)
![Rôle CLIENT](images/createRoleClient.png)
![Rôle ADVISOR](images/createRoleAdvisor.png)
![Utilisateur yassine (client)](images/createUserYassine.png)
![Utilisateur imane (client)](images/createUserImane.png)
![Utilisateur conseiller](images/createUserAdvisor.png)

### 7.2 Droits appliqués côté serveur (Spring Security)

| Rôle | Droits |
|---|---|
| `CLIENT` | Déposer une demande ; consulter **uniquement ses propres** demandes et notifications |
| `ADVISOR` | Consulter et traiter toutes les demandes ; accéder au tableau de bord |

Les API sont des *resource servers* OAuth 2.0 qui valident le JWT émis par Keycloak ; l'identité du client est lue dans le token (jamais dans le corps de la requête).

---

## 8. Frontend Angular

- Connexion via Keycloak (OIDC).
- **Espace client** : formulaire de dépôt (montant, durée), référence affichée après confirmation, « Historique de mes demandes », « Mes notifications ».
- **Tableau de bord conseiller** (`/advisor-dashboard`) : compteurs *En attente / Acceptées / Rejetées*, **délai moyen de traitement**, **filtre par période de soumission**, liste de toutes les demandes avec bouton **Traiter** (modale Accepter / Rejeter + motif).

![Authentification client dans Angular](images/test_authenticationYassineUser.png)
![Authentification conseiller](images/test_advisorAuthentication.png)
![Dépôt d'une demande après authentification](images/createCreditRequestAfterAuthentication.png)
![Dépôt d'une demande depuis Angular](images/testAddingCreditRequestViaAngular.png)
![Tableau de bord conseiller (accès avec le rôle conseiller)](images/AccessAdvisorDashboardWithAdvisorRole.png)
![Traitement d'une demande (modale)](images/test_notification2.png)

---

## 9. Assistant IA, MCP et Telegram

### 9.1 Spring AI et MCP

Le bot envoie les prompts au `ChatClient` Spring AI ; le modèle peut appeler les outils MCP exposés par les microservices. L'opération réellement exécutée dépend des outils enregistrés **et des contrôles d'accès des services**.

### 9.2 Association Telegram ↔ identité E-Bank

1. `/start` : le bot présente les commandes (`/login`, `/me`, `/logout`).
2. `/login` : le bot envoie un lien Keycloak (flux *authorization code + PKCE*).
3. Le client s'authentifie sur la page Keycloak, puis est redirigé vers `http://localhost:8058/auth/callback` (« Connexion réussie ! »).
4. `/me` confirme que le compte E-Bank est connecté ; `/logout` déconnecte et efface l'historique de conversation.

![/start](images/testerConnexionTelegramKeycloak1.png)
![/login — lien Keycloak](images/testerConnexionTelegramKeycloak2.png)
![Page de connexion Keycloak](images/testerConnexionTelegramKeycloak3.png)
![Callback — connexion réussie](images/testerConnexionTelegramKeycloak4.png)
![/me et début du dépôt (récapitulatif)](images/testerConnexionTelegramKeycloak5.png)
![Demande enregistrée après confirmation](images/testerConnexionTelegramKeycloak6.png)
![/logout puis accès refusé aux demandes](images/testerConnexionTelegramKeycloak7.png)
![Nouveau dépôt : récapitulatif et confirmation](images/testerConnexionTelegramKeycloak8.png)
![Utilisateur non connecté : /login requis](images/testerConnexionTelegramKeycloak9.png)

### 9.3 Dépôt d'une demande via Telegram

Le chatbot recueille montant et durée, **récapitule**, puis attend une confirmation explicite (« Oui »). Seulement alors, l'outil MCP transmet la demande au Credit Service et la référence est renvoyée au client. Une réponse « Non » ou un échange interrompu **ne crée aucune demande**.

![Dépôt Telegram — récapitulatif, confirmation, référence](images/test_creation_creditRequestWithTelegram.png)
![Demande enregistrée après confirmation](images/creditRequestEnregistreeApresConfirmation.png)
![Aucune demande enregistrée sans confirmation](images/creditRequestPasEnregistree.png)

### 9.4 Endpoint de chat (tests)

```
GET http://localhost:8058/chat?query=Bonjour&conversationId=test-1
```

| Paramètre | Obligatoire | Description |
|---|---|---|
| `query` | Non | Question (défaut : `Bonjour`) |
| `conversationId` | Non | Identifiant de conversation (défaut : `default`) |

![Swagger du chatbot (port 8058)](images/screencapture-localhost-8058-swagger-ui-index-html-2026-10-12-09_53_58.png)
![Chat — liste des clients](images/05-chat-liste-clients.png)
![Chat — liste des comptes](images/06-chat-liste-comptes.png)
![Chat — question hors périmètre](images/07-chat-question-hors-sujet.png)

> ⚠️ `default` ne convient qu'aux tests locaux : en production, utiliser un identifiant par utilisateur/session.

### 9.5 Discord

Le gestionnaire ignore les messages de bots, utilise l'ID du canal comme `conversationId` et appelle l'agent.

![Bot Discord ebank-app](images/04-discord-bot.png)

### 9.6 Telegram avec un autre fournisseur LLM (Groq) — tests d'outils MCP

![Comptes via Groq](images/listeComptesBancairesViaGroq.png)
![Clients via Groq](images/listeDesClientsViaGroq.png)
![Comptes via Telegram](images/listeComptesBancairesViaTelegram.png)
![Clients via Telegram](images/listeDesClientsViaTelegram.png)

---

## 10. Configuration

### 10.1 eBank Bot

Le bot écoute sur le port `8058`. Le fournisseur LLM et le modèle sont configurés dans le fichier `application.properties` du module `ebank-bot`. La clé du fournisseur doit être injectée par variable d'environnement (ne jamais la placer directement dans le dépôt).

Les connexions MCP des services clients et comptes sont configurées dans ce même fichier. La connexion utilisée pour le dépôt de crédit doit également correspondre à l'outil MCP réellement déclaré par le bot et au endpoint exposé par le Credit Service.

### 10.2 Variables d'environnement

```bash
GROQ_API_KEY=<clé-api-groq>             # si Groq est le fournisseur configuré
TELEGRAM_BOT_TOKEN=<token-bot-telegram>
DISCORD_TOKEN=<token-bot-discord>        # uniquement si Discord est activé
```

Adaptez les noms des variables à ceux effectivement référencés dans la configuration du bot. Ne publiez jamais les valeurs réelles.

### 10.3 Règles de sécurité

- Ne jamais committer de clés API ou de tokens (utiliser des variables d'environnement, `.gitignore`).
- Révoquer et renouveler tout token exposé.
- Aucune confiance dans l'identité envoyée par le client : toujours l'extraire du JWT.

---

## 11. Lancer le projet

### 11.1 Prérequis

JDK 21, Node.js et npm, Angular CLI compatible avec le projet, Docker Desktop, ainsi que les variables d'environnement nécessaires au bot (clé LLM et token Telegram ; token Discord uniquement si cette intégration est utilisée).

### 11.2 Étapes de lancement

1. **Infrastructure** (Docker) :
   ```powershell
   docker compose up -d kafka keycloak
   ```
   Cette commande suppose que les services `kafka` et `keycloak` sont bien déclarés dans le `docker-compose.yml` du dépôt. Sinon, démarrez uniquement les services présents dans ce fichier.
2. **Keycloak** : importer le realm `ebank` (ou le configurer selon la section 7) et créer les utilisateurs de démonstration.
3. **Eureka** — 8761
4. **Customer Service** — 8056
5. **eBank Service** — 8057
6. **Credit Service** — 8059
7. **Notification Service** — 8060
8. **Gateway** — 9999
9. **eBank Bot** — 8058 (avec `TELEGRAM_BOT_TOKEN` et la clé du LLM)
10. **Angular** :
    ```bash
    cd frontend && npm install && ng serve     # http://localhost:4200
    ```

Pour chaque microservice, ouvrez un terminal dans son dossier puis lancez-le avec le Maven Wrapper du module, par exemple sous Windows : `.\mvnw.cmd spring-boot:run`. Utilisez le JDK 21 configuré dans votre environnement.

### 11.3 Vérifications

- Eureka `http://localhost:8761/` : tous les services enregistrés.
- `http://localhost:9999/CREDIT-SERVICE/credit-requests` (avec JWT) : réponse `200`.
- Angular `http://localhost:4200` : redirection vers Keycloak.

---

## 12. Comptes de démonstration

> Remplacez les valeurs ci-dessous par les identifiants de démonstration réellement configurés dans votre realm Keycloak. N'inscrivez dans ce fichier que des comptes fictifs dédiés à la démonstration.

| Utilisateur        | Mot de passe  | Rôle | Remarque                                   |
|--------------------|---------------|---|--------------------------------------------|
| `yassine`          | test1234  | `CLIENT` | Compte client utilisé pour les deux canaux |
| `imane`            | test1234  | `CLIENT` | Sert à vérifier l'isolation entre clients |
| `advisor`           | test1234  | `ADVISOR` | Compte conseiller de démonstration |
| `yassine-admin` (Keycloak) | admin1234  | Administrateur | Console `http://localhost:8080` |

---

## 13. Scénarios à tester (démonstration)

### Scénario 1 — Deux dépôts, même compte client (Angular + Telegram)

1. Se connecter dans Angular avec `yassine`, déposer une demande → référence affichée.
2. Associer Telegram (`/login`), déposer une seconde demande via le chatbot, confirmer par « Oui » → référence renvoyée.
3. Se connecter en conseiller : les **deux demandes** apparaissent.

![Dépôt Angular](images/testAddingCreditRequestViaAngular.png)
![Dépôt Telegram](images/test_creation_creditRequestWithTelegram.png)
![Les deux demandes côté conseiller](images/historiquesDesDemandes.png)

### Scénario 2 — Traiter la demande issue de Telegram

Le conseiller ouvre « Traiter », accepte (ou refuse avec motif). Le tableau de bord et le statut côté client sont mis à jour.

![Traitement de la demande Telegram](images/traitementDemande.png)
![Demande acceptée](images/demandeAcceptee.png)
![Compteurs mis à jour](images/test_notification5.png)

### Scénario 3 — Contrôle d'accès côté API

- Un client consulte **ses** demandes : autorisé.
- Un client tente de consulter la demande d'un **autre** client : interdit.
- Un client tente d'accéder au **tableau de bord** ou de **décider** : interdit.
- Le conseiller consulte toutes les demandes : autorisé.

![Client — accès à ses demandes](images/test_client_authorizedToAccessHisCommands.png)
![Client — accès refusé aux demandes des autres](images/test_client_unauthorizedToAccessAllOthersCommands.png)
![Client — accès refusé au tableau de bord](images/tryingToAccessAdvisorDashboardWithUserRole.png)
![Conseiller — liste complète](images/test_getAllCommandsFotAdvisorRole.png)
![Conseiller — accès aux demandes](images/tryingToAccessCreditRequestWithAdvisorRole.png)

### Scénario 4 — Dépôt Telegram interrompu avant confirmation

Démarrer un dépôt, ne pas confirmer (ou répondre « Non ») : **aucune demande créée** (vérifier dans « Mes demandes » et en base).

![Aucune demande créée sans confirmation](images/creditRequestPasEnregistree.png)

### Scénario 5 — Notifications résilientes (consommateur arrêté puis redémarré)

1. **Arrêter** le Notification Service.
2. Le conseiller traite une demande → l'événement `credit-request-decided` est publié dans Kafka.
3. **Redémarrer** le Notification Service : l'événement est lu (offset conservé) et la notification apparaît côté client.

![Événement publié pendant l'arrêt du service](images/evenementPulbieLorsDArretDeNotificationService.png)
![Événement récupéré après redémarrage](images/evenementRecupererApresDemarrageDeNotificationService.png)
![Log de réception d'un événement Kafka](images/test_notification4.png)
![Notifications du client](images/test_notification6.png)
![Notifications — détail et « Marquer comme lu »](images/test_notification7.png)
![Notifications d'Imane séparées de celles de Yassine](images/notificationImaneSepareeDeYassine.png)

### Scénario 6 — Rejeu d'un événement : aucun doublon

Rejouer le même événement (même `eventId`) : le service détecte le doublon et ne crée **qu'une seule** notification.

![Rejeu de l'événement](images/eventRejouer.png)
![Détection du doublon](images/detectionDeDoublant.png)

---
