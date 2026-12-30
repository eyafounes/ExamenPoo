package tarification.regles;

import java.util.ArrayList;
import java.util.List;

import tarification.domaine.Calcul;
import tarification.domaine.Panier;

/**
 * Pattern COMPOSITE : une règle qui CONTIENT plusieurs règles
 * et les applique TOUTES, l'une après l'autre (règles cumulables).
 * Comme elle est elle-même une RegleTarif, on peut la mettre dans une autre règle composite.
 */
public class SequenceRegles implements RegleTarif {

    private final List<RegleTarif> regles;

    public SequenceRegles(List<RegleTarif> regles) {
        this.regles = new ArrayList<>(regles); // copie : la liste ne peut plus être modifiée de l'extérieur
    }

    @Override
    public Calcul appliquer(Panier panier, Calcul calcul) {
        Calcul resultat = calcul;
        for (RegleTarif regle : regles) {
            resultat = regle.appliquer(panier, resultat); // le résultat d'une règle est l'entrée de la suivante
        }
        return resultat;
    }
}
