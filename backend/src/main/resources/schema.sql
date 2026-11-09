-- Exécuté après la génération du schéma par Hibernate : un index partiel ne s'exprime pas en annotations.
-- Une seule conversation ouverte par client, garantie par la base même en cas d'ouvertures simultanées.
CREATE UNIQUE INDEX IF NOT EXISTS conversation_ouverte_unique
    ON conversation (client_id) WHERE statut <> 'CLOTUREE';
