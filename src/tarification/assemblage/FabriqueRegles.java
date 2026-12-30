package tarification.assemblage;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import tarification.domaine.Categorie;
import tarification.regles.PromoConditionnelle;
import tarification.regles.RegleTarif;
import tarification.regles.RemiseCategorie;
import tarification.regles.RemiseFixe;
import tarification.regles.RemiseGlobale;
import tarification.regles.RemiseQuantite;

/**
 * Pattern FACTORY : crée une RegleTarif à partir d'une ligne de texte.
 * Les promos sont écrites dans promotions.txt : on les change sans recompiler.
 * Principe OCP : un nouveau type de règle s'ajoute avec enregistrer(), sans modifier creer().
 *
 * Formats :
 *   POURCENT 10                       -> -10 % sur tout le panier
 *   FIXE 15                           -> -15 DT
 *   CATEGORIE LIVRE 20                -> -20 % sur les livres
 *   QUANTITE 5 10                     -> -10 % dès 5 articles
 *   SI_TOTAL 1000 FIXE 100            -> -100 DT si le panier vaut au moins 1000 DT
 *   SI_CATEGORIE ELECTRONIQUE FIXE 20 -> -20 DT si le panier contient de l'électronique
 */
public class FabriqueRegles {

    // type de règle -> comment la créer à partir des mots qui suivent
    private final Map<String, Function<String[], RegleTarif>> createurs = new HashMap<>();

    public FabriqueRegles() {
        enregistrer("POURCENT", mots -> new RemiseGlobale(lireNombre(mots[0])));
        enregistrer("FIXE", mots -> new RemiseFixe(lireNombre(mots[0])));
        enregistrer("CATEGORIE", mots -> new RemiseCategorie(
                lireCategorie(mots[0]), lireNombre(mots[1])));
        enregistrer("QUANTITE", mots -> new RemiseQuantite(
                lireEntier(mots[0]), lireNombre(mots[1])));

        // promos conditionnelles (Decorator) : la fin de la ligne décrit la promo enveloppée
        enregistrer("SI_TOTAL", mots -> {
            double minimum = lireNombre(mots[0]);
            return new PromoConditionnelle(p -> p.totalBrut() >= minimum, creerReste(mots));
        });
        enregistrer("SI_CATEGORIE", mots -> {
            Categorie categorie = lireCategorie(mots[0]);
            return new PromoConditionnelle(p -> p.sousTotal(categorie) > 0, creerReste(mots));
        });
    }

    /** Ajoute un type de règle au registre. */
    public void enregistrer(String type, Function<String[], RegleTarif> createur) {
        createurs.put(type.toUpperCase(), createur);
    }

    /** Crée une règle à partir d'une ligne. Ex. : "FIXE 15" -> RemiseFixe(15). */
    public RegleTarif creer(String ligne) {
        String[] mots = ligne.trim().split("\\s+");
        Function<String[], RegleTarif> createur = createurs.get(mots[0].toUpperCase());
        if (createur == null) {
            throw new IllegalArgumentException("Type de règle inconnu : " + mots[0]);
        }
        String[] arguments = Arrays.copyOfRange(mots, 1, mots.length);
        try {
            return createur.apply(arguments);
        } catch (ArrayIndexOutOfBoundsException e) {
            throw new IllegalArgumentException("Règle mal écrite : \"" + ligne.trim() + "\" (il manque une valeur)", e);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Règle mal écrite : \"" + ligne.trim() + "\" (" + e.getMessage() + ")", e);
        }
    }

    /** Crée toutes les règles d'un fichier, en ignorant les lignes vides et les commentaires (#). */
    public List<RegleTarif> creerToutes(List<String> lignes) {
        List<RegleTarif> regles = new ArrayList<>();
        for (String ligne : lignes) {
            String propre = ligne.trim();
            if (!propre.isEmpty() && !propre.startsWith("#")) {
                regles.add(creer(propre));
            }
        }
        return regles;
    }

    /** Pour SI_TOTAL / SI_CATEGORIE : crée la promo décrite après la condition. */
    private RegleTarif creerReste(String[] mots) {
        if (mots.length < 2) {
            throw new IllegalArgumentException("Promo conditionnelle sans promo");
        }
        return creer(String.join(" ", Arrays.copyOfRange(mots, 1, mots.length)));
    }

    // ---------- lecture d'un mot, avec un message d'erreur clair pour le commercial ----------

    private static double lireNombre(String mot) {
        double nombre;
        try {
            nombre = Double.parseDouble(mot);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("nombre attendu au lieu de " + mot, e);
        }
        if (!Double.isFinite(nombre)) { // parseDouble accepte "NaN" et "Infinity" : pas un prix
            throw new IllegalArgumentException("nombre attendu au lieu de " + mot);
        }
        return nombre;
    }

    private static int lireEntier(String mot) {
        try {
            return Integer.parseInt(mot);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("nombre entier attendu au lieu de " + mot, e);
        }
    }

    private static Categorie lireCategorie(String mot) {
        try {
            return Categorie.valueOf(mot.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("catégorie inconnue " + mot
                    + ", choisir parmi " + Arrays.toString(Categorie.values()), e);
        }
    }
}
