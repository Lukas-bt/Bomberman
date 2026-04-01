param(
    [string]$Dataset = "",
    [string]$Output = "Common/target/supervised/bot-supervised-model.csv",
    [int]$Epochs = 120,
    [double]$LearningRate = 0.08,
    [double]$L2 = 0.0005,
    [int]$SyntheticSamples = 5000,
    [long]$Seed = 42
)

$ErrorActionPreference = "Stop"

$rootDir = Resolve-Path (Join-Path $PSScriptRoot "..")
Push-Location $rootDir

try {
    $mainClass = "iut.Entites.AI.SupervisedBotTrainingScript"
    $mainArgs = @(
        "--output=$Output",
        "--epochs=$Epochs",
        "--lr=$LearningRate",
        "--l2=$L2",
        "--synthetic=$SyntheticSamples",
        "--seed=$Seed"
    )

    if (-not [string]::IsNullOrWhiteSpace($Dataset)) {
        $mainArgs += "--dataset=$Dataset"
    }

    $joinedMainArgs = [string]::Join(" `", $mainArgs)

    & mvn -pl Common -am -DskipTests compile
    if ($LASTEXITCODE -ne 0) {
        throw "Compilation Maven échouée"
    }

    & mvn -pl Common -DskipTests org.codehaus.mojo:exec-maven-plugin:3.5.0:java "-Dexec.mainClass=$mainClass" "-Dexec.args=$joinedMainArgs"
    if ($LASTEXITCODE -ne 0) {
        throw "Exécution script d'apprentissage échouée"
    }
}
finally {
    Pop-Location
}
