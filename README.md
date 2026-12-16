# SmartDungeon

Jeu de rôle solo dans un univers d'horreur post-apocalyptique, où une IA joue le rôle du maître du jeu.
Le joueur décrit ses actions, l'IA raconte la suite, et les jets de dés sont calculés côté Java.

| Partie   | Technologies                                   | Dossier     |
|----------|------------------------------------------------|-------------|
| Backend  | Java 17+, Spring Boot 4.2, Spring AI 2.1       | `backend/`  |
| IA       | Ollama en local (modèle `mistral` par défaut)  | –           |
| Frontend | React 19 + TypeScript, Vite                    | `frontend/` |

---

## Prérequis

- **JDK 17 ou plus** (IntelliJ peut l'installer : File > Project Structure > SDK)
- **Node.js 20.19+ ou 22.12+** : `node -v` pour vérifier
- **Ollama** : https://ollama.com, puis télécharger le modèle une seule fois :
  ```
  ollama pull mistral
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
npm run dev
```
Puis ouvrir http://localhost:5173

> Les appels `/api/...` du front sont redirigés vers le backend par Vite (voir `frontend/vite.config.ts`) : pas de configuration CORS à faire.

## API

| Méthode | URL                                   | Corps JSON                              | Réponse                                   |
|---------|---------------------------------------|-----------------------------------------|-------------------------------------------|
| POST    | `/api/des/lancer`                     | `{ "nombreDes": 1, "nombreFaces": 20 }` | `{ nombreDes, nombreFaces, des, total }`  |
| POST    | `/api/parties/{partieId}/actions`     | `{ "action": "J'ouvre la porte" }`      | `{ partieId, narration }`                 |

- `partieId` est généré par le front (UUID). L'IA garde en mémoire l'historique de chaque partie tant que le backend tourne.
- Si Ollama n'est pas lancé, l'API répond **503** avec un message clair.
- Les erreurs de validation répondent **400** avec le détail dans `detail`.

## Structure

```
backend/
  src/main/java/com/smartdungeon/
    config/       MaitreDuJeuConfig : client IA + mémoire de conversation
    controller/   DeController, PartieController (endpoints REST)
    dto/          Objets échangés avec le front (records)
    exception/    GestionnaireErreurs : erreurs -> JSON
    model/        Entités du jeu (Personnage, Stats...) à créer
    service/      DeService (dés), MaitreDuJeuService (IA)
  src/main/resources/
    application.properties      Modèle Ollama, température...
    prompts/maitre-du-jeu.txt   Personnalité et règles du MJ
frontend/
  src/
    api/client.ts        Appels au backend
    components/          Scene (récit + saisie), LanceurDe
    types.ts             Types calqués sur les DTO Java
    index.css            Couleurs du thème (variables CSS)
```

**Régler le maître du jeu** : modifiez `prompts/maitre-du-jeu.txt` (ton, longueur des réponses, règles), puis relancez le backend.

**Changer de modèle** : `ollama pull <modèle>`, puis `spring.ai.ollama.chat.model=<modèle>` dans `application.properties`.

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
