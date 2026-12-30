package tarification;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import tarification.assemblage.FabriqueRegles;
import tarification.assemblage.PolitiqueTarifBuilder;
import tarification.domaine.Categorie;
import tarification.domaine.Produit;
import tarification.regles.RegleTarif;
import tarification.regles.RemiseFixe;
import tarification.regles.RemiseGlobale;
import tarification.service.MoteurTarification;
import tarification.web.ServeurWeb;

/**
 * Version web : même assemblage que Main, mais le résultat est servi à une page web
 * au lieu d'être affiché dans la console.
 * Lancement : java -cp out tarification.MainWeb
 * Le serveur essaie le port 8080 ; s'il est déjà pris, il essaie 8081, 8082... (20 essais au maximum).
 */
public class MainWeb {

    private static final int PREMIER_PORT = 8080;
    private static final int NOMBRE_ESSAIS = 20;

    public static void main(String[] args) {
        // 1. Les promos de la semaine, lues dans le fichier (Factory)
        List<String> lignes;
        List<RegleTarif> promotions;
        try {
            lignes = Files.readAllLines(Path.of("promotions.txt"));
            promotions = new FabriqueRegles().creerToutes(lignes);
        } catch (IOException e) {
            System.out.println("Fichier promotions.txt introuvable : lancez le programme depuis le dossier du projet.");
            return;
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur dans promotions.txt : " + e.getMessage());
            return;
        }

        // 2. La politique complète (Builder), identique à Main
        RegleTarif politique = new PolitiqueTarifBuilder()
                .taxe("TVA", 19)                    // appelée en premier exprès : le Builder la remet à la fin
                .remises(promotions)
                .meilleureOffreParmi(List.of(       // offre de bienvenue : -5 % OU -10 DT, la meilleure
                        new RemiseGlobale(5),
                        new RemiseFixe(10)))
                .construire();

        // 3. Le moteur reçoit la politique (DIP)
        MoteurTarification moteur = new MoteurTarification(politique);

        // 4. Le catalogue du magasin : 2 produits par rayon
        List<Produit> catalogue = List.of(
                new Produit("L01", "Les Misérables - Victor Hugo", Categorie.LIVRE, 85),
                new Produit("L02", "L'Étranger - Albert Camus", Categorie.LIVRE, 24),
                new Produit("A01", "Café arabica moulu 250 g", Categorie.ALIMENTAIRE, 12.5),
                new Produit("A02", "Chocolat noir 70 % 100 g", Categorie.ALIMENTAIRE, 18.9),
                new Produit("E01", "Ordinateur portable 15,6 pouces", Categorie.ELECTRONIQUE, 2890),
                new Produit("E02", "Casque audio Bluetooth", Categorie.ELECTRONIQUE, 149));

        // 5. Le serveur reçoit le moteur, le catalogue et les promos (DIP)
        ServeurWeb serveur = new ServeurWeb(moteur, catalogue, lignes);
        int port = demarrerSurUnPortLibre(serveur);
        if (port == -1) {
            System.out.println("Aucun port libre entre " + PREMIER_PORT + " et "
                    + (PREMIER_PORT + NOMBRE_ESSAIS - 1) + " : fermez un programme qui les utilise.");
            return;
        }
        System.out.println("Serveur démarré : ouvrez http://localhost:" + port);
        System.out.println("(Ctrl + C pour arrêter)");
    }

    /** Essaie 8080, puis 8081, 8082... et renvoie le premier port libre (ou -1 si aucun). */
    private static int demarrerSurUnPortLibre(ServeurWeb serveur) {
        for (int port = PREMIER_PORT; port < PREMIER_PORT + NOMBRE_ESSAIS; port++) {
            try {
                serveur.demarrer(port);
                return port;
            } catch (IOException e) {
                System.out.println("Port " + port + " déjà utilisé, essai du suivant...");
            }
        }
        return -1;
    }
}
