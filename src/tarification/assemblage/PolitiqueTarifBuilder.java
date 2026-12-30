package tarification.assemblage;

import java.util.ArrayList;
import java.util.List;

import tarification.regles.MeilleureOffre;
import tarification.regles.RegleTarif;
import tarification.regles.SequenceRegles;
import tarification.regles.Taxe;

/**
 * Pattern BUILDER : construit la politique de prix étape par étape.
 * Il garantit l'ordre REMISES puis TAXES, quel que soit l'ordre des appels.
 * Ex. : (200 - 100) x 1.10 = 110 (bon) au lieu de 200 x 1.10 - 100 = 120 (faux).
 */
public class PolitiqueTarifBuilder {

    private final List<RegleTarif> remises = new ArrayList<>();
    private final List<RegleTarif> taxes = new ArrayList<>();

    public PolitiqueTarifBuilder remise(RegleTarif remise) {
        remises.add(remise);
        return this; // renvoie le builder : on peut enchaîner les appels
    }

    public PolitiqueTarifBuilder remises(List<RegleTarif> liste) {
        remises.addAll(liste);
        return this;
    }

    /** Offres non cumulables : seule la plus avantageuse sera appliquée. */
    public PolitiqueTarifBuilder meilleureOffreParmi(List<RegleTarif> offres) {
        remises.add(new MeilleureOffre(offres));
        return this;
    }

    public PolitiqueTarifBuilder taxe(String nom, double taux) {
        taxes.add(new Taxe(nom, taux));
        return this;
    }

    public RegleTarif construire() {
        if (remises.isEmpty() && taxes.isEmpty()) {
            throw new IllegalStateException("Politique vide : ajoutez au moins une règle");
        }
        List<RegleTarif> ordre = new ArrayList<>(remises); // d'abord les remises
        ordre.addAll(taxes);                                // puis les taxes
        return new SequenceRegles(ordre);
    }
}
