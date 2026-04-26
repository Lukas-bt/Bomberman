# SAE 4.01 — BomberMan

A fully functional **multiplayer BomberMan game** built in Java, developed as part of the **SAE 4.01** academic project.

## 🎯 About this project

This project was built in **3.5 days** by a team of 9 students, with complete autonomy — no supervision, no pre-defined architecture. We had to design, coordinate, and deliver a working multiplayer game from scratch under tight time constraints.

The result is a real-time multiplayer BomberMan with a lobby system, game loop running at 60 FPS, bombs, power-ups, destructible walls, and a full client/server architecture communicating over TCP.

## 📌 Overview

This repository contains a **multiplayer BomberMan** implementation in Java, structured as a Maven multi-module project:

- **`ClientSide`** — JavaFX GUI, player input handling, game rendering.
- **`ServerSide`** — TCP server, client management, lobbies, game loop.
- **`Common`** — shared models, map generation, network messages, shared utilities.

The client connects to the server at **`localhost:3003`**.

## 🧱 Technical architecture

### Maven modules

- **`sae401/pom.xml`** — aggregator (`packaging: pom`) declaring `ClientSide`, `ServerSide`, `Common`.
- **Java version**: `17`

### Server

- Entry point: **`iut.serverside.Server`**
- Client connections handled by `ClientHandler`
- Lobby management via `LobbyManager` and `Lobby`
- Auto-start countdown when all players are ready
- Game engine in `iut.Game`:
  - 60 FPS game loop
  - Player movement
  - Bomb placement and explosions
  - Destructible wall logic
  - Power-up management
  - End-of-game detection

### Client

- JavaFX entry point: **`iut.clientside.HelloApplication`**
- FXML views (menu, lobby, game, end screen)
- Network communication via `NetworkManager` (observer pattern)
- Serialized messages shared through the `Common` module

### Common module

- Map generation (`PerfectMapFactory`, `PerfectMapWithBreakeableWallFactory`)
- Core entities: `Map`, `Cell`, `Content`, etc.
- Network protocol: messages in **`iut.messages`** (`MoveMessage`, `BombPlacedMessage`, `GameStartMessage`, `GameEndMessage`, etc.)
- Shared logger

## ⚙️ Requirements

- **JDK 17**
- **Maven 3.9+** (or `mvnw` / `mvnw.cmd` wrappers)
- **JavaFX** (managed by Maven on the `ClientSide`)

## 🚀 Build

From the `sae401` aggregator root:

```bash
cd sae401
mvn clean install
```

## ▶️ Run

Open **two terminals** in `sae401`.

### 1) Start the server

```bash
mvn -pl ServerSide -am package
java -cp "ServerSide/target/classes;Common/target/classes" iut.serverside.Server
```

### 2) Start the JavaFX client

```bash
mvn -pl ClientSide -am javafx:run
```

You can launch multiple clients to simulate a multiplayer session.

## ✅ Tests

Run all tests:

```bash
cd sae401
mvn test
```

Tests are located in:

- `Common/src/test/java/iut`
- `ServerSide/src/test/java/iut/serverside/lobby`
- `ClientSide/src/test/java/iut/clientside/controller`

## ⚠️ JavaFX note (recent JDKs)

If you run `HelloApplication` directly from IntelliJ, add the following VM options:

```text
--enable-native-access=javafx.graphics,javafx.media
```

The JavaFX Maven plugin in `ClientSide` already includes this argument for `javafx:run`.

## 📁 Project structure

```text
sae401/
├── ClientSide/
├── Common/
└── ServerSide/
```

## 🏫 Academic context

This project was developed as part of **SAE 4.01**, a practical engineering exercise focused on:

- modular software architecture,
- client/server network communication,
- collaborative project management,
- unit testing and code quality.
