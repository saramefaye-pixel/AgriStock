package com.agristock.ui;
import com.agristock.model.Produit;
import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;
public class ProduitTableModel extends AbstractTableModel {
    private List<Produit> produits = new ArrayList<>();
    @Override public int getRowCount() { return produits.size(); }
    @Override public int getColumnCount() { return MainFrame.COLUMNS.length; }
    @Override public String getColumnName(int col) { return MainFrame.COLUMNS[col]; }
    @Override public Object getValueAt(int row, int col) {
        Produit p = produits.get(row);
        return switch (col) {
            case 0 -> p.getId(); case 1 -> p.getReference(); case 2 -> p.getNom();
            case 3 -> p.getCategorieNom(); case 4 -> p.getQuantite(); case 5 -> p.getUnite();
            case 6 -> String.format("%.0f", p.getPrixUnitaire()); case 7 -> p.getSeuilAlerte();
            default -> "";
        };
    }
    @Override public Class<?> getColumnClass(int col) {
        return (col==0||col==4||col==7) ? Integer.class : String.class;
    }
    @Override public boolean isCellEditable(int r, int c) { return false; }
    public void setProduits(List<Produit> p) { this.produits = p!=null?p:new ArrayList<>(); fireTableDataChanged(); }
    public Produit getProduitAt(int row) { return produits.get(row); }
}
