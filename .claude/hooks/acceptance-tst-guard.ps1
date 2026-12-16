# PreToolUse guard for the acceptance-tst subagent (Windows PowerShell version).
# Allows edits only in:
#   features/<feature>/featureTest/          (acceptance module)
#   app/src/test/, app/src/androidTest/, app/src/debug/
#   app/build.gradle.kts                      (Edit only; no new production dependencies)
#   any extra paths configured below (e.g. a shared test library module)
# Always blocks: .feature files, any src/main/ path.
# Exit code 2 = block; the stderr message is shown to Claude.

# --- Configuration -----------------------------------------------------------
# Extra allowed path prefixes (relative to the project root), e.g. a shared test library module.
$ExtraAllowedPrefixes = @()          # e.g. @('testing/acceptance/')
# Extra allowed project dependencies for the featureTest module, e.g. @(':testing:acceptance')
$ExtraAllowedModules = @()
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

# Always forbidden
if ($relPath.EndsWith('.feature')) {
    Block "acceptance-tst must not edit feature files (they are the specification). Report the needed change instead. Blocked: $relPath"
}
if ($relPath -match '(^|/)src/main/') {
    Block "acceptance-tst must not edit production code or resources (src/main). Request the change from its owner. Blocked: $relPath"
}

# Allowed locations
$featureMatch = [regex]::Match($relPath, '^features/([^/]+)/featureTest/')
$isAppTestSource = $relPath -match '^app/src/(test|androidTest|debug)/'
$isAppBuildFile = $relPath -eq 'app/build.gradle.kts'
$isExtra = $false
foreach ($prefix in $ExtraAllowedPrefixes) { if ($relPath.StartsWith($prefix)) { $isExtra = $true } }

if (-not ($featureMatch.Success -or $isAppTestSource -or $isAppBuildFile -or $isExtra)) {
    Block "acceptance-tst may only modify features/<feature>/featureTest/, app/src/test/, app/src/androidTest/, app/src/debug/ or (test configuration in) app/build.gradle.kts. Blocked: $relPath"
}

# app/build.gradle.kts: Edit only, and no new production dependencies
if ($isAppBuildFile) {
    $toolName = [string]$data.tool_name
    if ($null -ne $data.tool_input.content) {
        Block "Rewriting app/build.gradle.kts is not allowed; use Edit to change only test configuration."
    }
    $prodDep = '(?m)^\s*(implementation|api|ksp|kapt|compileOnly|runtimeOnly|debugImplementation|releaseImplementation)\s*\('
    $pairs = @()
    if ($null -ne $data.tool_input.new_string) { $pairs += ,@([string]$data.tool_input.old_string, [string]$data.tool_input.new_string) }
    if ($null -ne $data.tool_input.edits) {
        foreach ($e in $data.tool_input.edits) { $pairs += ,@([string]$e.old_string, [string]$e.new_string) }
    }
    foreach ($p in $pairs) {
        $before = [regex]::Matches($p[0], $prodDep).Count
        $after = [regex]::Matches($p[1], $prodDep).Count
        if ($after -gt $before) {
            Block "acceptance-tst may only add test dependencies (testImplementation, androidTestImplementation, kspTest, kspAndroidTest, androidTestUtil) to app/build.gradle.kts."
        }
    }
}

# featureTest build file: allowed project dependencies
if ($featureMatch.Success -and $relPath.EndsWith('/build.gradle.kts')) {
    $feature = $featureMatch.Groups[1].Value
    $parts = @()
    if ($null -ne $data.tool_input.content) { $parts += [string]$data.tool_input.content }
    if ($null -ne $data.tool_input.new_string) { $parts += [string]$data.tool_input.new_string }
    if ($null -ne $data.tool_input.edits) { foreach ($e in $data.tool_input.edits) { $parts += [string]$e.new_string } }
    $content = $parts -join "`n"
    foreach ($dm in [regex]::Matches($content, 'project\("([^"]+)"\)')) {
        $dep = $dm.Groups[1].Value
        $allowed = @('domain', 'application', 'ui', 'data', 'device' | ForEach-Object { ":features:${feature}:$_" }) + $ExtraAllowedModules
        if ($allowed -notcontains $dep) {
            Block "The featureTest module may only depend on its own feature's modules (:features:${feature}:domain|application|ui|data|device) and configured shared test modules (found project(`"$dep`"))."
        }
    }
}

exit 0
