# Front Dernier Signal : pages et contrat d'API

## Lancer le front

```
cd frontend
npm install        # ajoute react-router
npm run demo       # données factices, sans back : http://localhost:5173
npm run dev        # vrai back Spring Boot (port 8080, via le proxy de Vite)
```

En mode démo (pastille « démo » sous le logo), n'importe quel identifiant fonctionne, on retrouve les parties
de Léa, Marco et Inès, et un rechargement de page remet les données à zéro.
`VITE_API_URL` (fichier `.env`, facultatif) permet de viser un back sur une autre adresse.

## Pages

| Route              | Page                | Fichier                          |
|--------------------|---------------------|----------------------------------|
| `/connexion`       | Connexion           | `pages/ConnexionPage.tsx`        |
| `/inscription`     | Créer un compte     | `pages/InscriptionPage.tsx`      |
| `/parties`         | Mes parties         | `pages/MesPartiesPage.tsx`       |
| `/nouvelle-partie` | Création guidée     | `pages/NouvellePartiePage.tsx`   |
| `/jeu/:id`         | Écran de jeu (maquette C) | `pages/JeuPage.tsx`        |

Toutes les pages sauf Connexion et Inscription demandent d'être connecté (`components/RoutesGardees.tsx`).
Les types TypeScript sont dans `src/types/api.ts`, les appels dans `src/services/apiHttp.ts`
(et leurs bouchons dans `src/services/apiBouchons.ts`).

## Authentification

- `POST /api/auth/connexion` renvoie un jeton. Le front l'envoie ensuite sur **chaque** appel :
  `Authorization: Bearer <jeton>`.
- Une réponse **401** sur une autre route que `/api/auth/*` déconnecte le joueur et le renvoie vers `/connexion`.
- Erreurs : le front affiche le champ `detail` du `ProblemDetail` renvoyé par le back (`GestionnaireErreurs`).

## Les 10 routes

Les 8 routes du dossier de conception, plus 2 routes pour la création guidée (9 et 10).
Les noms de champs JSON doivent être **exactement** ceux-ci (mêmes noms dans les records Java).

### 1. `POST /api/auth/inscription` → 201

```json
{ "pseudo": "lea", "email": "lea@exemple.fr", "motDePasse": "motdepasse" }
```
Réponse :
```json
{ "id": 1, "pseudo": "lea", "email": "lea@exemple.fr" }
```
Le front enchaîne directement sur la connexion.

### 2. `POST /api/auth/connexion` → 200 (401 si identifiants faux)

`identifiant` = pseudo **ou** e-mail (le formulaire de la maquette accepte les deux).
```json
{ "identifiant": "lea", "motDePasse": "motdepasse" }
```
```json
{ "jeton": "3f1c…", "pseudo": "lea" }
```

### 3. `GET /api/parties` → 200

Les parties du joueur connecté, de la plus récente à la plus ancienne.
```json
[
  {
    "id": 1,
    "nomSurvivant": "Léa Marchand",
    "lieuActuel": "Supermarché de Saint-Aubin",
    "numeroTour": 12,
    "statut": "EN_COURS",
    "pv": 14,
    "pvMax": 20,
    "arc": { "ordre": 2, "titre": "Le convoi de l'hôpital", "objectifsAtteints": 2, "objectifsTotal": 3 },
    "derniereNarration": "Tu te plaques contre le métal froid…",
    "dateDerniereAction": "2026-12-17T08:15:00"
  }
]
```
`arc` = arc en cours (ou dernier arc atteint pour une partie terminée), `null` s'il n'y en a pas.

### 4. `POST /api/parties/apercu` → 200

Génère le survivant **sans rien sauvegarder**. `reponses` = réponses aux questions du MJ (route 9), liste vide sinon.
```json
{
  "nom": "Léa Marchand",
  "histoire": "Infirmière aux urgences de Rouen…",
  "reponses": [ { "question": "Qu'as-tu emporté en fuyant ?", "reponse": "Une trousse de secours" } ]
}
```
Réponse (record `SurvivantGenere`) :
```json
{
  "metier": "Infirmière",
  "caracteristiques": { "FORCE": 1, "AGILITE": 2, "PERCEPTION": 3, "SANG_FROID": 0 },
  "justifications": { "FORCE": "porte des patients", "AGILITE": "réflexes des urgences", "PERCEPTION": "œil clinique", "SANG_FROID": "hantée par le départ" },
  "inventaire": ["Trousse de secours", "Lampe torche", "Pied-de-biche"],
  "queteFinale": "Retrouver Hugo, ton petit frère, évacué par le convoi de l'hôpital."
}
```
`metier` et `justifications` sont facultatifs pour le front, mais ils rendent la création bien plus parlante à l'oral.

### 5. `POST /api/parties` → 201

Même corps que l'aperçu, **plus le survivant affiché dans l'aperçu** : le back le réutilise tel quel
au lieu d'appeler `genererSurvivant` une deuxième fois (sinon le joueur obtiendrait un autre survivant que celui qu'il a validé).
```json
{ "nom": "…", "histoire": "…", "reponses": [], "survivant": { "...": "le SurvivantGenere de l'aperçu" } }
```
Réponse : un `PartieDto` (route 6), avec le tour 0 (situation de départ).

### 6. `GET /api/parties/{id}` → 200 (404 si la partie n'existe pas ou n'est pas au joueur)

```json
{
  "id": 1,
  "statut": "EN_COURS",
  "lieuActuel": "Supermarché de Saint-Aubin",
  "numeroTour": 12,
  "queteFinale": "Retrouver Hugo, ton petit frère, évacué par le convoi de l'hôpital.",
  "survivant": {
    "nom": "Léa Marchand",
    "histoire": "…",
    "pv": 14,
    "pvMax": 20,
    "caracteristiques": { "FORCE": 1, "AGILITE": 2, "PERCEPTION": 3, "SANG_FROID": 0 },
    "etats": ["EPUISE"],
    "inventaire": [ { "nom": "Bandages", "description": null, "quantite": 2 } ]
  },
  "arcs": [
    {
      "ordre": 1,
      "titre": "La radio du toit",
      "statut": "TERMINE",
      "retournement": "La voix à la radio n'était pas celle d'un secouriste…",
      "objectifs": [ { "ordre": 1, "libelle": "Monter sur le toit", "atteint": true } ]
    },
    { "ordre": 3, "titre": "Le pont de Caen", "statut": "VERROUILLE", "retournement": null, "objectifs": [] }
  ],
  "tours": [
    {
      "numero": 12,
      "actionJoueur": "Je me plaque derrière les caisses renversées.",
      "jet": { "caracteristique": "AGILITE", "de": 13, "modificateur": 2, "seuil": 14, "total": 15, "reussi": true, "resultat": "REUSSITE" },
      "narration": "Tu te plaques contre le métal froid…",
      "situation": "La porte de service est entrouverte. Que fais-tu ?"
    }
  ],
  "choix": ["Ramasser le talkie", "Fouiller la réserve", "Fuir par le quai"]
}
```
- `tours` : du plus ancien au plus récent ; le **dernier** donne la narration et la situation affichées.
  Au tour 0, `actionJoueur` et `jet` valent `null`.
- `retournement` : envoyer `null` tant que l'arc n'est pas `TERMINE` (le front masque aussi le titre des arcs `VERROUILLE`).
- `resultat` reprend l'enum `Resultat` (`ECHEC_CRITIQUE`, `ECHEC`, `REUSSITE`, `REUSSITE_CRITIQUE`).
- `choix` : idées d'actions du MJ, facultatif.

### 7. `POST /api/parties/{id}/tours` → 200 (400 si la partie est terminée)

```json
{ "texte": "Je ramasse le talkie et j'écoute." }
```
Réponse (`TourDto`) :
```json
{
  "numero": 13,
  "actionJoueur": "Je ramasse le talkie et j'écoute.",
  "narration": "…",
  "situation": "… Que fais-tu ?",
  "jet": { "caracteristique": "PERCEPTION", "de": 17, "modificateur": 3, "seuil": 12, "total": 20, "reussi": true, "resultat": "REUSSITE" },
  "survivant": { "...": "même forme que dans PartieDto" },
  "arcs": [ "...même forme que dans PartieDto" ],
  "statut": "EN_COURS",
  "choix": ["…", "…", "…"],
  "lieuActuel": "Réserve du supermarché"
}
```
`lieuActuel` (ajouté) : le lieu à la fin du tour, quand le récit fait changer de lieu.

### 7 bis. `POST /api/parties/{id}/tours/stream` (streaming, utilisée par l'écran de jeu)

Même corps que la route 7. Réponse en Server-Sent Events, dans l'ordre :
- `event: jet` : le `JetDto`, dès que Java a lancé le dé (la carte du dé s'affiche avant le récit) ;
- `event: morceau` (plusieurs fois) : `{ "texte": "…" }`, le récit pendant qu'Ollama l'écrit ;
- `event: tour` : le `TourDto` final, identique à la route 7 ;
- `event: erreur` : `{ "message": "…" }` si Ollama tombe en cours de route.

Les erreurs avant le début du flux (404, 400 partie terminée, 401) sont des `ProblemDetail` JSON classiques.
Côté front : `api.jouerTourEnFlux(id, { texte }, { onJet, onMorceau })` (vrai back et bouchons).
Le front détecte seul un retournement (un arc qui passe à `TERMINE`) et la fin de partie (`MORT` ou `VICTOIRE`).
Il attend jusqu'à 120 s avant d'abandonner.

### 8. `POST /api/parties/{id}/abandon` → 204

Pas de corps. La partie passe à `ABANDONNEE`.

### 9. `POST /api/parties/questions` → 200 (création guidée)

Le MJ lit l'histoire et pose 0 à 3 questions sur ce qui manque (prompt `prompts/creation-questions.txt`).
```json
{ "nom": "Nora Valin", "histoire": "Je vivais seule dans un appartement de Caen quand les sirènes ont retenti." }
```
```json
{
  "complet": false,
  "questions": [
    { "id": "METIER", "question": "Que faisais-tu avant la chute ?", "suggestions": ["Infirmière aux urgences", "Pompier volontaire", "Professeur de lycée"] },
    { "id": "BUT", "question": "Qui ou quoi cherches-tu à retrouver ?", "suggestions": ["Retrouver ma sœur", "Rejoindre la zone de quarantaine", "Trouver l'origine du signal radio"] }
  ]
}
```
`complet: true` (ou une liste vide) : le front passe directement à l'aperçu.
Les 4 repères : `METIER`, `BUT`, `FORCE_FAIBLESSE`, `EQUIPEMENT`.

### 10. `POST /api/parties/aleatoire` → 200 (survivant au hasard)

Corps vide (`{}`). Le MJ invente un survivant complet (prompt `prompts/creation-aleatoire.txt`).
```json
{
  "nom": "Inès Carpentier",
  "histoire": "Mécanicienne dans un garage de Falaise… J'ai peur du noir depuis toute petite…",
  "survivant": {
    "metier": "Mécanicienne",
    "caracteristiques": { "FORCE": 2, "AGILITE": 3, "PERCEPTION": 1, "SANG_FROID": 0 },
    "justifications": { "FORCE": "bras de garagiste", "AGILITE": "pilote dans le sang", "PERCEPTION": "à l'oreille du moteur", "SANG_FROID": "peur du noir" },
    "inventaire": ["Caisse à outils", "Jerrican vide", "Clé à molette"],
    "queteFinale": "Retrouver ton père, disparu en allant chercher du carburant."
  }
}
```
Le front remplit le formulaire et affiche l'aperçu : le joueur peut commencer tout de suite (route 5).

## Records Java à ajouter (package `dto`)

```java
public record ReponseCreation(String question, String reponse) {}

public record CreationDto(
        @NotBlank @Size(max = 60) String nom,
        @NotBlank @Size(max = 1000) String histoire,
        List<ReponseCreation> reponses,      // peut être null ou vide
        SurvivantGenere survivant            // null pour l'aperçu, rempli pour la création
) {}

public record SurvivantGenere(
        String metier,
        Map<Caracteristique, Integer> caracteristiques,
        Map<Caracteristique, String> justifications,
        List<String> inventaire,
        String queteFinale
) {}

public record QuestionCreation(String id, String question, List<String> suggestions) {}
public record QuestionsCreation(boolean complet, List<QuestionCreation> questions) {}
public record SurvivantAleatoire(String nom, String histoire, SurvivantGenere survivant) {}
```

## Notes pour l'IA (qwen3:4b)

- Les 3 prompts de création sont dans `backend/src/main/resources/prompts/` :
  `creation-questions.txt`, `creation-survivant.txt`, `creation-aleatoire.txt`. Le message utilisateur contient
  le nom, l'histoire et les réponses ; la sortie structurée de Spring AI (`.entity(QuestionsCreation.class)`, etc.)
  ajoute elle-même le format JSON attendu.
- Ces 3 appels se font **sans** la mémoire de conversation (la partie n'existe pas encore).
- Températures conseillées : questions 0.3 (réponses stables), aperçu 0.6, survivant au hasard 0.9 (variété).
- qwen3 « réfléchit » avant de répondre : désactiver ce mode accélère nettement la réponse et évite du texte
  parasite autour du JSON (option `think: false` d'Ollama, ou `/no_think` à la fin du message utilisateur ;
  l'option exacte dépend de la version de Spring AI, à vérifier).
- Java arbitre : vérifier que les caractéristiques valent bien 3, 2, 1 et 0 (une fois chacune) et que
  l'inventaire a 3 objets. Sinon, un nouvel essai, puis une valeur de secours.
- Modèle utilisé : `qwen3:4b` (`spring.ai.ollama.chat.model` dans `application.yaml`), à installer avec
  `ollama pull qwen3:4b`.
