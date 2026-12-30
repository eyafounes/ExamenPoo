package tarification.service;

import tarification.domaine.Calcul;
import tarification.domaine.Panier;
import tarification.regles.RegleTarif;

/**
 * La "caisse" : calcule le prix final d'un panier.
 * Principe DIP : elle ne connaît que l'interface RegleTarif.
 * La politique de prix lui est donnée par le constructeur.
 */
public class MoteurTarification {

    private final RegleTarif politique;

    public MoteurTarification(RegleTarif politique) {
        if (politique == null) {
            throw new IllegalArgumentException("Le moteur a besoin d'une politique de prix");
        }
        this.politique = politique;
    }

    /** Part du total brut du panier et applique toute la politique de prix. */
    public Calcul simuler(Panier panier) {
        if (panier.estVide()) {
            return Calcul.depart(0); // panier vide : 0 DT, inutile d'appliquer les règles
        }
        return politique.appliquer(panier, Calcul.depart(panier.totalBrut()));
    }
}
