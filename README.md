# SAE 4.01 — BomberMan

Projet réalisé dans le cadre de la **SAE de la ressource 4.01**.

## 📌 Présentation

Ce dépôt contient une implémentation d’un jeu **BomberMan multijoueur** en Java, organisée en architecture Maven multi-modules :

- **`ClientSide`** : interface graphique JavaFX, gestion des entrées joueur, affichage de la partie.
- **`ServerSide`** : serveur TCP, gestion des clients, lobbies, boucle de jeu.
- **`Common`** : modèles communs, génération de carte, messages réseau, utilitaires partagés.

Le client se connecte au serveur sur **`localhost:3003`**.

## 👥 Équipe (9 étudiants)

> À compléter avec les noms/prénoms de votre groupe.

1. Brillant Lukas
2. Duhamel Matheo
3. Heuze Raphael
4. Lenormand Alexandre
5. Mary Ilhan
6. Delacoudre Willelm
7. Quesnel Lenny
8. Soulet Titouan
9. Violette Alex

## 🧱 Architecture technique

### Modules Maven

- **`sae401/pom.xml`** : agrégateur (`packaging: pom`) avec les modules `ClientSide`, `ServerSide`, `Common`.
- **Java version** : `17`.

### Côté serveur

- Point d’entrée : **`iut.serverside.Server`**.
- Gestion de connexions clientes avec `ClientHandler`.
- Gestion des salons via `LobbyManager` et `Lobby`.
- Démarrage automatique de partie quand les joueurs sont prêts (compte à rebours).
- Moteur de jeu dans `iut.Game` :
    - boucle de jeu (60 FPS),
    - gestion des déplacements,
    - pose et explosion de bombes,
    - destruction de murs cassables,
    - gestion des power-ups,
    - détection de fin de partie.


### Côté client

- Point d’entrée JavaFX : **`iut.clientside.HelloApplication`**.
- Vues FXML (menu, lobby, jeu, fin de partie).
- Communication réseau avec `NetworkManager` (pattern observer).
- Envoi/réception de messages sérialisés partagés via le module `Common`.

### Module commun

- Génération de cartes (`PerfectMapFactory`, `PerfectMapWithBreakeableWallFactory`).
- Entités de base : `Map`, `Cell`, `Content`, etc.
- Protocole réseau : messages dans **`iut.messages`** (`MoveMessage`, `BombPlacedMessage`, `GameStartMessage`, `GameEndMessage`, etc.).
- Logger partagé.

## ⚙️ Prérequis

- **JDK 17**
- **Maven 3.9+** (ou wrappers `mvnw` / `mvnw.cmd`)
- **JavaFX** (géré par Maven côté `ClientSide`)

## 🚀 Compilation

Depuis la racine du module agrégateur `sae401` :

```bash
cd sae401
mvn clean install
```

## ▶️ Lancer le projet

Ouvrir **deux terminaux** dans `sae401`.

### 1) Lancer le serveur

```bash
mvn -pl ServerSide -am package
java -cp "ServerSide/target/classes;Common/target/classes" iut.serverside.Server
```

### 2) Lancer le client JavaFX

```bash
mvn -pl ClientSide -am javafx:run
```

Vous pouvez lancer plusieurs clients pour simuler une partie multijoueur.

## ✅ Tests

Exécuter tous les tests :

```bash
cd sae401
mvn test
```

Tests présents notamment dans :

- `Common/src/test/java/iut`
- `ServerSide/src/test/java/iut/serverside/lobby`
- `ClientSide/src/test/java/iut/clientside/controller`

## ⚠️ Note JavaFX (JDK récents)

Si vous lancez `HelloApplication` depuis IntelliJ, vous pouvez ajouter dans les VM options :

```text
--enable-native-access=javafx.graphics,javafx.media
```

Le plugin Maven JavaFX de `ClientSide` inclut déjà cet argument pour `javafx:run`.

## 📁 Arborescence simplifiée

```text
sae401/
├── ClientSide/
├── Common/
└── ServerSide/
```

## 🏫 Contexte pédagogique

Ce projet est développé dans le cadre de la **SAE 4.01**, avec une organisation en équipe de 9, orientée :

- architecture logicielle modulaire,
- communication réseau client/serveur,
- gestion de projet collaborative,
- tests unitaires et qualité de code.
