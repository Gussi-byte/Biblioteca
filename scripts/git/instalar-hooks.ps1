[CmdletBinding()]
param()

$ErrorActionPreference = "Stop"
$root = (& git -c "safe.directory=*" rev-parse --show-toplevel 2>$null).Trim()
if (!$root) {
    throw "Execute este script dentro do repositório Biblioteca."
}

$env:GIT_CONFIG_COUNT = "1"
$env:GIT_CONFIG_KEY_0 = "safe.directory"
$env:GIT_CONFIG_VALUE_0 = $root.Replace('\', '/')

Push-Location $root
try {
    if (!(Test-Path -LiteralPath ".githooks/pre-commit" -PathType Leaf)) {
        throw "Hook versionado .githooks/pre-commit não encontrado."
    }

    if ($IsLinux -or $IsMacOS) {
        & chmod +x .githooks/pre-commit
        if ($LASTEXITCODE -ne 0) {
            throw "Não foi possível tornar o hook executável."
        }
    }

    & git config --local core.hooksPath .githooks
    if ($LASTEXITCODE -ne 0) {
        throw "Não foi possível configurar core.hooksPath."
    }

    $configured = (& git config --local --get core.hooksPath).Trim()
    if ($configured -ne ".githooks") {
        throw "core.hooksPath ficou com valor inesperado: $configured"
    }

    Write-Host "Hooks de integridade ativados em .githooks." -ForegroundColor Green
    Write-Host "Todo commit local executará a barreira sobre o conteúdo staged."
} finally {
    Pop-Location
}
