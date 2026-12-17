# SmartDungeon

Jeu de rôle solo dans un univers d'horreur post-apocalyptique, où une IA joue le rôle du maître du jeu.
Le joueur décrit ses actions, l'IA raconte la suite, et les jets de dés sont calculés côté Java.

| Partie   | Technologies                                   | Dossier     |
|----------|------------------------------------------------|-------------|
| Backend  | Java 17+, Spring Boot 4.2, Spring AI 2.1       | `backend/`  |
| IA       | Ollama en local (`qwen3:4b` + `nomic-embed-text` pour le RAG) | – |
| Base     | H2 dans un fichier (`backend/data/`), rien à installer | –     |
| Frontend | React 19 + TypeScript, Vite                    | `frontend/` |

---

## Prérequis

- **JDK 17 ou plus** (IntelliJ peut l'installer : File > Project Structure > SDK)
- **Node.js 20.19+ ou 22.12+** : `node -v` pour vérifier
- **Ollama** : https://ollama.com, puis télécharger les modèles une seule fois :
  ```
  ollama pull qwen3:4b
  ollama pull nomic-embed-text    # pour le RAG (facultatif : sans lui, le jeu tourne sans RAG)
  ```
- Maven n'est pas nécessaire : le projet contient le Maven Wrapper (`mvnw`).

## Lancer le projet

Il faut 3 choses en route : Ollama, le backend et le frontend.

**1. Ollama** : il tourne en général déjà en arrière-plan après l'installation. Sinon :
```
ollama serve
```

**2. Backend** (port 8080) :
```
cd backend
.\mvnw.cmd spring-boot:run      # Windows (PowerShell)
./mvnw spring-boot:run          # Mac / Linux
```
Ou dans IntelliJ : ouvrir le dossier `backend/` et lancer `SmartDungeonApplication`.

**3. Frontend** (port 5173) :
```
cd frontend
npm install        # la première fois seulement
npm run dev        # avec le vrai back
npm run demo       # ou : données factices, sans back ni Ollama
```
Puis ouvrir http://localhost:5173, créer un compte, puis « Nouvelle partie ».

> Les appels `/api/...` du front sont redirigés vers le backend par Vite (voir `frontend/vite.config.ts`) : pas de configuration CORS à faire.

## API

Le contrat complet (10 routes, noms de champs, exemples JSON) est dans **`frontend/CONTRAT_API.md`**.
Toutes les routes `/api/parties/**` demandent l'en-tête `Authorization: Bearer <jeton>` (obtenu à la connexion), sinon **401**.

| Méthode | URL                                  | Rôle |
|---------|--------------------------------------|------|
| POST    | `/api/auth/inscription`, `/api/auth/connexion` | Compte et jeton |
| GET     | `/api/parties`                       | Mes parties |
| POST    | `/api/parties/questions`, `/apercu`, `/aleatoire` | Création guidée du survivant (IA) |
| POST    | `/api/parties`                       | Crée la partie et son scénario (IA) |
| GET     | `/api/parties/{id}`                  | État complet d'une partie |
| POST    | `/api/parties/{id}/tours`            | Joue un tour (réponse d'un coup) |
| POST    | `/api/parties/{id}/tours/stream`     | Joue un tour en streaming : **utilisée par l'écran de jeu** |
| POST    | `/api/parties/{id}/abandon`          | Abandonne la partie |
| GET     | `/api/statut`                        | Ollama répond ? modèle ? RAG prêt ? (sans jeton) |

Erreurs : un `ProblemDetail` JSON dont le front affiche `detail` (400, 401, 404, 409, 503 si Ollama est arrêté).

## Un tour de jeu : Java tranche, l'IA raconte

1. **Java** choisit la caractéristique d'après les mots de l'action (« je cours » → AGILITÉ), lance le d20,
   compare total et seuil, et décide des conséquences : dégâts, soin, objet trouvé (`TourService`, `Partie`).
   Le jet part tout de suite au front (le dé s'affiche avant le récit).
2. **L'IA** raconte en streaming, avec ces conséquences imposées (prompt `maitre-du-jeu.txt`).
3. **L'IA** relit son récit et répond en JSON : objectif atteint ? objet trouvé ? nouveau lieu ? situation, 3 idées
   (prompt `tour-analyse.txt`).
4. **Java** vérifie (pas d'objectif validé sur un échec, pas d'objet hors règle…) puis enregistre.
   Un arc fini passe à TERMINE (son retournement devient visible) et débloque le suivant ; le dernier = victoire ; 0 PV = mort.

Les réponses JSON de l'IA (création, scénario, analyse) sont contraintes par un schéma envoyé à Ollama,
puis vérifiées par Java (`ValidationIA`, ex. caractéristiques 3/2/1/0) : un 2e essai si c'est faux, puis une valeur de secours.

## Comment l'IA reste fluide et cohérente

- **Streaming** : le joueur lit la réponse pendant qu'Ollama l'écrit.
- **Mode « réflexion » de qwen3 coupé** (`.disableThinking()` dans `ReglagesIA`) : réponses bien plus rapides, et pas de texte parasite autour du JSON.
- **Modèle gardé chargé** : préchauffage au démarrage du backend + `keep-alive=30m` ; fini les 10 s d'attente à la première action.
- **Session memory** (Spring AI Session, `MaitreDuJeuConfig`) : chaque partie est une session (`partie-{id}`) stockée en base H2. L'historique survit aux redémarrages.
  Quand une partie dépasse 14 tours, les plus anciens sont **résumés par l'IA en tâche de fond** (compaction) : seuls le résumé et les 6 derniers tours sont envoyés à Ollama, donc les réponses restent rapides même après 50 tours. L'intro n'est jamais résumée.
- **Contexte de 4096 tokens** (`num-ctx`) : assez pour le prompt système, le résumé et les 6 derniers tours, sans gaspiller de mémoire.
- **RAG** (`LoreService`, `LoreAdvisor`) : les fichiers `resources/lore/*.md` sont découpés (une section `##` = un passage) et vectorisés au démarrage avec `nomic-embed-text`. À chaque action, les passages les plus proches sont ajoutés au prompt comme notes pour le MJ. Si le modèle d'embedding manque, le jeu continue sans RAG (`/api/statut` l'indique).

Tous ces réglages sont dans `application.yaml` (sections Ollama, Session memory et `smartdungeon.*`).

## Structure

```
backend/
  src/main/java/com/smartdungeon/
    config/       MaitreDuJeuConfig (clients IA, session memory), ReglagesIA (options Ollama),
                  AuthIntercepteur + WebConfig (jeton), JeuProperties
    controller/   AuthController, PartieController, StatutController, DeController
    dto/          Records du contrat d'API (mêmes noms que frontend/src/types/api.ts)
    exception/    GestionnaireErreurs, ErreurJeu (401/404/409…), ErreursIA (pannes Ollama)
    ia/           AppelIA (appels JSON + 2e essai), ReponsesIA (formes JSON), ValidationIA, Prompts
    model/        Entités JPA : Partie (règles), Survivant, Arc, Objectif, Tour, JetDe, Joueur
    repository/   Repositories Spring Data
    service/      AuthService, JetonService, CreationService, TourService, PartieService,
                  LoreService + LoreAdvisor (RAG), PrechauffageService, Convertisseur (entités → DTO)
  src/main/resources/
    application.yaml            Modèle, contexte, mémoire, RAG, températures, jeton...
    prompts/*.txt               Prompts du MJ (narration, analyse, création, scénario)
    lore/*.md                   Univers du jeu, utilisé par le RAG
  data/                         Base H2 (créée au lancement, ignorée par Git)
frontend/
  CONTRAT_API.md         Le contrat d'API entre le front et le back
  src/
    pages/               Connexion, Inscription, Mes parties, Nouvelle partie, Jeu
    services/apiHttp.ts  Appels au back (dont jouerTourEnFlux pour le streaming)
    services/apiBouchons.ts  Données factices pour npm run demo
    types/api.ts         Types calqués sur les DTO Java
```

**Régler le maître du jeu** : modifiez `prompts/maitre-du-jeu.txt` (ton, longueur des réponses, règles), puis relancez le backend.

**Changer le lore** : `lore/*.md`, puis relancez le backend.

**Repartir de zéro** : arrêtez le backend et supprimez `backend/data/`. Pour regarder la base : http://localhost:8080/h2-console (JDBC URL `jdbc:h2:file:./data/smartdungeon`, utilisateur `sa`, sans mot de passe).

**Changer de modèle** : `ollama pull <modèle>`, puis `spring.ai.ollama.chat.model: <modèle>` dans `application.yaml` (si le nouveau modèle ne gère pas le mode « réflexion », retirez `.disableThinking()` dans `ReglagesIA`).

## Travailler à plusieurs avec Git

**Règle d'or : on ne pousse jamais directement sur `main`.** `main` doit toujours démarrer.

Avant de commencer une tâche :
```
git checkout main
git pull
git checkout -b feature/nom-court-de-la-tache
```

Pendant le travail, des petits commits clairs :
```
git add .
git commit -m "Ajoute le calcul des points de vie"
```

Quand la tâche est finie :
```
git push -u origin feature/nom-court-de-la-tache
```
Puis sur GitHub : **Compare & pull request**, un autre membre relit, et on fusionne dans `main`.

Conseils :
- Une branche = une carte Trello. Nommez la branche comme la carte.
- Faites `git pull` sur `main` souvent, et ramenez `main` dans votre branche (`git merge main`) avant d'ouvrir la PR pour régler les conflits chez vous.
- Deux personnes sur le même fichier en même temps = conflit assuré : répartissez-vous les fichiers.
- Lancez `.\mvnw.cmd test` (backend) et `npm run build` (frontend) avant d'ouvrir une PR.
