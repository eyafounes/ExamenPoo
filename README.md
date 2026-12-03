# Moteur de règles de tarification

Examen POO avancée & Design Patterns · 1re année Cycle Ingénieur · 2026/2027


## Compiler, lancer, tester

Prérequis : JDK 25. JUnit 5 pour les tests.

### Avec IntelliJ IDEA

1. File → Open → choisir le dossier du projet (celui qui contient `src`).
2. Clic droit sur `src` → Mark Directory as → Sources Root.
3. Clic droit sur `test` → Mark Directory as → Test Sources Root.
4. File → Project Structure → Project : choisir le JDK 25.
5. Compiler : Build → Build Project.
6. Lancer : ouvrir `src/tarification/Main.java` → flèche verte → Run.
   Le Working directory doit être le dossier du projet, là où se trouve `promotions.txt`.
7. Tester : ouvrir un fichier de test → `Alt + Entrée` sur `@Test` → Add 'JUnit5' to classpath, puis clic droit sur `test` → Run 'All Tests' → 18 tests verts.

### En ligne de commande (Windows PowerShell)

Depuis le dossier du projet :

```powershell
# Compiler
javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src -Filter .java).FullName

# Lancer
java -cp out tarification.Main
```

Pour tester, télécharger une fois `junit-platform-console-standalone-1.11.4.jar` (Maven Central) dans le dossier du projet, puis :

```powershell
javac -encoding UTF-8 -d out-test -cp "out;junit-platform-console-standalone-1.11.4.jar" (Get-ChildItem -Recurse test -Filter .java).FullName
java -jar junit-platform-console-standalone-1.11.4.jar -cp "out;out-test" --scan-classpath
```

## Fiches diagnostic

### Fiche 1 : Strategy (+ OCP)

Ce qu'on a fait : une interface `RegleTarif` avec une seule méthode, `Calcul appliquer(Panier, Calcul)`, et une classe par règle : `RemiseGlobale`, `RemiseFixe`, `RemiseCategorie`, `RemiseQuantite`, `Taxe`.

Pourquoi (principe ou pattern) : pattern Strategy, au service du principe OCP. Dans une version naïve, toutes les remises seraient dans un bloc `if / else if` qu'il faudrait modifier à chaque nouvelle promo. Ici, une nouvelle promo est une nouvelle classe, sans toucher au moteur ni aux autres règles.

Ce que ça coûte : une classe par règle (5 petites classes au lieu d'une méthode). Toutes les règles doivent tenir dans la même signature : une règle qui dépendrait de la date obligerait à modifier l'interface, donc toutes les règles.

### Fiche 2 : Composite (+ LSP)

Ce qu'on a fait : `SequenceRegles` applique toutes ses règles dans l'ordre (règles cumulables). `MeilleureOffre` essaie chaque offre sur le même calcul et garde le montant le plus bas (règles non cumulables). Les deux implémentent `RegleTarif` et contiennent des `RegleTarif`.

Pourquoi (principe ou pattern) : pattern Composite, qui repose sur le principe LSP. Le sujet demande des règles combinables, par exemple « -20 % sur les livres et -10 % dès 5 articles », ou « -5 % ou -10 DT, la meilleure des deux ». Une règle simple et un groupe de règles se traitent de la même façon : toute la politique du magasin devient une seule règle, et le moteur appelle simplement `politique.appliquer(...)`.

Ce que ça coûte : un résultat faux peut venir de n'importe quel nœud de l'arbre, d'où la trace `EtapeCalcul` pour suivre le calcul. `MeilleureOffre` calcule toutes les offres pour n'en garder qu'une.

### Fiche 3 : Decorator (+ OCP)

Ce qu'on a fait : `PromoConditionnelle` enveloppe une règle existante (`promo`) avec une condition sur le panier (`Predicate<Panier>`). Si la condition est vraie, elle délègue à la règle enveloppée ; sinon, le prix ne change pas. Dans `promotions.txt` : `SI_TOTAL 1000 FIXE 100`.

Pourquoi (principe ou pattern) : pattern Decorator, avec le principe OCP. Pour une promo « -100 DT seulement si le panier dépasse 1000 DT », il aurait fallu ajouter un `if` dans chaque règle, ou créer une classe par combinaison (`RemiseFixeSiTotal`…). Ici, n'importe quelle règle devient conditionnelle sans être modifiée.

Ce que ça coûte : une couche de plus pour comprendre ce que fait une règle. Quand la condition est fausse, rien n'apparaît sur le ticket : le client ne voit pas pourquoi il n'a pas eu la promo.

### Fiche 4 : Builder (+ SRP)

Ce qu'on a fait : `PolitiqueTarifBuilder` avec `remise()`, `remises()`, `meilleureOffreParmi()`, `taxe()` et `construire()`. `construire()` range toujours les règles dans l'ordre remises → taxes, quel que soit l'ordre des appels, et refuse une politique vide.

Pourquoi (principe ou pattern) : pattern Builder, avec le principe SRP : la règle d'ordre est écrite à un seul endroit. L'ordre change le prix : remise puis TVA, (200 − 100) × 1,10 = 110 DT ; TVA puis remise, 200 × 1,10 − 100 = 120 DT, un prix faux. Dans `Main`, `.taxe()` est appelée en premier exprès, et le Builder la remet quand même à la fin (test `leBuilderMetLaTvaApresLesRemises`).

Ce que ça coûte : une classe de plus, à modifier si on ajoute une nouvelle catégorie de règle (des frais de livraison, par exemple). L'ordre est figé dans `construire()`.

### Fiche 5 : Factory (+ OCP)

Ce qu'on a fait : `FabriqueRegles` transforme une ligne de texte en règle (`"CATEGORIE LIVRE 20"` → `RemiseCategorie`). Elle s'appuie sur un registre `Map<String, Function<String[], RegleTarif>>` ; `creerToutes()` lit tout le fichier `promotions.txt` en ignorant les commentaires.

Pourquoi (principe ou pattern) : pattern Factory (fabrique paramétrée avec un registre), avec le principe OCP. Les promos ne sont plus écrites en dur dans le code : le commercial les change dans `promotions.txt` sans recompiler. Un nouveau type de règle s'ajoute avec `enregistrer(...)`, sans modifier `creer()`.

Ce que ça coûte : les erreurs de saisie ne sont détectées qu'à l'exécution (message clair : « Type de règle inconnu », « Règle mal écrite »). Le format du fichier doit être documenté (commentaires en tête de `promotions.txt`).

### Fiche 6 : SRP, une classe = une responsabilité

Ce qu'on a fait : `MoteurTarification` calcule, `AffichageTicket` affiche, `FabriqueRegles` lit le texte, `PolitiqueTarifBuilder` ordonne, `Main` assemble. Chaque règle ne connaît que sa propre formule.

Pourquoi (principe ou pattern) : principe SRP. Chaque classe n'a qu'une raison de changer : un ticket en HTML ne toucherait qu'`AffichageTicket`, sans risquer de casser le calcul.

Ce que ça coûte : une vingtaine de petites classes ; il faut naviguer entre plusieurs fichiers pour suivre un cas d'usage.

### Fiche 7 : DIP, le moteur dépend d'une abstraction

Ce qu'on a fait : `MoteurTarification` reçoit une `RegleTarif` par son constructeur (attribut `politique`). Seul `Main` fait `new` des classes concrètes.

Pourquoi (principe ou pattern) : principe DIP. Le cœur métier ne dépend que de l'interface, jamais des règles concrètes. On peut changer toutes les promos sans toucher au moteur, et le tester avec une simple lambda (`leMoteurPartDuTotalBrut`, `panierVideDonneZero`).

Ce que ça coûte : un niveau d'indirection : pour savoir ce que fait le moteur en vrai, il faut lire `Main`.

### Fiche 8 : ISP, une interface minimale

Ce qu'on a fait : `RegleTarif` n'a qu'une seule méthode et porte `@FunctionalInterface`. Le détail du calcul (libellés, étapes) est géré par `Calcul.avec(...)`.

Pourquoi (principe ou pattern) : principe ISP. Une règle n'implémente que ce dont elle a besoin : pas de `description()`, `priorite()` ou `estActive()` imposées à toutes. Une règle peut donc s'écrire en une lambda, ce qu'utilisent les tests.

Ce que ça coûte : on ne peut pas demander à une règle de se décrire sans l'appliquer ; ajouter une méthode plus tard toucherait toutes les règles.