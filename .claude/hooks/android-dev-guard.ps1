# PreToolUse guard for the android-dev subagent (Windows PowerShell version).
# Allows edits only in features/<feature>/(ui|data|device)/ and app/,
# blocks instrumented tests (src/androidTest), forbidden module dependencies
# and cross-module imports.
# Exit code 2 = block the tool call; the stderr message is shown to Claude.

# --- Configuration -----------------------------------------------------------
# Your app's root Kotlin package, used to detect imports between ui/data/device.
# Leave empty to skip the import check.
$BasePackage = ''          # e.g. 'com.example.myapp'
# -----------------------------------------------------------------------------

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

$projectDir = $env:CLAUDE_PROJECT_DIR
if ([string]::IsNullOrWhiteSpace($projectDir)) { $projectDir = (Get-Location).Path }
$normalizedFile = $filePath -replace '\\', '/'
$normalizedRoot = ($projectDir -replace '\\', '/').TrimEnd('/')
$relPath = $normalizedFile
if ($normalizedFile.StartsWith($normalizedRoot + '/', [StringComparison]::OrdinalIgnoreCase)) {
    $relPath = $normalizedFile.Substring($normalizedRoot.Length + 1)
}

# 1) Location check
$feature = $null
$layer = $null
$m = [regex]::Match($relPath, '^features/([^/]+)/(ui|data|device)/')
if ($m.Success) {
    $feature = $m.Groups[1].Value
    $layer = $m.Groups[2].Value
} elseif ($relPath.StartsWith('app/')) {
    $layer = 'app'
} else {
    Block "android-dev may only modify files in features/<feature>/ui/, features/<feature>/data/, features/<feature>/device/ or app/. Blocked: $relPath"
}

# 2) No instrumented / e2e tests
if ($relPath -match '/src/androidTest/') {
    Block "android-dev writes unit tests only (src/test). Instrumented, e2e and acceptance tests are owned by another agent. Blocked: $relPath"
}

# 3) Collect the new content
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

# 4) Build file check: allowed project dependencies
if ($relPath.EndsWith('/build.gradle.kts')) {
    foreach ($dm in [regex]::Matches($content, 'project\("([^"]+)"\)')) {
        $dep = $dm.Groups[1].Value
        if ($layer -eq 'app') {
            if ($dep -notmatch '^:features:[^:]+:(domain|application|ui|data|device)$') {
                Block "The app module may only depend on feature modules (found project(`"$dep`"))."
            }
        } else {
            if ($dep -ne ":features:${feature}:application" -and $dep -ne ":features:${feature}:domain") {
                Block "The $layer module may only depend on :features:${feature}:application and :features:${feature}:domain (found project(`"$dep`"))."
            }
        }
    }
}

# 5) Import check between ui / data / device (needs $BasePackage)
if (-not [string]::IsNullOrWhiteSpace($BasePackage) -and $layer -ne 'app') {
    $forbiddenLayers = @('ui', 'data', 'device') | Where-Object { $_ -ne $layer }
    $escapedBase = [regex]::Escape($BasePackage)
    foreach ($other in $forbiddenLayers) {
        $pattern = "^\s*import\s+$escapedBase\.[A-Za-z0-9_.]*\.$other\."
        if ([regex]::IsMatch($content, $pattern, $opts)) {
            Block "Forbidden import in ${relPath}: the $layer layer must not import from the $other layer; depend on application/domain ports instead."
        }
    }
}

exit 0
