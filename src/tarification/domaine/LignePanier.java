package tarification.domaine;

/** Une ligne du panier : un produit et sa quantité. */
public class LignePanier {

    private final Produit produit;
    private final int quantite;

    public LignePanier(Produit produit, int quantite) {
        if (quantite <= 0) {
            throw new IllegalArgumentException("La quantité doit être supérieure à 0 : " + quantite);
        }
        this.produit = produit;
        this.quantite = quantite;
    }

    public Produit getProduit() {
        return produit;
    }

    public int getQuantite() {
        return quantite;
    }

    public double sousTotal() {
        return Calcul.arrondir(produit.getPrixUnitaire() * quantite);
    }
}
