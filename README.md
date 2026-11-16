# PoC tchat — Your Car Your Way

Preuve de concept de la fonctionnalité de **tchat entre un client et le service client**, définie par la
proposition d'architecture et le cahier des charges.

| User story | Objet                                                                                              |
| ---------- | -------------------------------------------------------------------------------------------------- |
| POC-01     | Le client ouvre une conversation et envoie un message (enregistré, conservé après redémarrage)     |
| POC-02     | L'agent voit la file des conversations en attente et en prend une en charge (un seul agent gagne)  |
| POC-03     | Client et agent échangent en temps réel, sans perte ni doublon après une coupure ; l'agent clôture |
| POC-04     | Le client retrouve l'historique après rechargement ; accès refusé aux conversations d'autrui       |

La PoC met en avant la structure technique plutôt que l'interface.

La PoC fonctionne sur **une seule instance** du backend, avec le broker STOMP intégré à Spring (en mémoire).
La diffusion des messages passe par une interface unique (`service/DiffuseurMessages`) : le passage à plusieurs
instances (relais PostgreSQL `LISTEN/NOTIFY`) est décrit dans la proposition d'architecture, section 6.7,
et n'est pas implémenté ici.

## Stack

| Couche          | Technologie                                                                                            |
| --------------- | ------------------------------------------------------------------------------------------------------ |
| Backend         | Java 21, Spring Boot 4.1 (Web MVC, WebSocket/STOMP, Security + JWT, Data JPA)                          |
| Base de données | PostgreSQL 18 (installation locale)                                                                    |
| Frontend        | React 19, TypeScript, Vite, @stomp/stompjs                                                             |

## Structure

```
backend/    API REST et endpoint WebSocket /ws, organisés en couches :
            controller, service, repository, entity, dto, mapper, security, exception, config
frontend/   widget client et console agent minimaux
docs/       script de création de la base
```

## Prérequis

- Java 21 (Maven est fourni via `./mvnw`)
- Node.js 22
- PostgreSQL 18 en local, port 5432

## Installation

1. Créer l'utilisateur et les bases (une seule fois) :

   ```
   psql -U postgres -h localhost -f docs/setup-db.sql
   ```

2. Installer les dépendances du frontend :

   ```
   cd frontend
   npm install
   ```

## Lancement

Backend (port 8080, les tables sont créées par Hibernate au démarrage) :

```
cd backend
./mvnw spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Le profil `dev` fournit un secret JWT de développement et crée les comptes de démonstration
(`client@demo.fr`, `client2@demo.fr`, `agent1@demo.fr`, `agent2@demo.fr`, mot de passe `demo1234`).
Sans ce profil, l'application refuse de démarrer tant que `JWT_SECRET` (au moins 32 octets) n'est pas défini.

Frontend (http://localhost:5173, `/api` et `/ws` sont relayés vers le backend) :

```
cd frontend
npm run dev
```

Variables d'environnement facultatives du backend : `DB_URL`, `DB_USER`, `DB_PASSWORD`, `PORT`.
Les valeurs par défaut ne conviennent qu'au développement local.

## Tests

```
cd backend
./mvnw test
```
