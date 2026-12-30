# Moteur de règles de tarification

Examen POO avancée & Design Patterns · 1re année Cycle Ingénieur · 2026/2027


## Compiler, lancer, tester

Prérequis : JDK 22 ou plus récent (projet testé avec le JDK 22). JUnit 5 pour les tests.

### Avec IntelliJ IDEA

1. File → Open → choisir le dossier du projet (celui qui contient `src`).
2. Clic droit sur `src` → Mark Directory as → Sources Root.
3. Clic droit sur `test` → Mark Directory as → Test Sources Root.
4. File → Project Structure → Project : choisir le JDK installé (22 ou plus récent).
5. Compiler : Build → Build Project.
6. Lancer : ouvrir `src/tarification/Main.java` → flèche verte → Run.
   Le Working directory doit être le dossier du projet, là où se trouve `promotions.txt`.
7. Tester : ouvrir un fichier de test → `Alt + Entrée` sur `@Test` → Add 'JUnit5' to classpath, puis clic droit sur `test` → Run 'All Tests' → 19 tests verts.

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
java -jar junit-platform-console-standalone-1.11.4.jar execute -cp "out;out-test" --scan-classpath
```

## Fiches diagnostic

### Fiche 1 : Strategy (+ OCP)

**Ce qu'on a fait :** on a créé une interface `RegleTarif` avec une seule méthode, `appliquer`. Chaque type de remise a sa propre classe : `RemiseGlobale`, `RemiseFixe`, `RemiseCategorie`, `RemiseQuantite`. La taxe aussi : `Taxe`.

**Pourquoi (principe ou pattern) :** pattern Strategy et principe OCP.
- Problème détecté : avec toutes les remises dans un grand `if / else if`, il faut modifier ce code à chaque nouvelle promo, et on risque de casser les anciennes.
- Solution : pour ajouter un type de remise, on ajoute une classe. On ne touche ni au moteur ni aux autres règles.

**Ce que ça coûte :** on a 5 petites classes au lieu d'une seule méthode. Toutes les règles reçoivent les mêmes informations (le panier et le calcul). Si une règle a besoin d'autre chose, comme la carte de fidélité du client, il faut changer l'interface ou le panier.

### Fiche 2 : Composite (+ LSP)

**Ce qu'on a fait :** on a créé deux règles qui contiennent d'autres règles. `SequenceRegles` les applique toutes, l'une après l'autre. `MeilleureOffre` les essaie toutes et garde le prix le plus bas.

**Pourquoi (principe ou pattern) :** pattern Composite et principe LSP.
- Problème détecté : le magasin veut combiner des promos, par exemple « -5 % ou -10 DT, la meilleure des deux ». Le moteur devrait alors traiter différemment une règle seule et un groupe de règles.
- Solution : un groupe de règles est aussi une `RegleTarif`. Le moteur l'utilise comme une règle simple, sans voir la différence.

**Ce que ça coûte :** si le prix est faux, il est plus difficile de trouver quelle règle a fait l'erreur. C'est pour cela qu'on garde chaque étape du calcul dans `EtapeCalcul`. De plus, `MeilleureOffre` calcule toutes les offres pour n'en garder qu'une.

### Fiche 3 : Decorator (+ OCP)

**Ce qu'on a fait :** `PromoConditionnelle` contient une autre règle et une condition. Si la condition est vraie, la règle est appliquée. Sinon, le prix ne change pas. Exemple : `SI_TOTAL 1000 FIXE 100` donne -100 DT si le panier vaut au moins 1000 DT.

**Pourquoi (principe ou pattern) :** pattern Decorator et principe OCP.
- Problème détecté : pour ajouter une condition, il faudrait un `if` dans chaque règle, ou une nouvelle classe pour chaque cas (`RemiseFixeSiTotal`, `RemiseGlobaleSiTotal`…).
- Solution : on enveloppe la règle avec une condition. La règle d'origine n'est pas modifiée.

**Ce que ça coûte :** il faut lire deux classes pour comprendre la promo. Si la condition est fausse, le ticket n'affiche rien : le client ne sait pas pourquoi il n'a pas eu la remise.

### Fiche 4 : Builder (+ SRP)

**Ce qu'on a fait :** `PolitiqueTarifBuilder` rassemble les remises et les taxes. Sa méthode `construire()` met toujours les remises d'abord et les taxes à la fin. Elle refuse une politique vide.

**Pourquoi (principe ou pattern) :** pattern Builder et principe SRP.
- Problème détecté : l'ordre change le prix. Pour 200 DT, avec -100 DT et une TVA de 10 % :
  - remise puis TVA : (200 − 100) × 1,10 = 110 DT (correct) ;
  - TVA puis remise : 200 × 1,10 − 100 = 120 DT (faux).
- Solution : l'ordre est décidé à un seul endroit, dans `construire()`. Même si on ajoute la TVA en premier, elle est appliquée en dernier.

**Ce que ça coûte :** une classe de plus. L'ordre est fixe : pour ajouter des frais de livraison, par exemple, il faudrait modifier le Builder.

### Fiche 5 : Factory (+ OCP)

**Ce qu'on a fait :** `FabriqueRegles` lit les lignes de `promotions.txt` et crée les règles. Exemple : `CATEGORIE LIVRE 20` crée une `RemiseCategorie` de 20 % sur les livres.

**Pourquoi (principe ou pattern) :** pattern Factory et principe OCP.
- Problème détecté : les promos changent chaque semaine. Si elles sont écrites dans le code, il faut le modifier et recompiler à chaque fois.
- Solution : on change seulement le fichier texte. Pour un nouveau type de règle, on l'ajoute avec `enregistrer(...)`, sans modifier la méthode `creer()`.

**Ce que ça coûte :** une faute dans le fichier est découverte seulement au lancement du programme. On affiche donc un message qui montre la ligne fausse et explique l'erreur. Le code utilise aussi des lambdas, plus difficiles à lire qu'un `switch`.

### Fiche 6 : SRP, une classe = une responsabilité

**Ce qu'on a fait :** chaque classe a un seul travail :
- `MoteurTarification` lance le calcul du prix ;
- `AffichageTicket` met le ticket en forme ;
- `FabriqueRegles` crée les règles à partir du texte ;
- `PolitiqueTarifBuilder` met les règles dans l'ordre ;
- `ServeurWeb` fait le lien entre la page web et le moteur.

**Pourquoi (principe ou pattern) :** principe SRP.
- Problème détecté : si une classe calcule le prix et affiche le ticket, changer l'affichage peut casser le calcul.
- Solution : on sépare les deux. La preuve : on a ajouté la version web sans modifier le moteur ni les règles.

**Ce que ça coûte :** on a beaucoup de petites classes. Il faut ouvrir plusieurs fichiers pour suivre un calcul complet.

### Fiche 7 : DIP, le moteur dépend d'une interface

**Ce qu'on a fait :** `MoteurTarification` reçoit une `RegleTarif` dans son constructeur. Il ne crée jamais de règle lui-même. Les règles sont créées dans `Main`, `MainWeb`, `FabriqueRegles` et `PolitiqueTarifBuilder`.

**Pourquoi (principe ou pattern) :** principe DIP.
- Problème détecté : si le moteur fait `new RemiseGlobale(5)`, il faut le modifier à chaque changement de promo. On ne peut pas non plus le tester seul.
- Solution : le moteur connaît seulement l'interface. On peut changer les promos sans le modifier, et le tester avec une fausse règle.

**Ce que ça coûte :** en lisant le moteur, on ne voit pas quelles promos sont appliquées. Il faut regarder `Main` ou `MainWeb`, et `promotions.txt`.

### Fiche 8 : ISP, une petite interface

**Ce qu'on a fait :** l'interface `RegleTarif` a une seule méthode : `appliquer`.

**Pourquoi (principe ou pattern) :** principe ISP.
- Problème détecté : avec d'autres méthodes comme `description()` ou `priorite()`, chaque règle devrait les écrire, même si elle n'en a pas besoin.
- Solution : on garde seulement la méthode utile à toutes les règles. Dans les tests, on peut écrire une fausse règle en une ligne.

**Ce que ça coûte :** on ne peut pas demander à une règle sa description sans l'appliquer. Si on ajoute une méthode obligatoire plus tard, il faudra modifier toutes les règles.
