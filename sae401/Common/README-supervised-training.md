# Entraînement supervisé du bot (`Common`)

Ce module ajoute un script d'entraînement supervisé pour le bot.

## Entrée attendue (CSV)

Le script accepte un CSV avec 7 colonnes :

```text
bombDistance,playerDistance,wallDensity,powerupDensity,health,bombStock,action
```

- Les 6 premières colonnes sont des features normalisées entre `0` et `1`.
- `action` peut être: `MOVE_NORTH`, `MOVE_SOUTH`, `MOVE_EAST`, `MOVE_WEST`, `PLACE_BOMB`, `WAIT`.
- Alias acceptés: `N`, `S`, `E`, `W`, `BOMB`.

## Lancement rapide (PowerShell)

Depuis la racine du projet:

```powershell
./Common/train-supervised-bot.ps1
```

Avec un dataset réel:

```powershell
./Common/train-supervised-bot.ps1 -Dataset "Common/data/bot-supervised-dataset.csv" -Epochs 200 -LearningRate 0.05
```

## Résultat

Le modèle est exporté par défaut dans:

```text
Common/target/supervised/bot-supervised-model.csv
```

## Classe Java principale

`iut.Entites.AI.SupervisedBotTrainingScript`

Options CLI disponibles:

- `--dataset=<path>`
- `--output=<path>`
- `--epochs=<int>`
- `--lr=<double>`
- `--l2=<double>`
- `--synthetic=<int>`
- `--seed=<long>`
