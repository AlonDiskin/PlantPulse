# PreToolUse guard for the policy-dev subagent (Windows PowerShell version).
# Blocks Edit/Write/MultiEdit outside features/<feature>/domain or features/<feature>/application,
# and blocks forbidden imports and module dependencies in the content being written.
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
$locationMatch = [regex]::Match($relPath, '^features/([^/]+)/(domain|application)/')
if (-not $locationMatch.Success) {
    Block "policy-dev may only modify files in features/<feature>/domain/ or features/<feature>/application/. Blocked: $relPath"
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
    Block "Forbidden import in ${relPath}: domain/application code must not depend on Android, AndroidX, Dagger/Hilt, Retrofit or OkHttp."
}

if ($layer -eq 'domain' -and [regex]::IsMatch($content, '^\s*import\s+[A-Za-z0-9_.]*\.application\.', $opts)) {
    Block "Forbidden dependency in ${relPath}: the domain layer must not import from the application layer."
}

# 3) Build file check: only the application -> domain project dependency is allowed
if ($relPath.EndsWith('/build.gradle.kts')) {
    foreach ($m in [regex]::Matches($content, 'project\("([^"]+)"\)')) {
        $dep = $m.Groups[1].Value
        if ($layer -eq 'domain') {
            Block "The domain module must not depend on other project modules (found project(`"$dep`"))."
        }
        if ($dep -ne ":features:${feature}:domain") {
            Block "The application module may only depend on :features:${feature}:domain (found project(`"$dep`"))."
        }
    }
}

exit 0
