-- Création de la base locale de la PoC (à exécuter une seule fois avec le superutilisateur PostgreSQL) :
--   psql -U postgres -h localhost -f docs/setup-db.sql
-- Le schéma (tables) est ensuite créé automatiquement par Hibernate au démarrage du backend.

CREATE ROLE ycyw_chat WITH LOGIN PASSWORD 'ycyw_chat';  -- mot de passe de développement local uniquement

CREATE DATABASE ycyw_chat OWNER ycyw_chat ENCODING 'UTF8';
CREATE DATABASE ycyw_chat_test OWNER ycyw_chat ENCODING 'UTF8';  -- réservée aux tests d'intégration
