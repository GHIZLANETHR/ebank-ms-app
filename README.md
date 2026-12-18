# E-Bank — Microservices, demandes de crédit, Keycloak, Kafka et chatbot Telegram (MCP)

Application bancaire en microservices Spring Boot avec un frontend Angular et un assistant
conversationnel. Cette version ajoute un **parcours sécurisé de demande de crédit**, du dépôt
par le client jusqu'à la décision du conseiller, avec **deux modes de dépôt** :

- depuis **Angular** (client connecté via Keycloak) ;
- depuis le **chatbot Telegram**, qui transmet la demande au microservice par un **outil MCP**.

Les événements de crédit circulent dans **Apache Kafka** et alimentent un **microservice de
notifications** idempotent. L'extension choisie est le **suivi des demandes via Telegram**.

> Projet de Systèmes Distribués (Pr. Mohamed YOUSSFI). Toutes les données sont fictives.

---

## Sommaire

1. [Architecture](#1-architecture)
2. [Composants et ports](#2-composants-et-ports)
3. [Prérequis](#3-prérequis)
4. [Configuration (variables d'environnement)](#4-configuration-variables-denvironnement)
5. [Lancement](#5-lancement)
6. [Configuration de Kafka](#6-configuration-de-kafka)
7. [Keycloak et comptes de démonstration](#7-keycloak-et-comptes-de-démonstration)
8. [Le chatbot Telegram](#8-le-chatbot-telegram)
9. [API exposées](#9-api-exposées)
10. [Scénarios de test](#10-scénarios-de-test)
11. [Captures d'écran](#11-captures-décran)
12. [Tests automatisés](#12-tests-automatisés)
13. [Choix techniques](#13-choix-techniques)
14. [Socle existant (parties précédentes)](#14-socle-existant-parties-précédentes)

---

## 1. Architecture

Le schéma montre les deux parcours de dépôt, le rôle de Keycloak, l'appel via MCP et les échanges Kafka.

```mermaid
flowchart LR
    subgraph Utilisateurs
        C["Client<br/>(navigateur)"]
        A["Conseiller<br/>(navigateur)"]
        T["Client<br/>(application Telegram)"]
    end

    subgraph Front["Frontend"]
        NG["Angular 22<br/>:4200"]
    end

    KC["Keycloak<br/>realm ebank-realm<br/>:8080"]
    TG["API Telegram"]

    subgraph Backend["Microservices Spring Boot"]
        GW["Gateway<br/>:9999"]
        EU["Eureka<br/>:8761"]
        CR["credit-service<br/>:8059<br/>REST + serveur MCP /mcp"]
        NO["notification-service<br/>:8060"]
        BOT["ebank-bot<br/>:8058<br/>client MCP"]
        CU["customer-service<br/>:8056 (MCP)"]
        EB["ebank-service<br/>:8057 (MCP)"]
    end

    subgraph Kafka["Apache Kafka :9092"]
        K1[["credit-request-submitted"]]
        K2[["credit-request-decided"]]
    end

    DB1[("credit-db<br/>H2")]
    DB2[("notification-db<br/>H2")]

    C -- "1. connexion OIDC + PKCE" --> KC
    A -- "connexion OIDC + PKCE" --> KC
    C --> NG
    A --> NG
    NG -- "2. HTTPS + JWT Bearer" --> GW
    GW -- "/credit-requests, /telegram-link" --> CR
    GW -- "/notifications" --> NO
    GW -. "découverte" .-> EU

    T -- "messages" --> TG
    TG <-- "long polling" --> BOT
    BOT -- "3. jeton client_credentials<br/>rôle TELEGRAM_BOT" --> KC
    BOT == "4. outils MCP<br/>linkTelegramAccount, submitCreditRequest,<br/>getMyCreditRequests, getCreditRequestStatus" ==> CR
    BOT -. "outils MCP existants" .-> CU
    BOT -. "outils MCP existants" .-> EB

    CR -- "vérifie les JWT" --> KC
    NO -- "vérifie les JWT" --> KC
    CR --- DB1
    NO --- DB2
    CR == "5. après commit, clé = référence" ==> K1
    CR == "décision, clé = référence" ==> K2
    K2 == "6. groupe notification-service<br/>dédoublonnage par eventId" ==> NO
```

**Lecture du schéma**

1. Le client et le conseiller se connectent à Angular via **Keycloak** (OpenID Connect, Authorization Code + PKCE).
2. Angular appelle la **Gateway** avec le jeton JWT ; credit-service et notification-service vérifient ce jeton (OAuth 2.0 Resource Server) et appliquent les droits **côté serveur**.
3. Le chatbot obtient son propre jeton Keycloak (`client_credentials`, rôle `TELEGRAM_BOT`).
4. Le chatbot appelle les **outils MCP** du credit-service (endpoint `/mcp`, réservé au rôle `TELEGRAM_BOT`). L'identité du client est déduite de l'association Telegram vérifiée.
5. credit-service publie un événement **après l'enregistrement en base**, avec la **référence comme clé Kafka**.
6. notification-service consomme les décisions et ne crée **qu'une notification par `eventId`**.

### Parcours 1 : dépôt depuis Angular

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant NG as Angular
    participant KC as Keycloak
    participant GW as Gateway
    participant CR as credit-service
    participant K as Kafka
    Client->>NG: ouvre l'application
    NG->>KC: Authorization Code + PKCE
    KC-->>NG: jeton (rôle CLIENT)
    Client->>NG: montant + durée, puis « Confirmer le dépôt »
    NG->>GW: POST /credit-requests (Bearer JWT)
    GW->>CR: POST /credit-requests
    CR->>CR: validation, identité = sub du JWT, statut PENDING
    CR-->>NG: 201 + référence CR-AAAAMMJJ-XXXXXX
    CR--)K: credit-request-submitted (après commit)
    NG-->>Client: affiche la référence
```

### Parcours 2 : dépôt depuis Telegram via MCP

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant NG as Angular
    participant TG as Telegram
    participant BOT as ebank-bot
    participant KC as Keycloak
    participant CR as credit-service (MCP)
    participant K as Kafka
    Client->>NG: menu Telegram, « Générer un code »
    NG->>CR: POST /telegram-link/code (JWT client)
    CR-->>NG: code à usage unique (10 min)
    Client->>TG: /lier CODE
    TG->>BOT: message
    BOT->>KC: client_credentials
    KC-->>BOT: jeton (rôle TELEGRAM_BOT)
    BOT->>CR: outil MCP linkTelegramAccount(chatId, code)
    CR-->>BOT: compte associé
    Client->>TG: /credit, montant, durée
    BOT-->>Client: récapitulatif, « Répondez OUI ou NON »
    alt le client répond NON, /annuler ou abandonne
        BOT-->>Client: aucune demande enregistrée (rien n'est envoyé)
    else le client répond OUI
        BOT->>CR: outil MCP submitCreditRequest(chatId, montant, durée)
        CR->>CR: identité vérifiée via l'association, même validation qu'Angular
        CR-->>BOT: référence
        CR--)K: credit-request-submitted (après commit)
        BOT-->>Client: référence de la demande
    end
```

### Décision du conseiller et notification

```mermaid
sequenceDiagram
    autonumber
    actor Conseiller
    participant NG as Angular
    participant CR as credit-service
    participant K as Kafka
    participant NO as notification-service
    actor Client
    Conseiller->>NG: Accepter / Refuser + motif
    NG->>CR: PATCH /credit-requests/{ref}/decision (rôle ADVISOR)
    CR->>CR: statut figé, date de décision
    CR--)K: credit-request-decided, clé = ref, eventId unique
    Note over K,NO: si notification-service est arrêté,<br/>l'événement attend dans Kafka
    K--)NO: livraison (au redémarrage si besoin)
    NO->>NO: eventId déjà vu ? alors ignoré, sinon notification
    Client->>NG: Notifications
    NG->>NO: GET /notifications/me
```

---

## 2. Composants et ports

| Composant | Port | Rôle |
| :--- | :--- | :--- |
| **Keycloak** (Docker) | 8080 | Fournisseur d'identité, realm `ebank-realm` |
| **Kafka** (Docker, KRaft) | 9092 | Bus d'événements de crédit |
| **Kafka UI** (Docker) | 8090 | Visualisation des topics et des messages |
| **discovery-service** (Eureka) | 8761 | Registre des services |
| **gateway-service** | 9999 | Point d'entrée unique d'Angular, CORS |
| **customer-service** | 8056 | Clients, outils MCP (socle existant) |
| **ebank-service** | 8057 | Comptes bancaires, outils MCP (socle existant) |
| **ebank-bot** | 8058 | Chatbot Telegram/Discord, assistant IA, client MCP |
| **credit-service** | 8059 | Demandes de crédit : API REST, serveur MCP, producteur Kafka, base `credit-db` |
| **notification-service** | 8060 | Consommateur Kafka, notifications clients, base `notification-db` |
| **ebank-frontend** (Angular) | 4200 | Espace client et espace conseiller |

Chaque microservice a **sa propre base** (H2 en mode fichier dans `./data/`, conservée au redémarrage).

---

## 3. Prérequis

- Java 21 et Maven (ou le wrapper `mvnw` fourni dans chaque service)
- Node.js 22+ et npm (Angular 22)
- Docker et Docker Compose (Kafka, Kafka UI, Keycloak)
- Pour le vrai bot Telegram : un bot créé avec [@BotFather](https://t.me/BotFather) et son jeton
- Pour l'assistant IA (questions libres) : une clé API Groq (compatible OpenAI)

---

## 4. Configuration (variables d'environnement)

**Aucune clé ni aucun jeton n'est écrit dans le code.** Tous les secrets sont lus depuis des
variables d'environnement. Le fichier `.env` est ignoré par Git (`.gitignore`) ; un modèle est fourni.

```bash
cp .env.example .env
# puis éditez .env
```

| Variable | Utilisée par | Description |
| :--- | :--- | :--- |
| `KEYCLOAK_ADMIN`, `KEYCLOAK_ADMIN_PASSWORD` | docker-compose | Compte administrateur Keycloak |
| `EBANK_BOT_CLIENT_SECRET` | Keycloak, ebank-bot | Secret du client `ebank-telegram-bot` (même valeur des deux côtés) |
| `EBANK_DEMO_PASSWORD` | Keycloak | Mot de passe des comptes de démonstration |
| `TELEGRAM_BOT_TOKEN` | ebank-bot | Jeton du bot donné par BotFather |
| `TELEGRAM_BOT_USERNAME` | credit-service | Nom du bot affiché dans Angular (facultatif) |
| `GROQ_API_KEY` | ebank-bot | Clé de l'assistant IA (questions libres) |
| `DISCORD_BOT_TOKEN` | ebank-bot | Jeton Discord (facultatif) |

Variables facultatives (valeurs par défaut adaptées au poste local) : `KAFKA_BOOTSTRAP_SERVERS`
(`localhost:9092`), `KEYCLOAK_ISSUER_URI`, `KEYCLOAK_TOKEN_URL`, `CREDIT_SERVICE_URL`
(`http://localhost:8059`), `EUREKA_URL`, `FRONTEND_ORIGIN`, `CREDIT_DB_URL`, `NOTIFICATION_DB_URL`.

Docker Compose lit `.env` automatiquement. Pour les services Spring Boot lancés à la main,
exportez les variables dans le terminal (exemple PowerShell : `$env:EBANK_BOT_CLIENT_SECRET="..."`,
exemple bash : `export EBANK_BOT_CLIENT_SECRET=...`) ou dans la configuration d'exécution d'IntelliJ.

---

## 5. Lancement

### 5.1 Infrastructure (Kafka, Kafka UI, Keycloak)

```bash
docker compose up -d
```

Au premier démarrage, Keycloak importe `infra/keycloak/ebank-realm-realm.json`
(rôles, clients et comptes de démonstration). Attendez « Realm 'ebank-realm' imported » :

```bash
docker logs -f ebank-keycloak
```

### 5.2 Microservices (dans cet ordre, un terminal par service)

```bash
cd discovery-service    && ./mvnw spring-boot:run
cd gateway-service      && ./mvnw spring-boot:run
cd customer-service     && ./mvnw spring-boot:run
cd ebank-service        && ./mvnw spring-boot:run
cd credit-service       && ./mvnw spring-boot:run
cd notification-service && ./mvnw spring-boot:run
cd ebank-bot            && ./mvnw spring-boot:run   # nécessite TELEGRAM_BOT_TOKEN, EBANK_BOT_CLIENT_SECRET, GROQ_API_KEY
```

Sous Windows, utilisez `mvnw.cmd spring-boot:run`. Vérifiez sur http://localhost:8761 que
`CREDIT-SERVICE`, `NOTIFICATION-SERVICE` et `GATEWAY-SERVICE` sont enregistrés
(la Gateway peut répondre 503 pendant les 30 premières secondes, le temps de la découverte).

### 5.3 Frontend Angular

```bash
cd ebank-frontend
npm install
npm start          # http://localhost:4200
```

La configuration publique du frontend est dans `ebank-frontend/src/environments/environment.ts`
(URL de la Gateway et de Keycloak, client public `ebank-frontend` : aucun secret).

---

## 6. Configuration de Kafka

Kafka tourne en mode **KRaft** (sans ZooKeeper) dans `docker-compose.yml` :

- accès depuis le poste : `localhost:9092` ; accès entre conteneurs : `kafka:29092` ;
- partitions par défaut : 3 ; facteur de réplication : 1 (poste de développement).

| Topic | Producteur | Consommateur | Clé | Contenu |
| :--- | :--- | :--- | :--- | :--- |
| `credit-request-submitted` | credit-service | (journal, Kafka UI) | référence | `CREDIT_REQUEST_SUBMITTED` : dépôt Angular ou Telegram |
| `credit-request-decided` | credit-service | notification-service (groupe `notification-service`) | référence | `CREDIT_REQUEST_DECIDED` : décision et motif |

Les topics sont créés au démarrage de credit-service (`KafkaTopicsConfig`).

**Garanties mises en œuvre**

- **Publication après l'enregistrement en base** : `@TransactionalEventListener(phase = AFTER_COMMIT)`.
- **Clé = référence** de la demande : tous les événements d'une demande sont ordonnés dans une même partition.
- **Producteur idempotent** (`enable.idempotence=true`, `acks=all`).
- **`eventId` unique** (UUID) dans chaque événement.
- **Consommateur** : `auto-offset-reset=earliest`, commit manuel après traitement (`ack-mode=record`) : un
  événement publié pendant que le service est arrêté est traité à son redémarrage.
- **Idempotence** : contrôle `existsByEventId` + contrainte d'unicité SQL sur `eventId`.

Exemple d'événement :

```json
{"eventId":"824f8caf-6f49-4acd-a397-13bda210154a","eventType":"CREDIT_REQUEST_DECIDED",
 "occurredAt":"2026-12-18T13:56:56","reference":"CR-20261218-B04566",
 "customerSubject":"<sub Keycloak>","customerUsername":"client1","amount":30000.00,"duration":24,
 "source":"TELEGRAM","status":"ACCEPTED","reason":"Capacité de remboursement suffisante",
 "submissionDate":"2026-12-18T13:56:40","decisionDate":"2026-12-18T13:56:56"}
```

**Commandes utiles**

```bash
# Lister les topics
docker exec ebank-kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list

# Lire les décisions depuis le début (avec les clés)
docker exec ebank-kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 \
  --topic credit-request-decided --from-beginning --property print.key=true

# Rejouer les événements : arrêter notification-service, puis remettre les offsets au début
docker exec ebank-kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 \
  --group notification-service --reset-offsets --to-earliest --topic credit-request-decided --execute
```

Kafka UI : http://localhost:8090 (topics, messages, groupe de consommateurs).

---

## 7. Keycloak et comptes de démonstration

Console d'administration : http://localhost:8080 (identifiants de `.env`). Realm : **`ebank-realm`**.

| Élément | Détail |
| :--- | :--- |
| Rôles du realm | `CLIENT`, `ADVISOR`, `TELEGRAM_BOT` |
| Client `ebank-frontend` | public, Authorization Code + **PKCE S256**, redirection `http://localhost:4200/*` |
| Client `ebank-telegram-bot` | confidentiel, `client_credentials`, compte de service avec le rôle `TELEGRAM_BOT`, secret = `EBANK_BOT_CLIENT_SECRET` |

**Comptes de démonstration** (mot de passe : la valeur de `EBANK_DEMO_PASSWORD` dans votre `.env`)

| Identifiant | Rôle | Usage dans la démo |
| :--- | :--- | :--- |
| `client1` | CLIENT | dépose une demande sur Angular et une sur Telegram |
| `client2` | CLIENT | « autre client » : ne doit pas voir les demandes de client1 |
| `advisor1` | ADVISOR | traite les demandes, consulte le tableau de bord |

**Droits appliqués côté serveur** (Spring Security, rôles lus dans `realm_access.roles`)

| Action | CLIENT | ADVISOR | TELEGRAM_BOT |
| :--- | :---: | :---: | :---: |
| Déposer une demande (`POST /credit-requests`) | ✅ | ❌ | via MCP |
| Ses demandes (`GET /credit-requests/me`) | ✅ (les siennes) | ❌ | via MCP |
| Détail (`GET /credit-requests/{ref}`) | ✅ si propriétaire, sinon 403 | ✅ | ❌ |
| Toutes les demandes, période, tableau de bord | ❌ 403 | ✅ | ❌ |
| Décision (`PATCH /credit-requests/{ref}/decision`) | ❌ 403 | ✅ | ❌ |
| Notifications (`/notifications/me`) | ✅ (les siennes) | ❌ | ❌ |
| Endpoint MCP `/mcp` | ❌ | ❌ | ✅ |

---

## 8. Le chatbot Telegram

### Mise en place

1. Créez un bot avec @BotFather et récupérez son jeton.
2. Renseignez `TELEGRAM_BOT_TOKEN` (et `TELEGRAM_BOT_USERNAME` pour l'affichage dans Angular).
3. Lancez `ebank-bot` avec `EBANK_BOT_CLIENT_SECRET` identique à celui de Keycloak.

### Commandes

| Commande | Effet | Outil MCP appelé |
| :--- | :--- | :--- |
| `/lier CODE` | associe ce compte Telegram au client qui a généré le code dans Angular | `linkTelegramAccount` |
| `/credit` | démarre un dépôt : montant, durée, récapitulatif, puis **OUI / NON** | `submitCreditRequest` (seulement après OUI) |
| `/annuler` | abandonne le dépôt en cours | aucun |
| `/mes_demandes` | liste des demandes et statuts (**extension**) | `getMyCreditRequests` |
| `/statut REFERENCE` | statut et motif d'une demande (**extension**) | `getCreditRequestStatus` |
| autre texte | assistant IA (clients et comptes, socle existant) | outils MCP customer / ebank |

### Garanties

- **Association vérifiée** : le code est généré depuis une session Angular authentifiée, à usage unique, valable 10 minutes.
- **Confirmation explicite** : le brouillon reste dans le bot ; rien n'est envoyé au credit-service avant « OUI ».
  Une réponse « NON », `/annuler` ou 15 minutes d'inactivité suppriment le brouillon : **aucune demande n'est créée**.
- **Même validation que Angular** (montant ≥ 1 000 MAD, durée 1 à 60 mois) et **même identité** : le
  credit-service retrouve le sujet Keycloak du client à partir du `chatId` associé.
- **Panne** : si le credit-service ne répond pas, le client reçoit un message clair et son récapitulatif est conservé.

---

## 9. API exposées

Via la Gateway `http://localhost:9999` (jeton `Authorization: Bearer ...` obligatoire).

| Méthode | Route | Rôle | Description |
| :--- | :--- | :--- | :--- |
| POST | `/credit-requests` | CLIENT | Dépôt `{"amount": 50000, "duration": 24}` → 201 + référence |
| GET | `/credit-requests/me` | CLIENT | Demandes du client connecté (deux canaux) |
| GET | `/credit-requests/{reference}` | CLIENT (propriétaire) / ADVISOR | Détail |
| GET | `/credit-requests` | ADVISOR | Toutes les demandes |
| GET | `/credit-requests/period?startDate=&endDate=` | ADVISOR | Filtre par période de dépôt (ISO, bornes facultatives) |
| GET | `/credit-requests/dashboard?startDate=&endDate=` | ADVISOR | Compteurs et délai moyen |
| PATCH | `/credit-requests/{reference}/decision` | ADVISOR | `{"status":"ACCEPTED","reason":"..."}` ; 409 si déjà traitée |
| GET / POST / DELETE | `/telegram-link`, `/telegram-link/code` | CLIENT | Statut, génération du code, dissociation |
| GET | `/notifications/me` | CLIENT | Notifications du client |
| PATCH | `/notifications/{id}/read`, `/notifications/me/read-all` | CLIENT | Marquer comme lu |

Swagger du credit-service : http://localhost:8059/swagger-ui.html. Les erreurs suivent le format
`ProblemDetail` (400, 403, 404, 409).

---

## 10. Scénarios de test

Le scénario de l'énoncé, tel qu'il a été exécuté pour les captures (section 11).

| # | Scénario | Étapes | Résultat attendu |
| :--- | :--- | :--- | :--- |
| 1 | Dépôt Angular | client1 → Demande de crédit → 75 000 MAD / 36 mois → Continuer → Confirmer le dépôt | Référence affichée, statut « En attente » |
| 2 | Association Telegram | client1 → menu Telegram → Générer un code ; dans Telegram `/lier CODE` | « Compte Telegram associé au client client1 » |
| 3 | Dépôt Telegram interrompu | `/credit`, `9000`, `12`, `non` | « Aucune demande n'a été enregistrée » ; rien dans Angular |
| 4 | Dépôt Telegram | `/credit`, `30 000`, `24 mois`, `oui` | Référence renvoyée dans Telegram |
| 5 | Espace client | client1 → Mes demandes | Les deux demandes, canal « Application web » et « Telegram » |
| 6 | Interface conseiller | advisor1 → Gestion des demandes | Les deux demandes, avec leur canal |
| 7 | Consommateur arrêté | arrêter notification-service | — |
| 8 | Décision | advisor1 traite la demande **Telegram** : Accepter + motif | Statut « Acceptée », tableau de bord mis à jour (1 en attente, 1 acceptée, délai moyen) |
| 9 | Statut client | client1 → Mes demandes ; Telegram `/statut REF` | « Acceptée » + motif dans les deux canaux |
| 10 | Redémarrage | relancer notification-service | client1 → Notifications : « Demande acceptée » |
| 11 | Rejeu | arrêter notification-service, remettre les offsets au début (section 6), relancer | Journal : « déjà traité : aucun doublon créé » ; toujours une seule notification |
| 12 | Droits | appels API ci-dessous | 403 pour un autre client, 403 pour client → tableau de bord ou décision |
| 13 | Panne (bonus) | arrêter credit-service puis `/mes_demandes` dans Telegram | « Le service de crédit est momentanément indisponible… » |

**Vérification des droits par l'API** (remplacez `PASSWORD` et `REF`) :

```bash
KC=http://localhost:8080/realms/ebank-realm/protocol/openid-connect/token
tok() { curl -s -X POST $KC -d grant_type=password -d client_id=ebank-frontend \
        -d username=$1 -d password=PASSWORD | sed -E 's/.*"access_token":"([^"]+)".*/\1/'; }
C1=$(tok client1); C2=$(tok client2)

curl -i http://localhost:9999/credit-requests/REF -H "Authorization: Bearer $C2"          # 403
curl -i http://localhost:9999/credit-requests/dashboard -H "Authorization: Bearer $C1"    # 403
curl -i -X PATCH http://localhost:9999/credit-requests/REF/decision -H "Authorization: Bearer $C1" \
     -H 'Content-Type: application/json' -d '{"status":"ACCEPTED","reason":"test"}'        # 403
```

Résultats obtenus lors de l'exécution (fichier [`docs/demo/verifications.txt`](docs/demo/verifications.txt)) :

```text
client1 lit sa demande Telegram CR-20261218-B04566          -> 200
client2 lit la demande CR-20261218-B04566 de client1         -> 403
client1 accède au tableau de bord                   -> 403
client1 prend une décision sur CR-20261218-D0C2C2         -> 403
conseiller redécide sur CR-20261218-B04566 (déjà traitée)  -> 409
appel sans jeton                                    -> 401
--- notifications de client1 avant rejeu :
    CR-20261218-B04566 Demande acceptée 824f8caf-6f49-4acd-a397-13bda210154a
--- rejeu de l'événement : offsets du groupe remis au début, puis redémarrage
GROUP                TOPIC                  PARTITION  NEW-OFFSET
notification-service credit-request-decided 0          0
notification-service credit-request-decided 1          0
notification-service credit-request-decided 2          0
--- journal du notification-service :
  Événement de décision reçu (clé=CR-20261218-B04566)
  Événement 824f8caf-6f49-4acd-a397-13bda210154a déjà traité : aucun doublon créé
--- notifications de client1 après rejeu :
    CR-20261218-B04566 Demande acceptée 824f8caf-6f49-4acd-a397-13bda210154a
```

Conversation Telegram de la démo ([`docs/demo/telegram-transcript.txt`](docs/demo/telegram-transcript.txt)).
Elle a été jouée contre un serveur Telegram simulé (`TELEGRAM_API_BASE_URL`), le bot, Keycloak,
le credit-service et Kafka étant réels :

```text
Client  > /start
Bot     > Bonjour ! Bienvenue dans EBank AI Assistant.
          
          Crédit :
          /lier CODE - associer ce compte Telegram à votre espace E-Bank
          /credit - déposer une demande de crédit
          /mes_demandes - suivre vos demandes
          /statut REFERENCE - statut d'une demande
          /annuler - abandonner le dépôt en cours
          
          Vous pouvez aussi poser vos questions en français
          sur les clients et les comptes bancaires.
          /help - aide
          
Client  > /credit
Bot     > 🔒 Ce compte Telegram n'est pas associé à un client E-Bank. Générez un code dans l'application (menu Telegram) puis envoyez /lier CODE.
Client  > /lier VTFK52
Bot     > ✅ Compte Telegram associé au client client1.
          Envoyez /credit pour déposer une demande ou /mes_demandes pour suivre vos demandes.
Client  > /credit
Bot     > 💳 Nouvelle demande de crédit.
          Quel montant souhaitez-vous emprunter (en MAD, minimum 1 000) ?
          (/annuler pour abandonner)
Client  > 9000
Bot     > Sur combien de mois souhaitez-vous rembourser (1 à 60) ?
Client  > 12
Bot     > 📝 Récapitulatif de votre demande :
          • Montant : 9 000 MAD
          • Durée : 12 mois
          
          Confirmez-vous le dépôt de cette demande ? Répondez OUI pour confirmer ou NON pour annuler.
Client  > non
Bot     > Demande abandonnée. Aucune demande n'a été enregistrée.
Client  > /credit
Bot     > 💳 Nouvelle demande de crédit.
          Quel montant souhaitez-vous emprunter (en MAD, minimum 1 000) ?
          (/annuler pour abandonner)
Client  > 30 000
Bot     > Sur combien de mois souhaitez-vous rembourser (1 à 60) ?
Client  > 24 mois
Bot     > 📝 Récapitulatif de votre demande :
          • Montant : 30 000 MAD
          • Durée : 24 mois
          
          Confirmez-vous le dépôt de cette demande ? Répondez OUI pour confirmer ou NON pour annuler.
Client  > oui
Bot     > ✅ Votre demande est enregistrée.
          Référence : CR-20261218-B04566
          Statut : En attente.
          Vous la retrouvez aussi dans votre espace E-Bank.
          Suivi : /statut CR-20261218-B04566

# notification-service arrêté
# notification-service redémarré

Client  > /statut CR-20261218-B04566
Bot     > Demande CR-20261218-B04566
          • Montant : 30 000 MAD
          • Durée : 24 mois
          • Statut : ✅ Acceptée
          • Motif : Capacité de remboursement suffisante
Client  > /mes_demandes
Bot     > 📋 Vos demandes de crédit :
          
          • CR-20261218-B04566 : 30 000 MAD sur 24 mois | ✅ Acceptée | Telegram
             Motif : Capacité de remboursement suffisante
          • CR-20261218-D0C2C2 : 75 000 MAD sur 36 mois | ⏳ En attente | Web
```

---

## 11. Captures d'écran

| | |
| :---: | :---: |
| ![Connexion Keycloak](docs/captures/01-connexion-keycloak.png) <br/> Connexion Keycloak (OIDC) | ![Formulaire](docs/captures/02-client-formulaire.png) <br/> Formulaire de demande |
| ![Récapitulatif](docs/captures/03-client-recapitulatif.png) <br/> Récapitulatif avant confirmation | ![Référence](docs/captures/04-client-reference.png) <br/> Référence reçue |
| ![Code Telegram](docs/captures/05-client-code-telegram.png) <br/> Code d'association Telegram | ![Telegram associé](docs/captures/06-client-telegram-associe.png) <br/> Compte Telegram associé |
| ![Mes demandes](docs/captures/07-client-mes-demandes.png) <br/> Espace client : demandes des deux canaux | ![Accès refusé](docs/captures/08-client-acces-refuse.png) <br/> Un client ne peut pas ouvrir le tableau de bord |
| ![Tableau de bord avant](docs/captures/09-conseiller-tableau-de-bord-avant.png) <br/> Tableau de bord avant décision | ![Deux canaux](docs/captures/10-conseiller-deux-canaux.png) <br/> Conseiller : demandes Angular et Telegram |
| ![Décision](docs/captures/11-conseiller-decision-telegram.png) <br/> Décision sur la demande Telegram | ![Tableau de bord après](docs/captures/12-conseiller-tableau-de-bord-apres.png) <br/> Tableau de bord mis à jour |
| ![Statut mis à jour](docs/captures/13-client-statut-mis-a-jour.png) <br/> Statut mis à jour côté client | ![Notification](docs/captures/14-client-notification.png) <br/> Notification reçue après redémarrage |
| ![Kafka UI](docs/captures/15-kafka-ui-evenements.png) <br/> Événement de décision dans Kafka (clé = référence) | |

---

## 12. Tests automatisés

```bash
cd credit-service       && ./mvnw test   # API + droits, Kafka embarqué, parcours MCP complet
cd notification-service && ./mvnw test   # rejeu d'un événement = une seule notification, droits
cd ebank-bot            && ./mvnw test -Dtest=CreditConversationServiceTests   # parcours Telegram
cd ebank-frontend       && npx ng test --watch=false                            # composants Angular
```

| Service | Ce qui est vérifié |
| :--- | :--- |
| credit-service | 401/403/404/409, un client ne lit pas la demande d'un autre, décision unique, tableau de bord ; événements `SUBMITTED` puis `DECIDED` avec la référence comme clé ; client MCP réel : association, dépôt Telegram, validation, suivi, `/mcp` refusé sans rôle `TELEGRAM_BOT` |
| notification-service | un événement envoyé 3 fois ne crée qu'une notification ; chaque client ne voit que les siennes |
| ebank-bot | récapitulatif + confirmation, aucun dépôt sans OUI, expiration du brouillon, validation, compte non associé, service indisponible, suivi |
| ebank-frontend | menus par rôle, dépôt en 3 étapes, décision avec motif obligatoire, filtre de période |

---

## 13. Choix techniques

- **Un seul point de validation** : `CreditRequestService.createRequest` est utilisé par le contrôleur REST
  (Angular) et par l'outil MCP (Telegram). Les deux canaux alimentent donc les mêmes données et les mêmes indicateurs.
- **Identité vérifiée** : pour Angular, le `sub` du JWT ; pour Telegram, l'association `chatId` ↔ `sub` créée
  par un code à usage unique généré depuis la session Angular. Le bot ne transmet jamais d'identifiant client.
- **Parcours Telegram déterministe** : la collecte et la confirmation ne passent pas par le LLM, ce qui garantit
  qu'aucune demande n'est créée sans « OUI ». L'assistant IA reste disponible pour les autres questions.
- **MCP Streamable HTTP** (Spring AI 2.1) sur `/mcp`, protégé par Spring Security (rôle `TELEGRAM_BOT`).
- **Délai moyen** calculé à la seconde, exposé en minutes, heures et jours.
- **Limite connue** : en cas de panne de Kafka juste après le commit, l'événement est journalisé mais pas
  republié. Un pattern *outbox* lèverait cette limite.

---

## 14. Socle existant (parties précédentes)

- **customer-service** (8056) et **ebank-service** (8057) : clients et comptes, exposés en outils MCP
  (`getAllCustomers`, `getCustomerById`, `getAllAccounts`, `getAccountById`, `getAccountsByCustomerId`...).
- **ebank-bot** : assistant IA Spring AI (modèle Groq compatible OpenAI) qui utilise ces outils, accessible en REST
  (`GET /chat?query=...`), sur Telegram et sur Discord. Liste des outils : `GET http://localhost:8058/mcp/tools`.
- **gateway-service** : routes `/CUSTOMER-SERVICE/**` et découverte automatique des services Eureka.
- Les captures des parties précédentes sont dans le dossier [`images/`](images).
