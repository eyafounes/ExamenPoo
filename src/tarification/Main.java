package tarification;

import java.util.List;

import tarification.domaine.Calcul;
import tarification.domaine.Categorie;
import tarification.domaine.EtapeCalcul;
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

/** Main temporaire de la partie 3 : on teste le Composite et le Decorator. */
public class Main {

    public static void main(String[] args) {
        // 1. Deux paniers
        Produit livre = new Produit("L01", "Clean Code", Categorie.LIVRE, 85);
        Produit cafe = new Produit("A01", "Café", Categorie.ALIMENTAIRE, 12.5);
        Produit laptop = new Produit("E01", "Laptop", Categorie.ELECTRONIQUE, 2890);

        Panier petitPanier = new Panier();       // 110 DT
        petitPanier.ajouter(livre, 1);
        petitPanier.ajouter(cafe, 2);

        Panier grosPanier = new Panier();        // 2975 DT
        grosPanier.ajouter(laptop, 1);
        grosPanier.ajouter(livre, 1);

        // 2. Toute la politique du magasin = UNE seule règle (Composite)
        RegleTarif politique = new SequenceRegles(List.of(
                new RemiseCategorie(Categorie.LIVRE, 20),           // -20 % sur les livres
                new MeilleureOffre(List.of(                          // offre de bienvenue : la meilleure des deux
                        new RemiseGlobale(5),
                        new RemiseFixe(10))),
                new PromoConditionnelle(                             // -100 DT seulement si le panier >= 1000 DT (Decorator)
                        p -> p.totalBrut() >= 1000,
                        new RemiseFixe(100)),
                new Taxe("TVA", 19)
        ));

        // 3. On applique la politique une seule fois par panier
        afficher("Petit panier (la promo -100 DT ne s'applique pas)", petitPanier, politique);
        afficher("Gros panier (la promo -100 DT s'applique)", grosPanier, politique);
    }

    private static void afficher(String titre, Panier panier, RegleTarif politique) {
        Calcul calcul = politique.appliquer(panier, Calcul.depart(panier.totalBrut()));
        System.out.println("\n" + titre);
        System.out.println("Total brut : " + Calcul.format(panier.totalBrut()));
        for (EtapeCalcul etape : calcul.getEtapes()) {
            System.out.println("  " + etape.getLibelle() + " : " + Calcul.format(etape.getVariation())
                    + " -> " + Calcul.format(etape.getMontantApres()));
        }
        System.out.println("TOTAL À PAYER : " + Calcul.format(calcul.getMontant()));
    }
}