package com.agristock.model;

public class Produit {
    private int id;
    private String reference;
    private String nom;
    private int categorieId;
    private String categorieNom;
    private int quantite;
    private double prixUnitaire;
    private String unite;
    private int seuilAlerte;
    private String description;

    public Produit(int id, String reference, String nom, int categorieId,
                   String categorieNom, int quantite, double prixUnitaire,
                   String unite, int seuilAlerte, String description) {
        this.id=id; this.reference=reference; this.nom=nom;
        this.categorieId=categorieId; this.categorieNom=categorieNom;
        this.quantite=quantite; this.prixUnitaire=prixUnitaire;
        this.unite=unite; this.seuilAlerte=seuilAlerte; this.description=description;
    }

    public Produit() {}

    public int getId() { return id; }
    public String getReference() { return reference; }
    public String getNom() { return nom; }
    public int getCategorieId() { return categorieId; }
    public String getCategorieNom() { return categorieNom; }
    public int getQuantite() { return quantite; }
    public double getPrixUnitaire() { return prixUnitaire; }
    public String getUnite() { return unite; }
    public int getSeuilAlerte() { return seuilAlerte; }
    public String getDescription() { return description; }

    public void setId(int id) { this.id=id; }
    public void setReference(String r) { this.reference=r; }
    public void setNom(String n) { this.nom=n; }
    public void setCategorieId(int c) { this.categorieId=c; }
    public void setCategorieNom(String n) { this.categorieNom=n; }
    public void setQuantite(int q) { this.quantite=q; }
    public void setPrixUnitaire(double p) { this.prixUnitaire=p; }
    public void setUnite(String u) { this.unite=u; }
    public void setSeuilAlerte(int s) { this.seuilAlerte=s; }
    public void setDescription(String d) { this.description=d; }

    public boolean isStockBas() { return quantite <= seuilAlerte; }
}
