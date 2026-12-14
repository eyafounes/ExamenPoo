package tarification.web;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import tarification.domaine.Calcul;
import tarification.domaine.EtapeCalcul;
import tarification.domaine.LignePanier;
import tarification.domaine.Panier;
import tarification.domaine.Produit;
import tarification.service.MoteurTarification;

/**
 * Serveur web (inclus dans le JDK) qui relie la page web/ au moteur de tarification.
 * Il ne calcule AUCUN prix : il transforme la requête en Panier, appelle moteur.simuler(...)
 * et renvoie le résultat en JSON.
 * Principe DIP : le moteur, le catalogue et les promos lui sont donnés par le constructeur.
 *
 * Adresses :
 *   GET /api/catalogue         -> les produits
 *   GET /api/promotions        -> les lignes de promotions.txt (sans les commentaires)
 *   GET /api/simuler?L01=1     -> le ticket calculé par le moteur
 *   GET /                      -> les fichiers du dossier web/ (index.html, style.css, app.js)
 */
public class ServeurWeb {

    private static final Path DOSSIER_WEB = Path.of("web").toAbsolutePath().normalize();

    private final MoteurTarification moteur;
    private final List<Produit> catalogue;
    private final List<String> promotions = new ArrayList<>();
    private HttpServer serveur;

    public ServeurWeb(MoteurTarification moteur, List<Produit> catalogue, List<String> lignesPromotions) {
        if (moteur == null || catalogue == null || lignesPromotions == null) {
            throw new IllegalArgumentException("ServeurWeb : moteur, catalogue et promotions obligatoires");
        }
        this.moteur = moteur;
        this.catalogue = new ArrayList<>(catalogue);
        for (String ligne : lignesPromotions) {
            String propre = ligne.trim();
            if (!propre.isEmpty() && !propre.startsWith("#")) { // on garde seulement les vraies règles
                promotions.add(propre);
            }
        }
    }

    public void demarrer(int port) throws IOException {
        // adresse de bouclage : le serveur n'est joignable que depuis cet ordinateur
        serveur = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        serveur.createContext("/", this::traiter);
        serveur.start();
    }

    public void arreter() {
        serveur.stop(0);
    }

    /** Envoie chaque requête vers la bonne réponse. */
    private void traiter(HttpExchange echange) throws IOException {
        try {
            String chemin = echange.getRequestURI().getPath();
            if (!echange.getRequestMethod().equals("GET")) {
                envoyerJson(echange, 405, erreurEnJson("Seules les requêtes GET sont acceptées"));
            } else if (chemin.equals("/api/catalogue")) {
                envoyerJson(echange, 200, catalogueEnJson());
            } else if (chemin.equals("/api/promotions")) {
                envoyerJson(echange, 200, promotionsEnJson());
            } else if (chemin.equals("/api/simuler")) {
                envoyerJson(echange, 200, simuler(echange.getRequestURI().getRawQuery()));
            } else {
                envoyerFichier(echange, chemin);
            }
        } catch (IllegalArgumentException e) {
            envoyerJson(echange, 400, erreurEnJson(e.getMessage())); // requête mal écrite
        } catch (RuntimeException e) {
            envoyerJson(echange, 500, erreurEnJson("Erreur interne du serveur"));
        } finally {
            echange.close();
        }
    }

    // ---------- /api/simuler ----------

    /** Construit le panier à partir de "L01=1&A01=2", puis laisse le moteur calculer. */
    private String simuler(String requete) {
        Panier panier = new Panier();
        if (requete != null && !requete.isEmpty()) {
            for (String paire : requete.split("&")) {
                String[] morceaux = paire.split("=", 2);
                String code = URLDecoder.decode(morceaux[0], StandardCharsets.UTF_8);
                String valeur = morceaux.length > 1 ? URLDecoder.decode(morceaux[1], StandardCharsets.UTF_8) : "";
                int quantite = lireQuantite(code, valeur);
                if (quantite != 0) {
                    panier.ajouter(trouverProduit(code), quantite); // une quantité négative est refusée par LignePanier
                }
            }
        }
        Calcul calcul = moteur.simuler(panier); // le SEUL calcul de prix
        return ticketEnJson(panier, calcul);
    }

    private int lireQuantite(String code, String valeur) {
        try {
            return Integer.parseInt(valeur);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Quantité invalide pour " + code + " : \"" + valeur + "\"");
        }
    }

    private Produit trouverProduit(String code) {
        for (Produit produit : catalogue) {
            if (produit.getCode().equals(code)) {
                return produit;
            }
        }
        throw new IllegalArgumentException("Produit inconnu : " + code);
    }

    // ---------- JSON écrit à la main ----------

    private String catalogueEnJson() {
        List<String> objets = new ArrayList<>();
        for (Produit produit : catalogue) {
            objets.add("{\"code\":" + texte(produit.getCode())
                    + ",\"nom\":" + texte(produit.getNom())
                    + ",\"categorie\":" + texte(produit.getCategorie().name())
                    + ",\"prix\":" + nombre(produit.getPrixUnitaire()) + "}");
        }
        return "[" + String.join(",", objets) + "]";
    }

    private String promotionsEnJson() {
        List<String> textes = new ArrayList<>();
        for (String ligne : promotions) {
            textes.add(texte(ligne));
        }
        return "[" + String.join(",", textes) + "]";
    }

    private String ticketEnJson(Panier panier, Calcul calcul) {
        List<String> lignes = new ArrayList<>();
        for (LignePanier ligne : panier.getLignes()) {
            lignes.add("{\"nom\":" + texte(ligne.getProduit().getNom())
                    + ",\"quantite\":" + ligne.getQuantite()
                    + ",\"sousTotal\":" + nombre(ligne.sousTotal()) + "}");
        }
        List<String> etapes = new ArrayList<>();
        for (EtapeCalcul etape : calcul.getEtapes()) {
            etapes.add("{\"libelle\":" + texte(etape.getLibelle())
                    + ",\"variation\":" + nombre(etape.getVariation())
                    + ",\"montantApres\":" + nombre(etape.getMontantApres()) + "}");
        }
        return "{\"lignes\":[" + String.join(",", lignes) + "]"
                + ",\"totalBrut\":" + nombre(panier.totalBrut())
                + ",\"etapes\":[" + String.join(",", etapes) + "]"
                + ",\"total\":" + nombre(calcul.getMontant()) + "}";
    }

    private String erreurEnJson(String message) {
        return "{\"erreur\":" + texte(message) + "}";
    }

    /** Un nombre JSON avec 3 décimales et un point : 98.770 */
    private static String nombre(double montant) {
        return String.format(Locale.ROOT, "%.3f", montant);
    }

    /** Une chaîne JSON entre guillemets, avec les caractères spéciaux échappés. */
    private static String texte(String valeur) {
        if (valeur == null) {
            return "null";
        }
        StringBuilder resultat = new StringBuilder("\"");
        for (char c : valeur.toCharArray()) {
            if (c == '"' || c == '\\') {
                resultat.append('\\').append(c);
            } else if (c < 0x20) {
                resultat.append(String.format("\\u%04x", (int) c)); // retour à la ligne, tabulation...
            } else {
                resultat.append(c);
            }
        }
        return resultat.append('"').toString();
    }

    // ---------- envoi des réponses ----------

    /** Sert un fichier du dossier web/, sans jamais sortir de ce dossier. */
    private void envoyerFichier(HttpExchange echange, String chemin) throws IOException {
        if (chemin.equals("/")) {
            chemin = "/index.html";
        }
        Path fichier = DOSSIER_WEB.resolve(chemin.substring(1)).normalize();
        if (!fichier.startsWith(DOSSIER_WEB) || !Files.isRegularFile(fichier)) {
            envoyer(echange, 404, "text/plain; charset=utf-8",
                    ("Page introuvable : " + chemin).getBytes(StandardCharsets.UTF_8));
            return;
        }
        envoyer(echange, 200, typeDeFichier(fichier), Files.readAllBytes(fichier));
    }

    private static String typeDeFichier(Path fichier) {
        String nom = fichier.getFileName().toString();
        if (nom.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (nom.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (nom.endsWith(".js")) {
            return "text/javascript; charset=utf-8";
        }
        return "application/octet-stream";
    }

    private void envoyerJson(HttpExchange echange, int code, String json) throws IOException {
        envoyer(echange, code, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
    }

    private void envoyer(HttpExchange echange, int code, String type, byte[] corps) throws IOException {
        echange.getResponseHeaders().set("Content-Type", type);
        echange.sendResponseHeaders(code, corps.length);
        try (OutputStream sortie = echange.getResponseBody()) {
            sortie.write(corps);
        }
    }
}
