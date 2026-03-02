package com.agristock.dao;

import java.sql.*;
import java.util.*;

public class MouvementDAO {

    // Enregistre un mouvement et met à jour la quantité du produit
    public boolean enregistrer(int produitId, String type, int quantite, String motif) throws SQLException {
        Connection conn = DBConnection.getInstance();
        conn.setAutoCommit(false);
        try {
            // 1. Insérer le mouvement
            PreparedStatement ps1 = conn.prepareStatement(
                "INSERT INTO mouvements (produit_id, type_mouvement, quantite, motif) VALUES (?,?,?,?)");
            ps1.setInt(1, produitId);
            ps1.setString(2, type);
            ps1.setInt(3, quantite);
            ps1.setString(4, motif);
            ps1.executeUpdate();

            // 2. Mettre à jour la quantité du produit
            String op = type.equals("ENTREE") ? "+" : "-";
            PreparedStatement ps2 = conn.prepareStatement(
                "UPDATE produits SET quantite = quantite " + op + " ? WHERE id = ?");
            ps2.setInt(1, quantite);
            ps2.setInt(2, produitId);
            ps2.executeUpdate();

            conn.commit();
            return true;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    // Historique des mouvements avec nom du produit
    public List<Map<String,Object>> getHistorique() throws SQLException {
        List<Map<String,Object>> list = new ArrayList<>();
        String sql = "SELECT m.*, p.nom as produit_nom, p.unite " +
                     "FROM mouvements m JOIN produits p ON m.produit_id = p.id " +
                     "ORDER BY m.created_at DESC LIMIT 50";
        try (Statement st = DBConnection.getInstance().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Map<String,Object> row = new LinkedHashMap<>();
                row.put("id", rs.getInt("id"));
                row.put("produitId", rs.getInt("produit_id"));
                row.put("produitNom", rs.getString("produit_nom"));
                row.put("unite", rs.getString("unite"));
                row.put("type", rs.getString("type_mouvement"));
                row.put("quantite", rs.getInt("quantite"));
                row.put("motif", rs.getString("motif"));
                row.put("date", rs.getString("created_at"));
                list.add(row);
            }
        }
        return list;
    }

    // Statistiques par produit
    public List<Map<String,Object>> getStats() throws SQLException {
        List<Map<String,Object>> list = new ArrayList<>();
        String sql = "SELECT p.id, p.nom, p.quantite, p.seuil_alerte, p.prix_unitaire, c.nom as categorie, " +
                     "COALESCE(SUM(CASE WHEN m.type_mouvement='ENTREE' THEN m.quantite ELSE 0 END),0) as total_entrees, " +
                     "COALESCE(SUM(CASE WHEN m.type_mouvement='SORTIE' THEN m.quantite ELSE 0 END),0) as total_sorties " +
                     "FROM produits p " +
                     "JOIN categories c ON p.categorie_id = c.id " +
                     "LEFT JOIN mouvements m ON p.id = m.produit_id " +
                     "GROUP BY p.id ORDER BY total_sorties DESC";
        try (Statement st = DBConnection.getInstance().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Map<String,Object> row = new LinkedHashMap<>();
                row.put("id", rs.getInt("id"));
                row.put("nom", rs.getString("nom"));
                row.put("categorie", rs.getString("categorie"));
                row.put("quantite", rs.getInt("quantite"));
                row.put("seuilAlerte", rs.getInt("seuil_alerte"));
                row.put("prixUnitaire", rs.getDouble("prix_unitaire"));
                row.put("totalEntrees", rs.getInt("total_entrees"));
                row.put("totalSorties", rs.getInt("total_sorties"));
                list.add(row);
            }
        }
        return list;
    }
}
