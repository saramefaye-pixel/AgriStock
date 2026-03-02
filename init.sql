-- =============================================================
-- init.sql — Base de données AgriStock
-- Magasin agricole : gestion de l'inventaire
--
-- Auteur  : Mini-Projet JDBC / Java Swing
-- Tables  : categories (référence) ← produits (clé étrangère)
-- Données : jeu de test préchargé pour démonstration
-- =============================================================

-- ──────────────────────────────────────────────
-- Création de la base et sélection
-- ──────────────────────────────────────────────
CREATE DATABASE IF NOT EXISTS agristock
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE agristock;

-- ──────────────────────────────────────────────
-- TABLE 1 : categories
-- Regroupe les familles de produits agricoles
-- ──────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS categories (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    nom         VARCHAR(100)  NOT NULL,           -- Libellé de la catégorie
    description TEXT,                              -- Description facultative
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ──────────────────────────────────────────────
-- TABLE 2 : produits
-- Chaque produit appartient à une catégorie
-- Clé étrangère : produits.categorie_id → categories.id
-- ──────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS produits (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    reference      VARCHAR(50)    NOT NULL UNIQUE, -- Code article unique
    nom            VARCHAR(150)   NOT NULL,
    categorie_id   INT            NOT NULL,
    quantite       INT            NOT NULL DEFAULT 0,
    prix_unitaire  DECIMAL(10,2)  NOT NULL,
    unite          VARCHAR(20)    NOT NULL DEFAULT 'unité', -- ex: kg, L, sac
    seuil_alerte   INT            NOT NULL DEFAULT 10,      -- Stock minimum
    description    TEXT,
    created_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_categorie
        FOREIGN KEY (categorie_id) REFERENCES categories(id)
        ON DELETE RESTRICT ON UPDATE CASCADE
);

-- ──────────────────────────────────────────────
-- DONNÉES DE TEST — Catégories
-- ──────────────────────────────────────────────
INSERT INTO categories (nom, description) VALUES
('Semences',        'Graines et semences pour cultures vivrières et maraîchères'),
('Engrais',         'Engrais organiques et minéraux pour amendement des sols'),
('Pesticides',      'Herbicides, fongicides et insecticides homologués'),
('Matériel',        'Outillage agricole, équipements et pièces détachées'),
('Alimentation animale', 'Aliments composés et compléments pour l\'élevage');

-- ──────────────────────────────────────────────
-- DONNÉES DE TEST — Produits
-- ──────────────────────────────────────────────
INSERT INTO produits (reference, nom, categorie_id, quantite, prix_unitaire, unite, seuil_alerte, description) VALUES
('SEM-001', 'Maïs hybride DK315',        1, 150,  4500.00, 'sac 25kg', 20, 'Variété à haut rendement, cycle 90 jours'),
('SEM-002', 'Tomate Roma F1',            1,  80,  1200.00, 'sachet',   15, 'Résistante aux virus, production abondante'),
('SEM-003', 'Sorgho local amélioré',     1,  60,  2800.00, 'sac 10kg', 10, 'Adapté aux zones semi-arides'),
('ENG-001', 'NPK 15-15-15',             2, 200,  3200.00, 'sac 50kg', 30, 'Engrais complet pour toutes cultures'),
('ENG-002', 'Urée 46%',                 2, 180,  2750.00, 'sac 50kg', 25, 'Apport azoté pour céréales'),
('ENG-003', 'Compost organique',        2,  90,   850.00, 'sac 25kg', 15, 'Amendement organique certifié bio'),
('PES-001', 'Glyphosate 360 SL',        3,  45,  4200.00, 'bidon 5L', 10, 'Herbicide total, pré-levée et post-levée'),
('PES-002', 'Mancozèbe 80 WP',          3,  30,  1800.00, 'kg',        8, 'Fongicide préventif large spectre'),
('PES-003', 'Lambda-cyhalothrine',      3,  25,  3500.00, 'bidon 1L',  5, 'Insecticide pyréthroïde polyvalent'),
('MAT-001', 'Pulvérisateur 15L',        4,  20,  8500.00, 'unité',     5, 'Pulvérisateur à dos avec pompe'),
('MAT-002', 'Houe manuelle renforcée',  4,  50,  1200.00, 'unité',    10, 'Manche long, lame inox traité'),
('MAT-003', 'Tuyau irrigation 50m',     4,  15,  6500.00, 'rouleau',   3, 'Diamètre 3/4 pouce, anti-UV'),
('ALI-001', 'Aliment poulet chair 50kg',5, 120,  7800.00, 'sac 50kg', 20, 'Farine complète, taux protéine 22%'),
('ALI-002', 'Concentré bovin laitier', 5,  60,  6200.00, 'sac 25kg', 10, 'Supplémentation pour vaches laitières'),
('ALI-003', 'Sel minéralisé bétail',    5,  80,   950.00, 'sac 10kg', 15, 'Apport minéraux et oligoéléments');
