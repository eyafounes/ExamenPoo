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
javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src -Filter *.java).FullName

# Lancer
java -cp out tarification.Main

# Lancer la version web : le serveur choisit un port libre (8080 ou suivant) et affiche l'adresse à ouvrir
java -cp out tarification.MainWeb
```

Pour tester, télécharger une fois `junit-platform-console-standalone-1.11.4.jar` (Maven Central) dans le dossier du projet, puis :

```powershell
javac -encoding UTF-8 -d out-test -cp "out;junit-platform-console-standalone-1.11.4.jar" (Get-ChildItem -Recurse test -Filter *.java).FullName
java -jar junit-platform-console-standalone-1.11.4.jar -cp "out;out-test" --scan-classpath
```

## Fiches diagnostic

### Fiche 1 : Strategy (+ OCP)

Ce qu'on a fait : une interface `RegleTarif` avec une seule méthode, `Calcul appliquer(Panier, Calcul)`, et une classe par règle : `RemiseGlobale`, `RemiseFixe`, `RemiseCategorie`, `RemiseQuantite`, `Taxe`. Le moteur appelle `appliquer(...)` sans savoir quelle règle il a en face.

Pourquoi (principe ou pattern) : pattern Strategy, au service du principe OCP. Écrites naïvement, toutes les remises seraient dans un bloc `if / else if` qu'il faudrait rouvrir à chaque nouvelle promo, au risque de casser celles qui marchent déjà. Ici, une nouvelle promo est une nouvelle classe, sans toucher au moteur ni aux autres règles.

Ce que ça coûte : 5 petites classes au lieu d'une méthode. Toutes les règles doivent tenir dans la même signature : une règle qui dépendrait de la date obligerait à modifier l'interface, donc toutes les règles.

### Fiche 2 : Composite (+ LSP)

Ce qu'on a fait : `SequenceRegles` applique toutes ses règles dans l'ordre (règles cumulables). `MeilleureOffre` essaie chaque offre sur le même calcul de départ et garde le montant le plus bas (règles non cumulables). Les deux implémentent `RegleTarif` et contiennent des `RegleTarif` : toute la politique du magasin devient une seule règle.

Pourquoi (principe ou pattern) : pattern Composite, qui repose sur le principe LSP. Le sujet demande des règles combinables, comme « -20 % sur les livres et -10 % dès 5 articles », ou « -5 % ou -10 DT, la meilleure des deux ». Une règle seule et un groupe de règles se traitent de la même façon, et le moteur appelle simplement `politique.appliquer(...)`. `MeilleureOffre` peut repartir du même calcul pour chaque offre parce que `Calcul` est immuable.

Ce que ça coûte : un résultat faux peut venir de n'importe quel nœud de l'arbre, d'où la trace `EtapeCalcul` pour suivre le calcul. `MeilleureOffre` calcule toutes les offres pour n'en garder qu'une. L'immuabilité de `Calcul` oblige à copier la liste des étapes à chaque règle.

### Fiche 3 : Decorator (+ OCP)

Ce qu'on a fait : `PromoConditionnelle` implémente `RegleTarif` et enveloppe une autre règle (`promo`) avec une condition sur le panier (`Predicate<Panier>`). Si la condition est vraie, elle délègue à la règle enveloppée ; sinon, le prix ne change pas. Dans `promotions.txt` : `SI_TOTAL 1000 FIXE 100`.

Pourquoi (principe ou pattern) : pattern Decorator, avec le principe OCP. Pour « -100 DT seulement si le panier vaut au moins 1000 DT », il aurait fallu ajouter un `if` dans chaque règle, ou créer une classe par combinaison (`RemiseFixeSiTotal`, `RemiseGlobaleSiTotal`…). Ici, n'importe quelle règle devient conditionnelle sans être modifiée.

Ce que ça coûte : une couche de plus pour comprendre ce que fait une règle. Quand la condition est fausse, rien n'apparaît sur le ticket : le client ne voit pas pourquoi il n'a pas eu la promo.

### Fiche 4 : Builder (+ SRP)

Ce qu'on a fait : `PolitiqueTarifBuilder` avec `remise()`, `remises()`, `meilleureOffreParmi()`, `taxe()` et `construire()`. `construire()` range toujours les règles dans l'ordre remises → taxes, quel que soit l'ordre des appels, et refuse une politique vide.

Pourquoi (principe ou pattern) : pattern Builder, avec le principe SRP : la règle d'ordre est écrite à un seul endroit. L'ordre change le prix : remise puis TVA, (200 − 100) × 1,10 = 110 DT ; TVA puis remise, 200 × 1,10 − 100 = 120 DT, un prix faux. Dans `Main`, `.taxe("TVA", 19)` est appelée en premier exprès, et la TVA apparaît quand même en dernier sur le ticket.

Ce que ça coûte : une classe de plus, à modifier si on ajoute une nouvelle catégorie de règle (des frais de livraison, par exemple). L'ordre est figé dans `construire()`.

### Fiche 5 : Factory (+ OCP)

Ce qu'on a fait : `FabriqueRegles` transforme une ligne de texte en règle (`"CATEGORIE LIVRE 20"` → `RemiseCategorie`). Elle s'appuie sur un registre `Map<String, Function<String[], RegleTarif>>`. `creerToutes()` lit tout le fichier `promotions.txt` en ignorant les lignes vides et les commentaires (`#`).

Pourquoi (principe ou pattern) : pattern Factory (fabrique paramétrée avec un registre), avec le principe OCP. Les promos changent chaque semaine : elles ne sont plus écrites en dur dans le code, et le commercial les change dans `promotions.txt` sans recompiler. Un nouveau type de règle s'ajoute avec `enregistrer(...)`, sans modifier `creer()`.

Ce que ça coûte : les erreurs de saisie ne sont détectées qu'à l'exécution. Pour compenser, le message dit quelle ligne est fausse et pourquoi, et `Main` affiche ce message au lieu de planter. Le registre utilise des lambdas, plus abstraites qu'un `switch` pour un débutant.

### Fiche 6 : SRP, une classe = une responsabilité

Ce qu'on a fait : chaque classe a un seul métier : `MoteurTarification` calcule, `AffichageTicket` affiche, `FabriqueRegles` lit le texte, `PolitiqueTarifBuilder` ordonne, `Main` assemble. Chaque règle ne connaît que sa propre formule. Pour la version web, `ServeurWeb` ne fait que traduire une requête en `Panier` et le `Calcul` en JSON, et `MainWeb` assemble.

Pourquoi (principe ou pattern) : principe SRP. Une classe qui calculerait le prix et formaterait le ticket aurait deux raisons de changer : modifier l'affichage risquerait de casser le calcul. La preuve : la version web (`ServeurWeb` et le dossier `web/`) a été ajoutée sans modifier une seule ligne du moteur ni des règles.

Ce que ça coûte : une vingtaine de petites classes ; il faut naviguer entre plusieurs fichiers pour suivre un cas d'usage.

### Fiche 7 : DIP, le moteur dépend d'une abstraction

Ce qu'on a fait : `MoteurTarification` reçoit une `RegleTarif` par son constructeur (attribut `politique`) et ne connaît que cette interface. Les `new` de règles concrètes sont regroupés dans la partie assemblage : `Main`, `MainWeb`, `PolitiqueTarifBuilder` et `FabriqueRegles`. Le moteur, les règles, l'affichage et `ServeurWeb` ne font jamais `new` d'une règle concrète : `ServeurWeb` reçoit lui aussi le moteur par son constructeur.

Pourquoi (principe ou pattern) : principe DIP. Le moteur (haut niveau) ne dépend pas des règles concrètes (les détails), mais d'une abstraction. On peut changer toutes les promos sans toucher au moteur, et le tester avec une fausse règle écrite en lambda.

Ce que ça coûte : un niveau d'indirection : pour savoir ce que fait le moteur en vrai, il faut lire `Main` (ou `MainWeb`).

### Fiche 8 : ISP, une interface minimale

Ce qu'on a fait : `RegleTarif` n'a qu'une seule méthode et porte `@FunctionalInterface`. Le détail du calcul (libellés, étapes) est géré par `Calcul.avec(...)`, pas par la règle.

Pourquoi (principe ou pattern) : principe ISP. Une interface avec `appliquer()`, `description()`, `priorite()` et `estActive()` obligerait chaque règle, et chaque fausse règle des tests, à implémenter des méthodes inutiles. Avec une seule méthode, une règle s'écrit en une ligne de lambda, ce qu'utilisent les tests.

Ce que ça coûte : on ne peut pas demander à une règle de se décrire sans l'appliquer ; ajouter une méthode plus tard toucherait toutes les règles.
