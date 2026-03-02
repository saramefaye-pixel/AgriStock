package com.agristock.ui;

/**
 * MainFrame.java — Fenêtre principale de l'application AgriStock
 *
 * Point d'entrée Swing de l'application.
 * Architecture de la fenêtre :
 *   ┌─────────────────────────────────────────────┐
 *   │  Barre de titre + MenuBar                   │
 *   ├─────────────────────────────────────────────┤
 *   │  Toolbar : [Actualiser] [Rechercher...]      │
 *   ├─────────────────────────────────────────────┤
 *   │  JTable (inventaire scrollable)             │
 *   ├─────────────────────────────────────────────┤
 *   │  Barre de statut : nb produits + alertes    │
 *   └─────────────────────────────────────────────┘
 *
 * Utilise FlatLaf pour un rendu moderne sur toutes les plateformes.
 */

import com.agristock.dao.DBConnection;
import com.agristock.dao.ProduitDAO;
import com.agristock.model.Produit;
import com.formdev.flatlaf.FlatDarkLaf;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

public class MainFrame extends JFrame {

    // ── DAO et données ───────────────────────────────────────────────────────
    private final ProduitDAO dao = new ProduitDAO();
    private List<Produit> produits;

    // ── Composants Swing ─────────────────────────────────────────────────────
    private JTable          table;
    private ProduitTableModel tableModel;
    private JTextField      searchField;
    private JLabel          statusLabel;

    // ── Colonnes du JTable ───────────────────────────────────────────────────
    static final String[] COLUMNS = {
        "ID", "Référence", "Nom du produit", "Catégorie",
        "Quantité", "Unité", "Prix unitaire (FCFA)", "Seuil alerte"
    };

    // ────────────────────────────────────────────────────────────────────────
    // Constructeur
    // ────────────────────────────────────────────────────────────────────────
    public MainFrame() {
        super("🌾 AgriStock — Inventaire Magasin Agricole");
        initUI();
        loadData();  // Chargement initial depuis la BDD
    }

    // ────────────────────────────────────────────────────────────────────────
    // Construction de l'interface graphique
    // ────────────────────────────────────────────────────────────────────────
    private void initUI() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 700);
        setMinimumSize(new Dimension(800, 500));
        setLocationRelativeTo(null);                // Centrer sur l'écran

        // Nettoyage de la connexion à la fermeture
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {  }
        });

        setJMenuBar(buildMenuBar());
        add(buildToolbar(), BorderLayout.NORTH);
        add(buildTablePanel(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
    }

    // ── Barre de menus ───────────────────────────────────────────────────────
    private JMenuBar buildMenuBar() {
        JMenuBar mb = new JMenuBar();

        JMenu mFichier = new JMenu("Fichier");
        JMenuItem miQuitter = new JMenuItem("Quitter");
        miQuitter.addActionListener(e -> {  System.exit(0); });
        mFichier.add(miQuitter);

        JMenu mProduit = new JMenu("Produit");
        JMenuItem miAjouter = new JMenuItem("Ajouter un produit…");
        miAjouter.addActionListener(e -> openAddDialog());
        JMenuItem miSupprimer = new JMenuItem("Supprimer la sélection");
        miSupprimer.addActionListener(e -> deleteSelected());
        mProduit.add(miAjouter);
        mProduit.add(miSupprimer);

        JMenu mAide = new JMenu("Aide");
        JMenuItem miAPropos = new JMenuItem("À propos");
        miAPropos.addActionListener(e -> JOptionPane.showMessageDialog(this,
            "AgriStock v1.0\nGestion d'inventaire agricole\nMini-Projet JDBC + Swing",
            "À propos", JOptionPane.INFORMATION_MESSAGE));
        mAide.add(miAPropos);

        mb.add(mFichier);
        mb.add(mProduit);
        mb.add(mAide);
        return mb;
    }

    // ── Barre d'outils ───────────────────────────────────────────────────────
    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));

        JButton btnRefresh = new JButton("↺ Actualiser");
        btnRefresh.addActionListener(e -> loadData());

        JButton btnAdd = new JButton("＋ Ajouter");
        btnAdd.addActionListener(e -> openAddDialog());

        JButton btnDelete = new JButton("✕ Supprimer");
        btnDelete.addActionListener(e -> deleteSelected());

        searchField = new JTextField(20);
        searchField.putClientProperty("JTextField.placeholderText", "Rechercher…");
        // Recherche en temps réel à chaque frappe
        searchField.getDocument().addDocumentListener(
            new javax.swing.event.DocumentListener() {
                public void insertUpdate(javax.swing.event.DocumentEvent e) { doSearch(); }
                public void removeUpdate(javax.swing.event.DocumentEvent e) { doSearch(); }
                public void changedUpdate(javax.swing.event.DocumentEvent e) { doSearch(); }
            }
        );

        JButton btnSearch = new JButton("🔍 Rechercher");
        btnSearch.addActionListener(e -> doSearch());

        bar.add(btnRefresh);
        bar.add(new JSeparator(SwingConstants.VERTICAL));
        bar.add(btnAdd);
        bar.add(btnDelete);
        bar.add(new JSeparator(SwingConstants.VERTICAL));
        bar.add(new JLabel("Recherche :"));
        bar.add(searchField);
        bar.add(btnSearch);

        return bar;
    }

    // ── Panneau du tableau ───────────────────────────────────────────────────
    private JScrollPane buildTablePanel() {
        tableModel = new ProduitTableModel();
        table = new JTable(tableModel);

        // Personnalisation visuelle du tableau
        table.setRowHeight(28);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);           // Tri par clic sur entête
        table.getTableHeader().setReorderingAllowed(false);

        // Colonne ID cachée (utilisée en interne, pas utile à l'utilisateur)
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        table.getColumnModel().getColumn(0).setWidth(0);

        // Rendu personnalisé : ligne rouge si stock bas
        table.setDefaultRenderer(Object.class, new StockAlertRenderer());

        return new JScrollPane(table);
    }

    // ── Barre de statut ──────────────────────────────────────────────────────
    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 3));
        statusLabel = new JLabel("Prêt");
        bar.add(statusLabel);
        bar.setBorder(BorderFactory.createEtchedBorder());
        return bar;
    }

    // ────────────────────────────────────────────────────────────────────────
    // Chargement / Rafraîchissement des données
    // ────────────────────────────────────────────────────────────────────────
    private void loadData() {
        try {
            produits = dao.findAll();
            tableModel.setProduits(produits);
            updateStatus();
        } catch (SQLException e) {
            showError("Erreur de chargement", e);
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // Recherche par mot-clé
    // ────────────────────────────────────────────────────────────────────────
    private void doSearch() {
        try {
            String keyword = searchField.getText();
            produits = dao.search(keyword);
            tableModel.setProduits(produits);
            updateStatus();
        } catch (SQLException e) {
            showError("Erreur de recherche", e);
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // Suppression de l'enregistrement sélectionné
    // ────────────────────────────────────────────────────────────────────────
    private void deleteSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez un produit à supprimer.",
                    "Aucune sélection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        // Conversion indice vue → indice modèle (important si tri actif)
        int modelRow = table.convertRowIndexToModel(viewRow);
        Produit p = tableModel.getProduitAt(modelRow);

        int confirm = JOptionPane.showConfirmDialog(this,
            "Supprimer le produit « " + p.getNom() + " » ?",
            "Confirmation suppression", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                if (dao.delete(p.getId())) {
                    loadData();
                    statusLabel.setText("Produit « " + p.getNom() + " » supprimé.");
                }
            } catch (SQLException e) {
                showError("Erreur de suppression", e);
            }
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // Ouverture du dialogue d'ajout
    // ────────────────────────────────────────────────────────────────────────
    private void openAddDialog() {
        try {
            Map<Integer, String> categories = dao.findCategories();
            AddProduitDialog dialog = new AddProduitDialog(this, categories);
            dialog.setVisible(true);
            if (dialog.isConfirmed()) {
                Produit nouveau = dialog.getProduit();
                if (dao.insert(nouveau)) {
                    loadData();
                    statusLabel.setText("Produit « " + nouveau.getNom() + " » ajouté (ID=" + nouveau.getId() + ").");
                }
            }
        } catch (SQLException e) {
            showError("Erreur d'ajout", e);
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // Mise à jour de la barre de statut
    // ────────────────────────────────────────────────────────────────────────
    private void updateStatus() {
        long alertes = produits.stream().filter(Produit::isStockBas).count();
        statusLabel.setText(String.format(
            "%d produit(s) affiché(s)%s",
            produits.size(),
            alertes > 0 ? "  ⚠ " + alertes + " stock(s) bas" : ""
        ));
    }

    // ────────────────────────────────────────────────────────────────────────
    // Utilitaire : affichage d'erreur
    // ────────────────────────────────────────────────────────────────────────
    private void showError(String title, Exception e) {
        e.printStackTrace();
        JOptionPane.showMessageDialog(this,
            title + " :\n" + e.getMessage(), title, JOptionPane.ERROR_MESSAGE);
    }

    // ────────────────────────────────────────────────────────────────────────
    // POINT D'ENTRÉE — main()
    // ────────────────────────────────────────────────────────────────────────
    public static void main(String[] args) {
        // Application du thème FlatLaf sombre avant toute création de composant
        try {
            FlatDarkLaf.setup();
        } catch (Exception e) {
            System.err.println("FlatLaf indisponible, thème système utilisé.");
        }

        // Lancement sur l'Event Dispatch Thread (thread Swing dédié)
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}
