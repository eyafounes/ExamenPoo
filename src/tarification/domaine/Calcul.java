package tarification.domaine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Le calcul en cours : le montant actuel et la liste des étapes qui y ont mené.
 * Classe IMMUABLE : avec() ne modifie pas l'objet, elle renvoie un nouveau Calcul.
 * C'est ce qui permet à MeilleureOffre d'essayer plusieurs offres à partir du même calcul.
 */
public class Calcul {

    private final double montant;
    private final List<EtapeCalcul> etapes;

    // private : on passe par depart() ou avec() pour créer un Calcul
    private Calcul(double montant, List<EtapeCalcul> etapes) {
        this.montant = montant;
        this.etapes = etapes;
    }

    /** Le point de départ : le total brut du panier, sans aucune étape. */
    public static Calcul depart(double totalBrut) {
        return new Calcul(arrondir(totalBrut), new ArrayList<>());
    }

    /** Renvoie un nouveau Calcul avec ce montant, et une étape de plus dans la trace. */
    public Calcul avec(double nouveauMontant, String libelle) {
        double nouveau = arrondir(nouveauMontant);
        double variation = arrondir(nouveau - montant);

        List<EtapeCalcul> nouvellesEtapes = new ArrayList<>(etapes);
        nouvellesEtapes.add(new EtapeCalcul(libelle, variation, nouveau));

        return new Calcul(nouveau, nouvellesEtapes);
    }

    public double getMontant() {
        return montant;
    }

    public List<EtapeCalcul> getEtapes() {
        return Collections.unmodifiableList(new ArrayList<>(etapes));
    }

    /** Arrondit à 3 décimales : 1 dinar = 1000 millimes. */
    public static double arrondir(double m) {
        return Math.round(m * 1000) / 1000.0;
    }
}
