# SmartDungeon

Jeu de rôle solo, univers horreur post-apocalyptique : le joueur décrit ses actions, une IA locale (Ollama) joue le maître du jeu, et les jets de dés sont calculés côté Java. Projet d'équipe de formation (5 personnes, temps limité) : privilégier des solutions simples et lisibles.

Réponds et commente le code **en français**.

## Stack

| Partie   | Technologies                                                        | Dossier     |
|----------|---------------------------------------------------------------------|-------------|
| Backend  | Java 17, Spring Boot 4.2, Spring AI 2.1, Spring Data JPA, Lombok    | `backend/`  |
| IA       | Ollama en local, modèle `qwen3:4b`                                  | –           |
| BDD      | PostgreSQL dans un conteneur Docker                                 | –           |
| Frontend | React 19 + TypeScript, Vite, react-router                           | `frontend/` |

## Commandes

Environnement Windows (PowerShell). Maven n'est pas installé : utiliser le wrapper.

```powershell
# Backend (port 8080)
cd backend
.\mvnw.cmd spring-boot:run
.\mvnw.cmd test
.\mvnw.cmd clean compile        # après un changement de package ou un patch

# Frontend (port 5173, /api redirigé vers 8080 par vite.config.ts)
cd frontend
npm install
npm run dev
npm run build                   # vérifie aussi les types (tsc -b)
npm run lint                    # oxlint

# IA
ollama pull qwen3:4b
```

Avant de dire qu'une tâche est terminée : le backend compile et `mvnw test` passe ; côté front, `npm run build` passe.

## Architecture backend (`backend/src/main/java/com/smartdungeon/`)

- `config/` : `MaitreDuJeuConfig` (ChatClient + mémoire de conversation), `JeuProperties` (propriétés `jeu.*`), `AuthIntercepteur`
- `controller/` : endpoints REST sous `/api/...`
- `dto/` : records échangés avec le front
- `exception/` : `GestionnaireErreurs` (erreurs → `ProblemDetail` JSON ; Ollama injoignable → 503)
- `model/` : entités JPA (`Joueur`, `Partie`, `Survivant`, `Arc`, `Objectif`, `Tour`), embeddable `JetDe`, enum `Resultat`
- `model/references/` : enums (`Caracteristique`, `Etat`, `StatutArc`, `StatutPartie`)
- `repository/` : interfaces `JpaRepository`
- `service/` : `DeService`, `MaitreDuJeuService`, `JetonService`…
- `src/main/resources/prompts/` : prompts de l'IA (`maitre-du-jeu.txt`, `creation-*.txt`)

**Package racine : `com.smartdungeon` partout.** D'anciens fichiers déclaraient `net.ent.etnc.smart_dungeon` : toute déclaration `package` doit correspondre au dossier, sinon les entités ne sont pas détectées par Hibernate (erreur « does not belong to the same persistence unit »).

## Conventions Java

- Annotations JPA et validation : imports `jakarta.persistence.*` et `jakarta.validation.constraints.*` (jamais `javax.*`, jamais `org.hibernate.annotations.Entity`).
- Entités : `@Entity`, `@Getter`, `@NoArgsConstructor(access = AccessLevel.PROTECTED)`, constructeur métier public ; `@Setter` seulement sur les champs qui doivent vraiment changer.
- **Getters de List / Set / Map : toujours non modifiables** (`Collections.unmodifiableList(...)`, `List.copyOf(...)`…). Ne jamais faire `getXxx().add(...)` : passer par une méthode de l'entité `ajouterXxx(...)`.
- Relations bidirectionnelles : la méthode `ajouterXxx` met à jour les deux côtés (ex. `Joueur.ajouterPartie` appelle `partie.setJoueur(this)`, setter package-private).
- Enums persistés en `@Enumerated(EnumType.STRING)`.
- Logique métier dans les entités ou les services, pas dans les controllers. Les controllers ne renvoient que des DTO, jamais des entités.
- Noms de classes, méthodes et variables en français (`jouerAction`, `validerProchainObjectif`, `estComplet`).

## Configuration (`backend/src/main/resources/application.yml`)

- Format YAML uniquement : ne pas recréer de `application.properties` (les deux seraient chargés).
- `spring.ai.ollama.chat.model: qwen3:4b`, `spring.ai.retry.max-attempts: 1`.
- `spring.datasource.*` pointe sur le PostgreSQL du conteneur Docker ; `spring.jpa.hibernate.ddl-auto: update`.
- `jeu.jeton.secret` (et les autres propriétés de `JeuProperties`) **doivent exister**, sinon `JetonService` plante au démarrage. Le secret fait au moins 32 caractères.
- Ne jamais committer de vrai secret ni de mot de passe : valeurs de dev uniquement.

## IA (Spring AI + Ollama)

- Le client passe par `ChatClient` avec `MessageChatMemoryAdvisor` ; l'identifiant de conversation est l'id de la partie.
- `qwen3` peut renvoyer un bloc `<think>…</think>` avant la réponse : si ça arrive, ajouter `/no_think` à la fin du prompt système, ou retirer le bloc avant d'envoyer la narration au front.
- Le dé reste calculé en Java : l'IA raconte, elle ne décide jamais du résultat d'un jet ni ne dépasse les limites fixées par `Resultat` (dégâts max, objets trouvés, soin).

## Frontend

- Appels HTTP centralisés dans `src/api/` et `src/services/` ; pas de `fetch` direct dans les composants.
- Types dans `src/types.ts` / `src/types/`, calqués sur les DTO Java : si un DTO change, mettre à jour le type TS **et** `frontend/CONTRAT_API.md`.
- Maquette retenue : variante C (Dark UI, scène et jet de dé mis en avant).

## À ne pas faire

- Ne pas modifier les fichiers sous `target/`, `node_modules/` ou `backend/data/`.
- Ne pas changer de version de Spring Boot, de Spring AI ou de React sans demander.
- Ne pas faire de `git push` ni de commit sans demande explicite.
