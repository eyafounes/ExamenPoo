package tarification.service;

import java.util.Locale;

import tarification.domaine.Calcul;
import tarification.domaine.EtapeCalcul;
import tarification.domaine.LignePanier;
import tarification.domaine.Panier;

/**
 * Principe SRP : cette classe ne fait qu'une chose, mettre le ticket en forme.
 * Elle ne calcule aucun prix : elle lit le Panier et le Calcul déjà fait.
 */
public class AffichageTicket {

    private static final String TRAIT = "-".repeat(52);

    public static String formater(Panier panier, Calcul calcul) {
        StringBuilder ticket = new StringBuilder();
        ticket.append(TRAIT).append("\n");
        for (LignePanier ligne : panier.getLignes()) {
            ticket.append(String.format("%-32s x%-3d %14s\n",
                    ligne.getProduit().getNom(), ligne.getQuantite(), montant(ligne.sousTotal())));
        }
        ticket.append(String.format("%-37s %14s\n", "TOTAL BRUT", montant(panier.totalBrut())));
        for (EtapeCalcul etape : calcul.getEtapes()) {
            String signe = etape.getVariation() >= 0 ? "+" : "";
            ticket.append(String.format("  %-35s %14s\n", etape.getLibelle(), signe + montant(etape.getVariation())));
        }
        ticket.append(String.format("%-37s %14s\n", "TOTAL À PAYER", montant(calcul.getMontant())));
        ticket.append(TRAIT);
        return ticket.toString();
    }

    /** Un montant avec 3 décimales et l'unité : 98.770 DT */
    private static String montant(double valeur) {
        return String.format(Locale.ROOT, "%.3f DT", valeur);
    }
}
