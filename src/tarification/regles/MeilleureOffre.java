package tarification.regles;

import java.util.ArrayList;
import java.util.List;

import tarification.domaine.Calcul;
import tarification.domaine.Panier;

/**
 * Pattern COMPOSITE : une règle qui CONTIENT plusieurs offres NON cumulables.
 * Elle les essaie toutes sur le même calcul et garde la plus avantageuse pour le client.
 */
public class MeilleureOffre implements RegleTarif {

    private final List<RegleTarif> candidates;

    public MeilleureOffre(List<RegleTarif> candidates) {
        if (candidates.isEmpty()) {
            throw new IllegalArgumentException("MeilleureOffre : il faut au moins une offre");
        }
        this.candidates = new ArrayList<>(candidates);
    }

    @Override
    public Calcul appliquer(Panier panier, Calcul calcul) {
        Calcul meilleur = null;
        for (RegleTarif offre : candidates) {
            Calcul essai = offre.appliquer(panier, calcul); // chaque offre part du MÊME calcul (Calcul est immuable)
            if (meilleur == null || essai.getMontant() < meilleur.getMontant()) {
                meilleur = essai;
            }
        }
        return meilleur;
    }
}
