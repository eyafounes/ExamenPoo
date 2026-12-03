package tarification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

import tarification.domaine.Calcul;
import tarification.domaine.Panier;
import tarification.regles.MeilleureOffre;
import tarification.regles.PromoConditionnelle;
import tarification.regles.RegleTarif;
import tarification.regles.SequenceRegles;

/** Tests du Composite et du Decorator, avec des FAUSSES règles écrites en lambda. */
class CompositeDecoratorTest {

    private final Panier panier = new Panier();

    private static RegleTarif moins(double valeur) {
        return (p, c) -> c.avec(c.getMontant() - valeur, "-" + valeur);
    }

    private static RegleTarif fois(double facteur) {
        return (p, c) -> c.avec(c.getMontant() * facteur, "x" + facteur);
    }

    @Test
    void sequenceAppliqueLesReglesDansLOrdre() {
        Calcul depart = Calcul.depart(100);
        double r1 = new SequenceRegles(List.of(moins(10), fois(2))).appliquer(panier, depart).getMontant();
        double r2 = new SequenceRegles(List.of(fois(2), moins(10))).appliquer(panier, depart).getMontant();
        assertEquals(180, r1, 0.001); // (100 - 10) x 2
        assertEquals(190, r2, 0.001); // 100 x 2 - 10
    }

    @Test
    void meilleureOffreGardeLeMontantLePlusBas() {
        Calcul resultat = new MeilleureOffre(List.of(moins(5), moins(30), moins(12)))
                .appliquer(panier, Calcul.depart(100));
        assertEquals(70, resultat.getMontant(), 0.001);
        assertEquals(1, resultat.getEtapes().size()); // une seule offre retenue
    }

    @Test
    void meilleureOffreVideRefusee() {
        assertThrows(IllegalArgumentException.class, () -> new MeilleureOffre(List.of()));
    }

    @Test
    void promoConditionnelleSeulementSiConditionVraie() {
        Calcul depart = Calcul.depart(100);
        assertEquals(90, new PromoConditionnelle(p -> true, moins(10)).appliquer(panier, depart).getMontant(), 0.001);
        assertEquals(100, new PromoConditionnelle(p -> false, moins(10)).appliquer(panier, depart).getMontant(), 0.001);
    }
}