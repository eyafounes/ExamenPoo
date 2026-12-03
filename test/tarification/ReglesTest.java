package tarification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import tarification.domaine.Calcul;
import tarification.domaine.Categorie;
import tarification.domaine.Panier;
import tarification.domaine.Produit;
import tarification.regles.RemiseCategorie;
import tarification.regles.RemiseFixe;
import tarification.regles.RemiseGlobale;
import tarification.regles.RemiseQuantite;
import tarification.regles.Taxe;

/** Tests des règles simples (Strategy). */
class ReglesTest {

    private final Produit livre = new Produit("L", "Livre", Categorie.LIVRE, 100);
    private final Produit cafe = new Produit("C", "Café", Categorie.ALIMENTAIRE, 50);

    private Calcul depart(Panier panier) {
        return Calcul.depart(panier.totalBrut());
    }

    @Test
    void remiseGlobaleRetire10Pourcent() {
        Panier panier = new Panier();
        panier.ajouter(livre, 2); // 200 DT
        Calcul resultat = new RemiseGlobale(10).appliquer(panier, depart(panier));
        assertEquals(180, resultat.getMontant(), 0.001);
    }

    @Test
    void remiseFixeNeDescendJamaisSousZero() {
        Panier panier = new Panier();
        panier.ajouter(cafe, 1); // 50 DT
        Calcul resultat = new RemiseFixe(80).appliquer(panier, depart(panier));
        assertEquals(0, resultat.getMontant(), 0.001);
    }

    @Test
    void remiseCategorieNePorteQueSurSaCategorie() {
        Panier panier = new Panier();
        panier.ajouter(livre, 1); // 100 DT de livres
        panier.ajouter(cafe, 2);  // 100 DT de café
        Calcul resultat = new RemiseCategorie(Categorie.LIVRE, 20).appliquer(panier, depart(panier));
        assertEquals(180, resultat.getMontant(), 0.001); // 20 % de 100, pas de 200
    }

    @Test
    void remiseCategorieSansProduitConcerneNeChangeRien() {
        Panier panier = new Panier();
        panier.ajouter(cafe, 1);
        Calcul avant = depart(panier);
        assertSame(avant, new RemiseCategorie(Categorie.LIVRE, 20).appliquer(panier, avant));
    }

    @Test
    void remiseQuantiteSeulementAPartirDuSeuil() {
        RemiseQuantite regle = new RemiseQuantite(5, 10);
        Panier quatre = new Panier();
        quatre.ajouter(cafe, 4); // 200 DT, 4 articles
        Panier cinq = new Panier();
        cinq.ajouter(cafe, 5);   // 250 DT, 5 articles
        assertEquals(200, regle.appliquer(quatre, depart(quatre)).getMontant(), 0.001);
        assertEquals(225, regle.appliquer(cinq, depart(cinq)).getMontant(), 0.001);
    }

    @Test
    void taxeAjouteLaTva() {
        Panier panier = new Panier();
        panier.ajouter(livre, 1);
        Calcul resultat = new Taxe("TVA", 19).appliquer(panier, depart(panier));
        assertEquals(119, resultat.getMontant(), 0.001);
    }

    @Test
    void tauxInvalideRefuse() {
        assertThrows(IllegalArgumentException.class, () -> new RemiseGlobale(120));
        assertThrows(IllegalArgumentException.class, () -> new Taxe("TVA", -5));
    }
}