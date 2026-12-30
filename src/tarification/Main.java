package tarification;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import tarification.assemblage.FabriqueRegles;
import tarification.assemblage.PolitiqueTarifBuilder;
import tarification.domaine.Categorie;
import tarification.domaine.Panier;
import tarification.domaine.Produit;
import tarification.regles.RegleTarif;
import tarification.regles.RemiseFixe;
import tarification.regles.RemiseGlobale;
import tarification.service.AffichageTicket;
import tarification.service.MoteurTarification;

/**
 * Assemblage : avec le Builder et la Fabrique, le seul endroit qui crée des règles concrètes (new).
 * Le moteur, lui, ne fait jamais new d'une règle (DIP).
 * 1. lit les promos du fichier (Factory)
 * 2. construit la politique (Builder + Composite)
 * 3. la donne au moteur (DIP)
 * 4. simule des paniers et affiche les tickets
 */
public class Main {

    public static void main(String[] args) {
        // 1. Les promos de la semaine, lues dans le fichier (Factory)
        List<RegleTarif> promotions;
        try {
            List<String> lignes = Files.readAllLines(Path.of("promotions.txt"));
            promotions = new FabriqueRegles().creerToutes(lignes);
        } catch (IOException e) {
            System.out.println("Fichier promotions.txt introuvable : lancez le programme depuis le dossier du projet.");
            return;
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur dans promotions.txt : " + e.getMessage());
            return;
        }

        // 2. La politique complète (Builder)
        RegleTarif politique = new PolitiqueTarifBuilder()
                .taxe("TVA", 19)                    // appelée en premier exprès : le Builder la remet à la fin
                .remises(promotions)
                .meilleureOffreParmi(List.of(       // offre de bienvenue : -5 % OU -10 DT, la meilleure
                        new RemiseGlobale(5),
                        new RemiseFixe(10)))
                .construire();

        // 3. Le moteur reçoit la politique (DIP)
        MoteurTarification moteur = new MoteurTarification(politique);

        // 4. Deux paniers
        Produit livre = new Produit("L01", "Les Misérables - Victor Hugo", Categorie.LIVRE, 85);
        Produit cafe = new Produit("A01", "Café arabica moulu 250 g", Categorie.ALIMENTAIRE, 12.5);
        Produit laptop = new Produit("E01", "Ordinateur portable 15,6 pouces", Categorie.ELECTRONIQUE, 2890);

        Panier petitPanier = new Panier();
        petitPanier.ajouter(livre, 1);
        petitPanier.ajouter(cafe, 2);

        Panier grosPanier = new Panier();
        grosPanier.ajouter(laptop, 1);
        grosPanier.ajouter(livre, 2);
        grosPanier.ajouter(cafe, 4);

        System.out.println("Promotions chargées : " + promotions.size());
        System.out.println("\nSimulation 1 - petit panier");
        System.out.println(AffichageTicket.formater(petitPanier, moteur.simuler(petitPanier)));
        System.out.println("\nSimulation 2 - gros panier (promo conditionnelle déclenchée)");
        System.out.println(AffichageTicket.formater(grosPanier, moteur.simuler(grosPanier)));
    }
}
