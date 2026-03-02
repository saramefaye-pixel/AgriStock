package com.agristock.ui;

/**
 * AddProduitDialog.java — Fenêtre modale de saisie d'un nouveau produit
 *
 * Formulaire complet d'ajout comprenant :
 *   - Champs texte : référence, nom, description, unité
 *   - Champs numériques : quantité, prix, seuil d'alerte
 *   - JComboBox : sélection de la catégorie (chargée depuis la BDD)
 *   - Validation côté client avant envoi en base
 *
 * Retourne le produit saisi via getProduit() si l'utilisateur valide.
 */

import com.agristock.model.Produit;
import javax.swing.*;
import java.awt.*;
import java.util.Map;

public class AddProduitDialog extends JDialog {

    // ── Champs du formulaire ─────────────────────────────────────────────────
    private final JTextField     tfReference   = new JTextField(15);
    private final JTextField     tfNom         = new JTextField(25);
    private final JComboBox<String> cbCategorie = new JComboBox<>();
    private final JSpinner       spQuantite    = new JSpinner(new SpinnerNumberModel(0, 0, 99999, 1));
    private final JTextField     tfPrix        = new JTextField("0.00", 10);
    private final JTextField     tfUnite       = new JTextField("unité", 10);
    private final JSpinner       spSeuil       = new JSpinner(new SpinnerNumberModel(10, 0, 9999, 1));
    private final JTextArea      taDescription = new JTextArea(3, 30);

    // ── Résultat ─────────────────────────────────────────────────────────────
    private boolean confirmed = false;   // true si l'utilisateur a cliqué Valider
    private Produit produit;

    // Map des catégories : id → nom (pour retrouver l'id depuis la sélection)
    private final Map<Integer, String> categories;

    // ────────────────────────────────────────────────────────────────────────
    // Constructeur
    // ────────────────────────────────────────────────────────────────────────
    public AddProduitDialog(Frame parent, Map<Integer, String> categories) {
        super(parent, "Ajouter un produit", true);   // modal = true
        this.categories = categories;
        initUI();
        pack();
        setLocationRelativeTo(parent);
    }

    // ────────────────────────────────────────────────────────────────────────
    // Construction du formulaire
    // ────────────────────────────────────────────────────────────────────────
    private void initUI() {
        // Remplissage du JComboBox avec les catégories
        for (String nom : categories.values()) {
            cbCategorie.addItem(nom);
        }

        // ── Layout principal : GridBagLayout pour alignement précis ──────────
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(15, 15, 10, 15));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets  = new Insets(5, 5, 5, 5);
        gbc.anchor  = GridBagConstraints.WEST;
        gbc.fill    = GridBagConstraints.HORIZONTAL;

        // Méthode utilitaire pour ajouter une ligne label + champ
        int row = 0;
        addRow(form, gbc, row++, "Référence *",     tfReference);
        addRow(form, gbc, row++, "Nom *",           tfNom);
        addRow(form, gbc, row++, "Catégorie *",     cbCategorie);
        addRow(form, gbc, row++, "Quantité",        spQuantite);
        addRow(form, gbc, row++, "Prix unitaire *", tfPrix);
        addRow(form, gbc, row++, "Unité",           tfUnite);
        addRow(form, gbc, row++, "Seuil alerte",    spSeuil);

        // Description sur plusieurs lignes
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 1;
        form.add(new JLabel("Description"), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2; gbc.fill = GridBagConstraints.BOTH;
        taDescription.setLineWrap(true);
        taDescription.setWrapStyleWord(true);
        form.add(new JScrollPane(taDescription), gbc);

        // ── Boutons Valider / Annuler ─────────────────────────────────────────
        JButton btnValider  = new JButton("✔ Valider");
        JButton btnAnnuler  = new JButton("✕ Annuler");

        btnValider.addActionListener(e -> onValider());
        btnAnnuler.addActionListener(e -> dispose());

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 5));
        btnPanel.add(btnAnnuler);
        btnPanel.add(btnValider);

        // Touche Entrée → Valider
        getRootPane().setDefaultButton(btnValider);

        add(form,     BorderLayout.CENTER);
        add(btnPanel, BorderLayout.SOUTH);
    }

    /** Ajoute une ligne label + composant dans le GridBag */
    private void addRow(JPanel p, GridBagConstraints gbc, int row, String label, JComponent comp) {
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 1;
        gbc.fill  = GridBagConstraints.NONE;
        p.add(new JLabel(label), gbc);
        gbc.gridx = 1; gbc.gridwidth = 2;
        gbc.fill  = GridBagConstraints.HORIZONTAL;
        p.add(comp, gbc);
    }

    // ────────────────────────────────────────────────────────────────────────
    // Validation et construction du Produit
    // ────────────────────────────────────────────────────────────────────────
    private void onValider() {
        // ── Validation des champs obligatoires ────────────────────────────────
        String ref = tfReference.getText().trim();
        String nom = tfNom.getText().trim();
        String prixStr = tfPrix.getText().trim();

        if (ref.isEmpty() || nom.isEmpty() || prixStr.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Les champs Référence, Nom et Prix sont obligatoires.",
                "Champs manquants", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double prix;
        try {
            prix = Double.parseDouble(prixStr.replace(",", "."));
            if (prix < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this,
                "Le prix doit être un nombre positif.",
                "Prix invalide", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // ── Récupération de l'ID de la catégorie sélectionnée ────────────────
        int catIndex = cbCategorie.getSelectedIndex();
        int catId    = (int) categories.keySet().toArray()[catIndex];

        // ── Construction du Produit ───────────────────────────────────────────
        produit = new Produit();
        produit.setReference(ref);
        produit.setNom(nom);
        produit.setCategorieId(catId);
        produit.setQuantite((int) spQuantite.getValue());
        produit.setPrixUnitaire(prix);
        produit.setUnite(tfUnite.getText().trim());
        produit.setSeuilAlerte((int) spSeuil.getValue());
        produit.setDescription(taDescription.getText().trim());

        confirmed = true;
        dispose();   // Ferme la fenêtre et retourne le contrôle à MainFrame
    }

    // ── Accesseurs pour MainFrame ────────────────────────────────────────────

    /** @return true si l'utilisateur a cliqué sur "Valider" */
    public boolean isConfirmed() { return confirmed; }

    /** @return Produit saisi (valide seulement si isConfirmed() == true) */
    public Produit getProduit() { return produit; }
}
