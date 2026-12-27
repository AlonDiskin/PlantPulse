# PreToolUse guard for the policy-dev subagent (Windows PowerShell version).
# Blocks Edit/Write/MultiEdit outside features/<feature>/domain, features/<feature>/application
# or features/<feature>/api, and blocks forbidden imports and module dependencies in the content
# being written. An api module must be pure Kotlin and independent of all other project modules.
# Exit code 2 = block the tool call; the stderr message is shown to Claude.
# No external tools needed (uses built-in ConvertFrom-Json).

$ErrorActionPreference = 'Stop'

function Block([string]$message) {
    [Console]::Error.WriteLine($message)
    exit 2
}

$raw = [Console]::In.ReadToEnd()
if ([string]::IsNullOrWhiteSpace($raw)) { exit 0 }
$data = $raw | ConvertFrom-Json

$filePath = $data.tool_input.file_path
if ([string]::IsNullOrWhiteSpace($filePath)) { exit 0 }

# Normalise separators and make the path relative to the project root
$projectDir = $env:CLAUDE_PROJECT_DIR
if ([string]::IsNullOrWhiteSpace($projectDir)) { $projectDir = (Get-Location).Path }
$normalizedFile = $filePath -replace '\\', '/'
$normalizedRoot = ($projectDir -replace '\\', '/').TrimEnd('/')
$relPath = $normalizedFile
if ($normalizedFile.StartsWith($normalizedRoot + '/', [StringComparison]::OrdinalIgnoreCase)) {
    $relPath = $normalizedFile.Substring($normalizedRoot.Length + 1)
}

# 1) Location check
$locationMatch = [regex]::Match($relPath, '^features/([^/]+)/(domain|application|api)/')
if (-not $locationMatch.Success) {
    Block "policy-dev may only modify files in features/<feature>/domain/, features/<feature>/application/ or features/<feature>/api/. Blocked: $relPath"
}
$feature = $locationMatch.Groups[1].Value
$layer = $locationMatch.Groups[2].Value

# 2) Collect the new content (Write: content, Edit: new_string, MultiEdit: edits[].new_string)
$parts = @()
if ($null -ne $data.tool_input.content) { $parts += [string]$data.tool_input.content }
if ($null -ne $data.tool_input.new_string) { $parts += [string]$data.tool_input.new_string }
if ($null -ne $data.tool_input.edits) {
    foreach ($edit in $data.tool_input.edits) {
        if ($null -ne $edit.new_string) { $parts += [string]$edit.new_string }
    }
}
$content = $parts -join "`n"

$opts = [System.Text.RegularExpressions.RegexOptions]::Multiline

if ([regex]::IsMatch($content, '^\s*import\s+(android\.|androidx\.|dagger\.|retrofit2\.|okhttp3\.)', $opts)) {
    Block "Forbidden import in ${relPath}: domain/application/api code must not depend on Android, AndroidX, Dagger/Hilt, Retrofit or OkHttp."
}

if ($layer -eq 'domain' -and [regex]::IsMatch($content, '^\s*import\s+[A-Za-z0-9_.]*\.application\.', $opts)) {
    Block "Forbidden dependency in ${relPath}: the domain layer must not import from the application layer."
}

# 3) api modules only: no feature internals in the contract, and pure Kotlin modules only
if ($layer -eq 'api') {
    if ([regex]::IsMatch($content, '^\s*import\s+[A-Za-z0-9_.]*\.(domain|application)\.', $opts)) {
        Block "Forbidden dependency in ${relPath}: an api module must not import from a domain or application layer."
    }

    $androidPlugin = 'libs\.plugins\.android|com\.android\.|kotlin[.-]android|kotlin\("android"\)'
    if ($relPath.EndsWith('/build.gradle.kts') -and $content -match $androidPlugin) {
        Block "Forbidden plugin in ${relPath}: an api module must stay a pure Kotlin module."
    }
    $moduleBuildFile = "$normalizedRoot/features/$feature/api/build.gradle.kts"
    if ((Test-Path -LiteralPath $moduleBuildFile) -and ((Get-Content -LiteralPath $moduleBuildFile -Raw) -match $androidPlugin)) {
        Block "policy-dev may only modify pure Kotlin api modules, but :features:${feature}:api applies an Android plugin. Blocked: $relPath"
    }
}

# 4) Build file check: application may depend on its own domain and on any feature's api module;
#    domain and api may not depend on any project module
if ($relPath.EndsWith('/build.gradle.kts')) {
    foreach ($m in [regex]::Matches($content, 'project\("([^"]+)"\)')) {
        $dep = $m.Groups[1].Value
        if ($layer -eq 'domain') {
            Block "The domain module must not depend on other project modules (found project(`"$dep`"))."
        }
        if ($layer -eq 'api') {
            Block "An api module must not depend on other project modules (found project(`"$dep`"))."
        }
        if ($dep -ne ":features:${feature}:domain" -and $dep -notmatch '^:features:[^:]+:api$') {
            Block "The application module may only depend on :features:${feature}:domain and feature api modules (found project(`"$dep`"))."
        }
    }
}

exit 0
