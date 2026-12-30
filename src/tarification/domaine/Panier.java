package tarification.domaine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Le panier du client. Il sait additionner ses lignes (total brut),
 * mais il ne connaît ni les remises ni les taxes : c'est le rôle des règles.
 */
public class Panier {

    private final List<LignePanier> lignes = new ArrayList<>();

    public void ajouter(Produit produit, int quantite) {
        lignes.add(new LignePanier(produit, quantite));
    }

    /** Copie non modifiable : on ne peut ajouter un article qu'avec ajouter(). */
    public List<LignePanier> getLignes() {
        return Collections.unmodifiableList(new ArrayList<>(lignes));
    }

    public boolean estVide() {
        return lignes.isEmpty();
    }

    /** Prix de tous les articles, avant remises et taxes. */
    public double totalBrut() {
        double total = 0;
        for (LignePanier ligne : lignes) {
            total += ligne.sousTotal();
        }
        return Calcul.arrondir(total);
    }

    /** Prix brut des articles d'une seule catégorie (0 si aucun). */
    public double sousTotal(Categorie categorie) {
        double total = 0;
        for (LignePanier ligne : lignes) {
            if (ligne.getProduit().getCategorie() == categorie) {
                total += ligne.sousTotal();
            }
        }
        return Calcul.arrondir(total);
    }

    /** Nombre total d'articles. Ex. : 2 livres + 3 cafés = 5. */
    public int quantiteTotale() {
        int total = 0;
        for (LignePanier ligne : lignes) {
            total += ligne.getQuantite();
        }
        return total;
    }
}
