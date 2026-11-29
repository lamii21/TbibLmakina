-- V1 : initialisation de la base, aucune table métier.
-- pgvector : recherche sémantique du copilote de diagnostic (EI-02).
CREATE EXTENSION IF NOT EXISTS vector;
-- pgcrypto : fonctions de hachage (piste d'audit EI-09).
CREATE EXTENSION IF NOT EXISTS pgcrypto;
