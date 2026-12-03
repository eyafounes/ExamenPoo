package tarification;

import java.util.List;

import tarification.domaine.Categorie;
import tarification.domaine.Panier;
import tarification.domaine.Produit;
import tarification.regles.MeilleureOffre;
import tarification.regles.PromoConditionnelle;
import tarification.regles.RegleTarif;
import tarification.regles.RemiseCategorie;
import tarification.regles.RemiseFixe;
import tarification.regles.RemiseGlobale;
import tarification.regles.SequenceRegles;
import tarification.regles.Taxe;
import tarification.service.AffichageTicket;
import tarification.service.MoteurTarification;

/** Main temporaire de la partie 4 : le moteur calcule, l'affichage montre le ticket. */
public class Main {

    public static void main(String[] args) {
        // 1. La politique du magasin (une seule règle composite)
        RegleTarif politique = new SequenceRegles(List.of(
                new RemiseCategorie(Categorie.LIVRE, 20),
                new MeilleureOffre(List.of(new RemiseGlobale(5), new RemiseFixe(10))),
                new PromoConditionnelle(p -> p.totalBrut() >= 1000, new RemiseFixe(100)),
                new Taxe("TVA", 19)
        ));

        // 2. Le moteur reçoit la politique par son constructeur (DIP)
        MoteurTarification moteur = new MoteurTarification(politique);

        // 3. Des paniers
        Produit livre = new Produit("L01", "Clean Code", Categorie.LIVRE, 85);
        Produit cafe = new Produit("A01", "Café", Categorie.ALIMENTAIRE, 12.5);
        Produit laptop = new Produit("E01", "Laptop", Categorie.ELECTRONIQUE, 2890);

        Panier petitPanier = new Panier();
        petitPanier.ajouter(livre, 1);
        petitPanier.ajouter(cafe, 2);

        Panier grosPanier = new Panier();
        grosPanier.ajouter(laptop, 1);
        grosPanier.ajouter(livre, 1);

        Panier panierVide = new Panier();

        // 4. Le moteur calcule, AffichageTicket affiche (SRP)
        System.out.println("Petit panier");
        System.out.println(AffichageTicket.formater(petitPanier, moteur.simuler(petitPanier)));
        System.out.println("\nGros panier");
        System.out.println(AffichageTicket.formater(grosPanier, moteur.simuler(grosPanier)));
        System.out.println("\nPanier vide");
        System.out.println(AffichageTicket.formater(panierVide, moteur.simuler(panierVide)));
    }
}