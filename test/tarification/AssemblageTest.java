package tarification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import tarification.assemblage.FabriqueRegles;
import tarification.assemblage.PolitiqueTarifBuilder;
import tarification.domaine.Calcul;
import tarification.domaine.Categorie;
import tarification.domaine.Panier;
import tarification.domaine.Produit;
import tarification.regles.RegleTarif;
import tarification.service.MoteurTarification;

/** Tests du Builder, de la Fabrique et du moteur. */
class AssemblageTest {

    private final Produit produit = new Produit("X", "Produit", Categorie.ALIMENTAIRE, 100);

    @Test
    void leBuilderMetLaTvaApresLesRemises() {
        RegleTarif politique = new PolitiqueTarifBuilder()
                .taxe("TVA", 10)                                         // appelée en premier
                .remise((p, c) -> c.avec(c.getMontant() - 100, "-100"))
                .construire();
        Calcul resultat = politique.appliquer(new Panier(), Calcul.depart(200));
        assertEquals(110, resultat.getMontant(), 0.001); // (200 - 100) x 1.10, et pas 120
    }

    @Test
    void politiqueVideRefusee() {
        assertThrows(IllegalStateException.class, () -> new PolitiqueTarifBuilder().construire());
    }

    @Test
    void laFabriqueLitLesLignesDuFichier() {
        FabriqueRegles fabrique = new FabriqueRegles();
        List<RegleTarif> regles = fabrique.creerToutes(List.of("# commentaire", "", "POURCENT 10", "FIXE 5"));
        assertEquals(2, regles.size());

        Panier panier = new Panier();
        panier.ajouter(produit, 2); // 200 DT
        assertEquals(180, regles.get(0).appliquer(panier, Calcul.depart(200)).getMontant(), 0.001);
    }

    @Test
    void laFabriqueCreeUnePromoConditionnelle() {
        RegleTarif regle = new FabriqueRegles().creer("SI_TOTAL 300 POURCENT 10");
        Panier petit = new Panier();
        petit.ajouter(produit, 2); // 200 < 300 : pas de remise
        Panier gros = new Panier();
        gros.ajouter(produit, 4);  // 400 >= 300 : -10 %
        assertEquals(200, regle.appliquer(petit, Calcul.depart(petit.totalBrut())).getMontant(), 0.001);
        assertEquals(360, regle.appliquer(gros, Calcul.depart(gros.totalBrut())).getMontant(), 0.001);
    }

    @Test
    void laFabriqueRefuseUneLigneInconnue() {
        assertThrows(IllegalArgumentException.class, () -> new FabriqueRegles().creer("SOLDES 50"));
        assertThrows(IllegalArgumentException.class, () -> new FabriqueRegles().creer("CATEGORIE LIVRE"));
    }

    @Test
    void laFabriqueRefuseUneValeurInvalide() {
        assertThrows(IllegalArgumentException.class, () -> new FabriqueRegles().creer("POURCENT abc"));
        assertThrows(IllegalArgumentException.class, () -> new FabriqueRegles().creer("POURCENT NaN"));
        assertThrows(IllegalArgumentException.class, () -> new FabriqueRegles().creer("CATEGORIE LIVRES 20"));
    }

    @Test
    void leMoteurPartDuTotalBrut() {
        double[] montantRecu = new double[1];
        MoteurTarification moteur = new MoteurTarification((p, c) -> {
            montantRecu[0] = c.getMontant(); // fausse règle : on regarde juste ce qu'elle reçoit
            return c;
        });
        Panier panier = new Panier();
        panier.ajouter(produit, 3);
        moteur.simuler(panier);
        assertEquals(300, montantRecu[0], 0.001);
    }

    @Test
    void panierVideDonneZero() {
        MoteurTarification moteur = new MoteurTarification((p, c) -> c.avec(999, "ne doit pas être appelée"));
        assertEquals(0, moteur.simuler(new Panier()).getMontant(), 0.001);
    }
}
