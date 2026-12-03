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
 * Assemblage : le seul endroit qui crée les objets concrets (new).
 * 1. lit les promos du fichier (Factory)
 * 2. construit la politique (Builder + Composite)
 * 3. la donne au moteur (DIP)
 * 4. simule des paniers et affiche les tickets
 */
public class Main {

    public static void main(String[] args) throws IOException {
        // 1. Les promos de la semaine, lues dans le fichier (Factory)
        List<String> lignes = Files.readAllLines(Path.of("promotions.txt"));
        List<RegleTarif> promotions = new FabriqueRegles().creerToutes(lignes);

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
        Produit livre = new Produit("L01", "Clean Code", Categorie.LIVRE, 85);
        Produit cafe = new Produit("A01", "Café 250 g", Categorie.ALIMENTAIRE, 12.5);
        Produit laptop = new Produit("E01", "Laptop 15 pouces", Categorie.ELECTRONIQUE, 2890);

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