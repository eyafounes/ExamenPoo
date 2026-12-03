package tarification.service;

import tarification.domaine.Calcul;
import tarification.domaine.EtapeCalcul;
import tarification.domaine.LignePanier;
import tarification.domaine.Panier;

/** Principe SRP : cette classe ne fait qu'une chose, afficher le ticket. */
public class AffichageTicket {

    public static String formater(Panier panier, Calcul calcul) {
        StringBuilder ticket = new StringBuilder();
        ticket.append("----------------------------------------------\n");
        for (LignePanier ligne : panier.getLignes()) {
            ticket.append(String.format("%-25s x%-3d %14s%n",
                    ligne.getProduit().getNom(), ligne.getQuantite(), Calcul.format(ligne.sousTotal())));
        }
        ticket.append(String.format("%-30s %14s%n", "TOTAL BRUT", Calcul.format(panier.totalBrut())));
        for (EtapeCalcul etape : calcul.getEtapes()) {
            String signe = etape.getVariation() >= 0 ? "+" : "";
            ticket.append(String.format("  %-28s %14s%n", etape.getLibelle(), signe + Calcul.format(etape.getVariation())));
        }
        ticket.append(String.format("%-30s %14s%n", "TOTAL À PAYER", Calcul.format(calcul.getMontant())));
        ticket.append("----------------------------------------------");
        return ticket.toString();
    }
}