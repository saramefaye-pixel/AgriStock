package com.agristock.dao;

/**
 * ProduitDAO.java — Couche d'accès aux données (Data Access Object)
 *
 * Implémente toutes les opérations JDBC sur la table `produits` :
 *   - findAll()        → Afficher tous les enregistrements  (obligatoire)
 *   - search(keyword)  → Recherche par mot-clé              (obligatoire)
 *   - insert(produit)  → Ajouter un enregistrement          (obligatoire)
 *   - delete(id)       → Supprimer un enregistrement        (obligatoire)
 *   - findCategories() → Charger les catégories pour le formulaire
 *
 * Utilise des PreparedStatement pour prévenir les injections SQL.
 */

import com.agristock.model.Produit;
import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ProduitDAO {

    // ── Requêtes SQL préparées ───────────────────────────────────────────────

    /** Jointure avec categories pour afficher le nom de la catégorie */
    private static final String SQL_FIND_ALL =
        "SELECT p.*, c.nom AS cat_nom " +
        "FROM produits p JOIN categories c ON p.categorie_id = c.id " +
        "ORDER BY c.nom, p.nom";

    /** Recherche multi-colonnes insensible à la casse */
    private static final String SQL_SEARCH =
        "SELECT p.*, c.nom AS cat_nom " +
        "FROM produits p JOIN categories c ON p.categorie_id = c.id " +
        "WHERE p.nom LIKE ? OR p.reference LIKE ? OR c.nom LIKE ? OR p.description LIKE ? " +
        "ORDER BY p.nom";

    private static final String SQL_INSERT =
        "INSERT INTO produits (reference, nom, categorie_id, quantite, prix_unitaire, unite, seuil_alerte, description) " +
        "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_DELETE =
        "DELETE FROM produits WHERE id = ?";

    private static final String SQL_CATEGORIES =
        "SELECT id, nom FROM categories ORDER BY nom";

    // ────────────────────────────────────────────────────────────────────────
    // Méthode utilitaire : convertit un ResultSet en objet Produit
    // ────────────────────────────────────────────────────────────────────────
    private Produit mapRow(ResultSet rs) throws SQLException {
        return new Produit(
            rs.getInt("id"),
            rs.getString("reference"),
            rs.getString("nom"),
            rs.getInt("categorie_id"),
            rs.getString("cat_nom"),
            rs.getInt("quantite"),
            rs.getDouble("prix_unitaire"),
            rs.getString("unite"),
            rs.getInt("seuil_alerte"),
            rs.getString("description")
        );
    }

    // ────────────────────────────────────────────────────────────────────────
    // OPÉRATION 1 : Afficher tous les enregistrements
    // ────────────────────────────────────────────────────────────────────────
    /**
     * Récupère l'intégralité de l'inventaire.
     *
     * @return Liste de tous les produits triés par catégorie puis par nom
     * @throws SQLException en cas d'erreur base de données
     */
    public List<Produit> findAll() throws SQLException {
        List<Produit> liste = new ArrayList<>();
        try (Statement st = DBConnection.getInstance().createStatement();
             ResultSet rs = st.executeQuery(SQL_FIND_ALL)) {
            while (rs.next()) {
                liste.add(mapRow(rs));
            }
        }
        return liste;
    }

    // ────────────────────────────────────────────────────────────────────────
    // OPÉRATION 2 : Rechercher par mot-clé
    // ────────────────────────────────────────────────────────────────────────
    /**
     * Recherche fulltext sur nom, référence, catégorie et description.
     * Utilise PreparedStatement avec wildcards pour éviter les injections SQL.
     *
     * @param keyword Mot-clé à rechercher (peut être vide → retourne tout)
     * @return Liste filtrée des produits correspondants
     */
    public List<Produit> search(String keyword) throws SQLException {
        if (keyword == null || keyword.isBlank()) {
            return findAll();
        }
        String pattern = "%" + keyword.trim() + "%";
        List<Produit> liste = new ArrayList<>();
        try (PreparedStatement ps = DBConnection.getInstance().prepareStatement(SQL_SEARCH)) {
            // Le même pattern est appliqué aux 4 colonnes de recherche
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            ps.setString(4, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(mapRow(rs));
                }
            }
        }
        return liste;
    }

    // ────────────────────────────────────────────────────────────────────────
    // OPÉRATION 3 : Ajouter un enregistrement
    // ────────────────────────────────────────────────────────────────────────
    /**
     * Insère un nouveau produit dans la base de données.
     * Utilise RETURN_GENERATED_KEYS pour récupérer l'ID auto-généré.
     *
     * @param p Produit à insérer (id ignoré)
     * @return true si l'insertion a réussi
     */
    public boolean insert(Produit p) throws SQLException {
        try (PreparedStatement ps = DBConnection.getInstance()
                .prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getReference());
            ps.setString(2, p.getNom());
            ps.setInt(3, p.getCategorieId());
            ps.setInt(4, p.getQuantite());
            ps.setDouble(5, p.getPrixUnitaire());
            ps.setString(6, p.getUnite());
            ps.setInt(7, p.getSeuilAlerte());
            ps.setString(8, p.getDescription());

            int rows = ps.executeUpdate();

            // Récupération de l'ID généré pour confirmation
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        p.setId(keys.getInt(1));
                        System.out.println("[DAO] Produit inséré, ID=" + p.getId());
                    }
                }
                return true;
            }
        }
        return false;
    }

    // ────────────────────────────────────────────────────────────────────────
    // OPÉRATION 4 : Supprimer un enregistrement
    // ────────────────────────────────────────────────────────────────────────
    /**
     * Supprime un produit par son identifiant primaire.
     *
     * @param id Identifiant du produit à supprimer
     * @return true si la suppression a affecté au moins une ligne
     */
    public boolean delete(int id) throws SQLException {
        try (PreparedStatement ps = DBConnection.getInstance().prepareStatement(SQL_DELETE)) {
            ps.setInt(1, id);
            int rows = ps.executeUpdate();
            System.out.println("[DAO] Suppression produit id=" + id + ", lignes=" + rows);
            return rows > 0;
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // Méthode auxiliaire : charger les catégories pour le formulaire
    // ────────────────────────────────────────────────────────────────────────
    /**
     * @return Map<id, nom> des catégories pour remplir un JComboBox
     */
    public Map<Integer, String> findCategories() throws SQLException {
        Map<Integer, String> cats = new LinkedHashMap<>();
        try (Statement st = DBConnection.getInstance().createStatement();
             ResultSet rs = st.executeQuery(SQL_CATEGORIES)) {
            while (rs.next()) {
                cats.put(rs.getInt("id"), rs.getString("nom"));
            }
        }
        return cats;
    }
    public boolean updateSeuil(int id, int seuil) throws java.sql.SQLException {
        try (java.sql.PreparedStatement ps = DBConnection.getInstance().prepareStatement("UPDATE produits SET seuil_alerte=? WHERE id=?")) {
            ps.setInt(1, seuil); ps.setInt(2, id); return ps.executeUpdate()>0;
        }
    }
}
// MÉTHODE AJOUTÉE — Mise à jour du seuil d'alerte
