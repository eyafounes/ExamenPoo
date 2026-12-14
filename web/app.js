'use strict';

// La page NE CALCULE AUCUN PRIX.
// Elle envoie seulement les quantités au serveur Java :
//   clic -> /api/simuler -> ServeurWeb -> moteur.simuler(panier) -> JSON -> ticket affiché.

const NOMS_RAYONS = { LIVRE: 'Librairie', ALIMENTAIRE: 'Épicerie', ELECTRONIQUE: 'Électronique' };
const SUR_CATEGORIE = { LIVRE: 'sur les livres', ALIMENTAIRE: "sur l'alimentaire", ELECTRONIQUE: "sur l'électronique" };
const CONTIENT_CATEGORIE = { LIVRE: 'des livres', ALIMENTAIRE: "de l'alimentaire", ELECTRONIQUE: "de l'électronique" };
const QUANTITE_MAX = 99;

const quantites = {};   // code produit -> quantité choisie
let numeroTicket = 0;

const boutonImprimer = document.getElementById('imprimer');
const resume = document.getElementById('resume');
const ticket = document.getElementById('ticket');
const attente = document.getElementById('attente');

// ---------- Petits outils d'affichage ----------

/** Crée un élément HTML avec une classe et un texte (textContent : jamais de HTML injecté). */
function element(balise, classe, texte) {
  const el = document.createElement(balise);
  if (classe) el.className = classe;
  if (texte !== undefined) el.textContent = texte;
  return el;
}

/** Met en forme un montant reçu du serveur (aucun calcul). */
function montant(valeur) {
  return valeur.toFixed(3) + ' DT';
}

function nombreArticles() {
  let total = 0;
  for (const code in quantites) total += quantites[code];
  return total;
}

// ---------- Promos : une ligne de promotions.txt devient une phrase ----------

function traduirePromo(ligne) {
  const mots = ligne.trim().split(/\s+/);
  const type = mots[0].toUpperCase();
  const suite = mots.slice(2).join(' ');   // pour SI_... : la promo enveloppée

  if (type === 'POURCENT') return { valeur: '−' + mots[1] + ' %', detail: 'sur tout le panier' };
  if (type === 'FIXE') return { valeur: '−' + mots[1] + ' DT', detail: 'sur le panier' };
  if (type === 'CATEGORIE') {
    const categorie = mots[1].toUpperCase();
    return { valeur: '−' + mots[2] + ' %', detail: SUR_CATEGORIE[categorie] || 'sur ' + mots[1].toLowerCase() };
  }
  if (type === 'QUANTITE') return { valeur: '−' + mots[2] + ' %', detail: 'dès ' + mots[1] + ' articles' };
  if (type === 'SI_TOTAL') {
    const promo = traduirePromo(suite);
    return { valeur: promo.valeur, detail: promo.detail + ', dès ' + mots[1] + ' DT d’achat' };
  }
  if (type === 'SI_CATEGORIE') {
    const promo = traduirePromo(suite);
    const categorie = mots[1].toUpperCase();
    return { valeur: promo.valeur, detail: promo.detail + ', si le panier contient ' + (CONTIENT_CATEGORIE[categorie] || mots[1].toLowerCase()) };
  }
  return { valeur: '', detail: ligne };    // type inconnu : on montre la ligne telle quelle
}

function afficherPromos(lignes) {
  const liste = document.getElementById('promos');
  liste.replaceChildren();
  for (const ligne of lignes) {
    const promo = traduirePromo(ligne);
    const etiquette = element('li', 'etiquette');
    etiquette.title = 'promotions.txt : ' + ligne;
    if (promo.valeur) etiquette.append(element('span', 'etiquette-valeur', promo.valeur));
    etiquette.append(element('span', 'etiquette-detail', promo.detail));
    liste.append(etiquette);
  }
}

// ---------- Rayons et boutons - / + ----------

function afficherRayons(catalogue) {
  const conteneur = document.getElementById('rayons');
  conteneur.replaceChildren();

  const categories = [];
  for (const produit of catalogue) {
    if (!categories.includes(produit.categorie)) categories.push(produit.categorie);
  }

  for (const categorie of categories) {
    const rayon = element('section', 'rayon');
    const titre = element('h3', 'rayon-titre', NOMS_RAYONS[categorie] || categorie.toLowerCase());
    const etagere = element('ul', 'etagere');
    for (const produit of catalogue) {
      if (produit.categorie === categorie) etagere.append(carteProduit(produit));
    }
    rayon.append(titre, etagere);
    conteneur.append(rayon);
  }
}

function carteProduit(produit) {
  quantites[produit.code] = 0;

  const carte = element('li', 'produit');
  const nom = element('p', 'produit-nom', produit.nom);
  const prix = element('p', 'produit-prix', montant(produit.prix));

  const zone = element('div', 'quantites');
  const moins = element('button', 'bouton-quantite', '−');
  const affichage = element('output', 'quantite', '0');
  const plus = element('button', 'bouton-quantite', '+');
  moins.type = 'button';
  plus.type = 'button';
  moins.disabled = true;
  moins.setAttribute('aria-label', 'Retirer un article : ' + produit.nom);
  plus.setAttribute('aria-label', 'Ajouter un article : ' + produit.nom);
  affichage.setAttribute('aria-label', 'Quantité de ' + produit.nom);

  function changer(ecart) {
    const nouvelle = quantites[produit.code] + ecart;
    quantites[produit.code] = Math.min(QUANTITE_MAX, Math.max(0, nouvelle));
    affichage.textContent = quantites[produit.code];
    moins.disabled = quantites[produit.code] === 0;
    plus.disabled = quantites[produit.code] === QUANTITE_MAX;
    carte.classList.toggle('dans-panier', quantites[produit.code] > 0);
    panierModifie();
  }
  moins.addEventListener('click', () => changer(-1));
  plus.addEventListener('click', () => changer(+1));

  zone.append(moins, affichage, plus);
  carte.append(nom, prix, zone);
  return carte;
}

function panierModifie() {
  const n = nombreArticles();
  resume.textContent = n === 0 ? 'Panier vide' : n + (n > 1 ? ' articles' : ' article') + ' dans le panier';
  boutonImprimer.disabled = n === 0;
  if (!ticket.hidden) ticket.classList.add('perime');   // l'ancien ticket ne correspond plus au panier
}

// ---------- Impression du ticket ----------

async function imprimerTicket() {
  const parametres = new URLSearchParams();
  for (const code in quantites) {
    if (quantites[code] > 0) parametres.append(code, quantites[code]);
  }

  boutonImprimer.disabled = true;
  try {
    const reponse = await fetch('/api/simuler?' + parametres);
    const donnees = await reponse.json();
    if (!reponse.ok) throw new Error(donnees.erreur || 'erreur du serveur');
    afficherTicket(donnees);
  } catch (erreur) {
    afficherErreur('Le calcul a échoué : ' + erreur.message);
  } finally {
    boutonImprimer.disabled = nombreArticles() === 0;
  }
}

function ligneTicket(classe, libelle, valeur, quantite) {
  const ligne = element('li', 'ticket-ligne ' + classe);
  ligne.append(element('span', 'libelle', libelle));
  if (quantite !== undefined) ligne.append(element('span', 'qte', 'x' + quantite));
  ligne.append(element('span', 'montant', valeur));
  return ligne;
}

function afficherTicket(donnees) {
  numeroTicket += 1;
  ticket.replaceChildren();

  const entete = element('header', 'ticket-entete');
  entete.append(
    element('p', 'ticket-magasin', 'Le petit marché'),
    element('p', 'ticket-info', 'ticket n° ' + String(numeroTicket).padStart(4, '0') + ' · ' + new Date().toLocaleString('fr-FR'))
  );

  const articles = element('ul', 'ticket-liste');
  for (const ligne of donnees.lignes) {
    articles.append(ligneTicket('', ligne.nom, montant(ligne.sousTotal), ligne.quantite));
  }

  const calcul = element('ul', 'ticket-liste');
  calcul.append(ligneTicket('', 'Total brut', montant(donnees.totalBrut)));
  for (const etape of donnees.etapes) {
    const signe = etape.variation >= 0 ? '+' : '';
    calcul.append(ligneTicket('ticket-etape', etape.libelle, signe + montant(etape.variation)));
  }

  const total = element('div', 'ticket-total');
  total.append(element('span', '', 'Total à payer'), element('strong', '', montant(donnees.total)));

  ticket.append(
    entete,
    element('hr', 'ticket-trait'),
    articles,
    element('hr', 'ticket-trait'),
    calcul,
    total,
    element('p', 'ticket-merci', 'Merci de votre visite'),
    element('div', 'code-barres')
  );
  sortirTicket();
}

function afficherErreur(message) {
  ticket.replaceChildren(element('p', 'ticket-erreur', message));
  sortirTicket();
}

/** Relance l'animation de sortie à chaque impression. */
function sortirTicket() {
  attente.hidden = true;
  ticket.hidden = false;
  ticket.classList.remove('perime', 'imprime');
  void ticket.offsetWidth;            // force le navigateur à "oublier" l'animation précédente
  ticket.classList.add('imprime');
}

// ---------- Démarrage ----------

async function demarrer() {
  try {
    const [catalogue, promotions] = await Promise.all([
      fetch('/api/catalogue').then(r => r.json()),
      fetch('/api/promotions').then(r => r.json())
    ]);
    afficherRayons(catalogue);
    afficherPromos(promotions);
  } catch (erreur) {
    document.getElementById('rayons').replaceChildren(
      element('p', 'ticket-erreur', 'Impossible de joindre le serveur Java. Lancez MainWeb puis rechargez la page.')
    );
  }
}

boutonImprimer.addEventListener('click', imprimerTicket);
demarrer();
