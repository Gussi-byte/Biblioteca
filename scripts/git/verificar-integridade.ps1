[CmdletBinding()]
param(
    [ValidateSet("Staged", "Repository")]
    [string] $Mode = "Staged"
)

$ErrorActionPreference = "Stop"

$utf8 = [System.Text.UTF8Encoding]::new($false, $true)

# Git entrega caminhos em UTF-8. Ler bytes evita a recodificação pelo console
# (por exemplo CP850 no PowerShell 5), inclusive sob pipes e em raízes acentuadas.
function Invoke-GitCommandBytes([string] $arguments) {
    $start = [System.Diagnostics.ProcessStartInfo]::new()
    $start.FileName = "git"
    $start.Arguments = $arguments
    $start.WorkingDirectory = (Get-Location).ProviderPath
    $start.UseShellExecute = $false
    $start.RedirectStandardOutput = $true
    $start.RedirectStandardError = $true
    $process = [System.Diagnostics.Process]::new()
    $process.StartInfo = $start
    $memory = [System.IO.MemoryStream]::new()
    try {
        $null = $process.Start()
        # Drenar stderr em paralelo evita bloquear o produtor enquanto lemos stdout.
        $errorTask = $process.StandardError.ReadToEndAsync()
        $process.StandardOutput.BaseStream.CopyTo($memory)
        $process.WaitForExit()
        $null = $errorTask.GetAwaiter().GetResult()
        return [pscustomobject]@{
            ExitCode = $process.ExitCode
            Bytes = $memory.ToArray()
        }
    } finally {
        $memory.Dispose()
        $process.Dispose()
    }
}

$rootResult = Invoke-GitCommandBytes '-c safe.directory=* rev-parse --show-toplevel'
if ($rootResult.ExitCode -ne 0) {
    throw "Execute a verificação dentro de um repositório Git."
}
$root = $utf8.GetString($rootResult.Bytes).TrimEnd([char[]] "`r`n")
if (!$root) {
    throw "Execute a verificação dentro de um repositório Git."
}

# A recuperação pode preservar um `.git` criado por outra instalação do
# Windows. A exceção é local a este processo e passa a aceitar somente a raiz
# exata que acabou de ser resolvida.
$env:GIT_CONFIG_COUNT = "1"
$env:GIT_CONFIG_KEY_0 = "safe.directory"
$env:GIT_CONFIG_VALUE_0 = $root.Replace('\', '/')

Push-Location -LiteralPath $root
try {
    $failures = [System.Collections.Generic.List[string]]::new()
    $textExtensions = [System.Collections.Generic.HashSet[string]]::new(
        [System.StringComparer]::OrdinalIgnoreCase)

    @(
        ".java", ".js", ".css", ".html", ".sql", ".xml", ".json",
        ".properties", ".yml", ".yaml", ".md", ".txt", ".ps1", ".sh"
    ) | ForEach-Object { $null = $textExtensions.Add($_) }

    $legacyClasspathUploads =
            [System.Collections.Generic.Dictionary[string, string]]::new(
                    [System.StringComparer]::Ordinal)
    $legacyManifestPath = Join-Path $root "scripts/git/classpath-upload-allowlist.sha256"
    if (!(Test-Path -LiteralPath $legacyManifestPath -PathType Leaf)) {
        $failures.Add("Manifesto de uploads legados não encontrado.")
    } else {
        $manifestLines = [System.IO.File]::ReadAllLines(
                $legacyManifestPath,
                [System.Text.Encoding]::UTF8)
        foreach ($manifestLine in $manifestLines) {
            if ([string]::IsNullOrWhiteSpace($manifestLine) -or
                $manifestLine.TrimStart().StartsWith("#")) {
                continue
            }
            if ($manifestLine -notmatch '^([0-9a-fA-F]{64})\s{2}(.+)$') {
                $failures.Add("Linha inválida no manifesto de uploads legados.")
                continue
            }
            $legacyClasspathUploads[$Matches[2].Replace('\', '/')] =
                    $Matches[1].ToLowerInvariant()
        }
    }

    function Invoke-GitBytes([string] $spec) {
        $escaped = $spec.Replace('"', '\"')
        $result = Invoke-GitCommandBytes ("show --no-textconv `"$escaped`"")
        if ($result.ExitCode -ne 0) { return $null }
        return ,$result.Bytes
    }

    function Get-GitPaths([string] $arguments) {
        $result = Invoke-GitCommandBytes $arguments
        if ($result.ExitCode -ne 0) {
            throw "Não foi possível listar os caminhos Git."
        }
        $content = $utf8.GetString($result.Bytes)
        if ($content.Length -eq 0) { return }
        if (!$content.EndsWith([string] [char] 0)) {
            throw "Listagem Git sem delimitador NUL final."
        }
        return $content.Split([char[]] @([char] 0), [System.StringSplitOptions]::RemoveEmptyEntries)
    }

    function Get-LineCount([string] $content) {
        if ($content.Length -eq 0) { return 0 }
        return ([regex]::Matches($content, "`n").Count + 1)
    }

    function Test-ProhibitedPath([string] $path) {
        $normalized = $path.Replace('\', '/')
        $name = [System.IO.Path]::GetFileName($normalized)
        $extension = [System.IO.Path]::GetExtension($normalized)

        if ($normalized -match '^src/main/resources/static/uploads/') {
            return !$legacyClasspathUploads.ContainsKey($normalized)
        }
        if ($normalized -match '^(backups|target|uploads|node_modules)/') {
            return $true
        }
        if ($name -ieq "Auth.env") { return $true }
        if ($name -match '^\.env(?:\..+)?$' -and $name -notmatch '\.example$') {
            return $true
        }
        return $extension -match '^\.(dump|backup|bak|zip|7z|rar|class|jar|log)$'
    }

    # SVG dentro de comentário/literal é Java legítimo. Preserva as quebras para
    # distinguir markup real de argumentos genéricos, sem depender de maiúsculas.
    function Test-JavaMarkup([string] $content) {
        $javaLiterals = '(?s)"""(?:\\.|(?!""").)*"""|"(?:\\.|[^"\\])*"|''(?:\\.|[^''\\])*''|//[^\r\n]*|/\*.*?\*/'
        $code = [regex]::Replace($content, $javaLiterals,
                [System.Text.RegularExpressions.MatchEvaluator] {
                    param($match)
                    return [regex]::Replace($match.Value, '[^\r\n]', ' ')
                })
        $tag = '(?:[A-Za-z_][\w.-]*:)?(?:svg|path)'
        # Abertura com atributo, elemento autocontido ou fechamento. Um <Path>
        # isolado pode ser um generic válido; a compilação Java continua exigida.
        return [regex]::IsMatch($code,
                '(?is)</\s*' + $tag + '\s*>|<\s*' + $tag + '\b(?=\s+[A-Za-z_:][\w:.-]*\s*=|\s*/\s*>)')
    }
    $fsckOutput = & git fsck --full --no-reflogs 2>&1
    if ($LASTEXITCODE -ne 0) {
        $failures.Add("git fsck encontrou corrupção no repositório.")
        $fsckOutput | ForEach-Object { Write-Host $_ }
    }

    if ($Mode -eq "Staged") {
        $diffCheck = & git diff --cached --check 2>&1
        if ($LASTEXITCODE -ne 0) {
            $failures.Add("git diff --cached --check encontrou problemas.")
            $diffCheck | ForEach-Object { Write-Host $_ }
        }
        $paths = @(Get-GitPaths 'diff --cached --name-only --diff-filter=ACMR -z')
        $blobPrefix = ":"
    } else {
        $paths = @(Get-GitPaths 'ls-files --cached --others --exclude-standard -z')
        $blobPrefix = $null
    }

    foreach ($path in $paths) {
        if ([string]::IsNullOrWhiteSpace($path)) { continue }
        $normalized = $path.Replace('\', '/')

        if (Test-ProhibitedPath $normalized) {
            $failures.Add("Arquivo proibido no Git: $normalized")
            continue
        }

        if ($legacyClasspathUploads.ContainsKey($normalized)) {
            if ($Mode -eq "Repository") {
                $worktreePath = Join-Path $root $normalized
                if (!(Test-Path -LiteralPath $worktreePath -PathType Leaf)) {
                    $failures.Add("Upload legado ausente: $normalized")
                    continue
                }
                $legacyBytes = [System.IO.File]::ReadAllBytes($worktreePath)
            } else {
                $legacyBytes = Invoke-GitBytes ($blobPrefix + $normalized)
            }
            if ($null -eq $legacyBytes) {
                $failures.Add("Não foi possível ler o upload legado: $normalized")
                continue
            }
            $sha256 = [System.Security.Cryptography.SHA256]::Create()
            try {
                $legacyHash = ([System.BitConverter]::ToString(
                        $sha256.ComputeHash($legacyBytes))).Replace("-", "").ToLowerInvariant()
            } finally {
                $sha256.Dispose()
            }
            if ($legacyHash -ne $legacyClasspathUploads[$normalized]) {
                $failures.Add("Upload legado alterado fora do armazenamento externo: $normalized")
            }
            continue
        }

        $extension = [System.IO.Path]::GetExtension($normalized)
        if (!$textExtensions.Contains($extension)) { continue }

        if ($Mode -eq "Repository") {
            $worktreePath = Join-Path $root $normalized
            if (!(Test-Path -LiteralPath $worktreePath -PathType Leaf)) { continue }
            $bytes = [System.IO.File]::ReadAllBytes($worktreePath)
        } else {
            $bytes = Invoke-GitBytes ($blobPrefix + $normalized)
        }
        if ($null -eq $bytes) {
            $failures.Add("Não foi possível ler o blob Git de $normalized")
            continue
        }
        if ($bytes.Length -eq 0 -and !$normalized.EndsWith(".gitkeep")) {
            $failures.Add("Arquivo textual vazio: $normalized")
            continue
        }
        if ($bytes -contains [byte] 0) {
            $failures.Add("Byte NUL em arquivo textual: $normalized")
            continue
        }

        try {
            $content = $utf8.GetString($bytes)
        } catch {
            $failures.Add("UTF-8 inválido em arquivo textual: $normalized")
            continue
        }

        $maxLine = 0
        foreach ($line in ($content -split "`r?`n")) {
            if ($line.Length -gt $maxLine) { $maxLine = $line.Length }
        }
        if ($maxLine -gt 20000 -and $normalized -notmatch '(?i)(\.min\.|/vendor/)') {
            $failures.Add("Linha anormalmente longa ($maxLine caracteres): $normalized")
        }

        switch -Regex ($extension) {
            '^\.java$' {
                if ($normalized.StartsWith("src/main/java/") -and
                    ((Test-JavaMarkup $content) -or
                    $content -match '(?im)webpackBootstrap|sourceMappingURL|^\s*(?:function\s*(?:\w+\s*)?\(|(?:const|let)\s+[A-Za-z_$][\w$]*\s*=)')) {
                    $failures.Add("Possível conteúdo não Java em $normalized")
                }
            }
            '^\.(js|css)$' {
                if ($content -match '(?im)^\s*(package\s+[\w.]+\s*;|import\s+java\.|public\s+(?:final\s+)?class\s+)') {
                    $failures.Add("Possível conteúdo Java em $normalized")
                }
            }
            '^\.html$' {
                if ($content -match '(?im)^\s*(package\s+[\w.]+\s*;|import\s+java\.|public\s+(?:final\s+)?class\s+)') {
                    $failures.Add("Possível conteúdo Java em $normalized")
                }
            }
        }

        if ($normalized -notmatch '(?i)\.example$') {
            if ($content -match '-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----|(?i)\bghp_[A-Za-z0-9]{30,}|\bgithub_pat_[A-Za-z0-9_]{30,}') {
                $failures.Add("Possível segredo privado em $normalized")
            }
            if ($extension -match '^\.(properties|yml|yaml)$') {
                $credentialMatches = [regex]::Matches(
                    $content,
                    '(?im)^\s*(?:DB_PASSWORD|GOOGLE_CLIENT_SECRET|SUPORTE_SMTP_PASSWORD|spring\.mail\.password|spring\.datasource\.password)\s*[:=]\s*(.*)$')
                foreach ($credentialMatch in $credentialMatches) {
                    $value = $credentialMatch.Groups[1].Value.Trim()
                    # Aspas de properties/YAML não tornam uma credencial segura.
                    if ($value -match '^([''"])(.*)\1$') {
                        $value = $Matches[2].Trim()
                    }
                    if ($value -and
                        $value -notmatch '^\$\{' -and
                        $value -notmatch '^(?i:<|exemplo|example|changeme|troque|biblioteca_test)') {
                        $failures.Add("Possível credencial literal em $normalized")
                    }
                }
            }
        }

        if ($Mode -eq "Staged" -and $bytes.Length -ge 1024) {
            $headBytes = Invoke-GitBytes ("HEAD:" + $normalized)
            if ($null -ne $headBytes -and $headBytes.Length -eq $bytes.Length) {
                try {
                    $headContent = $utf8.GetString($headBytes)
                    $headLines = Get-LineCount $headContent
                    $stagedLines = Get-LineCount $content
                    $smaller = [Math]::Max(1, [Math]::Min($headLines, $stagedLines))
                    $larger = [Math]::Max($headLines, $stagedLines)
                    if ($larger / $smaller -ge 4) {
                        $failures.Add(
                            "Substituição suspeita: mesmo tamanho em bytes e estrutura de linhas muito diferente em $normalized")
                    }
                } catch {
                    # A validação UTF-8 do staged já foi feita; blob anterior inválido não
                    # deve impedir uma correção legítima.
                }
            }
        }
    }

    if ($failures.Count -gt 0) {
        Write-Host "`nBARREIRA DE INTEGRIDADE: BLOQUEADO" -ForegroundColor Red
        $failures | Sort-Object -Unique | ForEach-Object { Write-Host "- $_" }
        Write-Host "`nRevise os arquivos. Use --no-verify somente após inspeção explícita e registre o motivo."
        exit 1
    }

    Write-Host "BARREIRA DE INTEGRIDADE: APROVADO ($Mode, $($paths.Count) arquivos verificados)" -ForegroundColor Green
} finally {
    Pop-Location
}
