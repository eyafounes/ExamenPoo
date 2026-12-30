package tarification.regles;

import java.util.function.Predicate;

import tarification.domaine.Calcul;
import tarification.domaine.Panier;

/**
 * Pattern DECORATOR : enveloppe une règle existante et ne l'applique
 * que si une condition sur le panier est vraie.
 * Ex. : "-100 DT seulement si le panier vaut au moins 1000 DT".
 * La règle enveloppée n'est pas modifiée.
 */
public class PromoConditionnelle implements RegleTarif {

    private final Predicate<Panier> condition;
    private final RegleTarif promo;

    public PromoConditionnelle(Predicate<Panier> condition, RegleTarif promo) {
        if (condition == null || promo == null) {
            throw new IllegalArgumentException("PromoConditionnelle : condition et promo obligatoires");
        }
        this.condition = condition;
        this.promo = promo;
    }

    @Override
    public Calcul appliquer(Panier panier, Calcul calcul) {
        if (condition.test(panier)) {
            return promo.appliquer(panier, calcul); // condition vraie : on applique la promo enveloppée
        }
        return calcul;                              // condition fausse : le prix ne change pas
    }
}
