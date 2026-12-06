#!/usr/bin/env pwsh
<#
.SYNOPSIS
    Whisparr v3 - remove scenes that were never downloaded after N days, and keep a "Not found" list.
.DESCRIPTION
    Candidates: no file, added more than -Days ago, not currently in the download queue.
    Files are NEVER deleted. Successfully removed scenes are appended to NotFound.csv and
    NotFound.html is regenerated (with StashDB / Pornhub / Google links) so they can be sourced elsewhere.
    Drafted by DeepSeek, reviewed/fixed by Antigravity.
.EXAMPLE
    .\Whisparr-PruneMissing.ps1 -DryRun
    .\Whisparr-PruneMissing.ps1 -Days 30
#>
param(
    [string]$BaseUrl = 'http://192.168.1.172:6970/api/v3',
    [string]$ApiKey  = '75c82fabb5e34f3faa755e86f2050501',
    [int]$Days       = 14,
    [string]$OutDir  = '\\TOWER\data\media\_Whisparr',
    [switch]$DryRun,
    [switch]$AddExclusion
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$notFoundCsv  = Join-Path $OutDir 'NotFound.csv'
$notFoundHtml = Join-Path $OutDir 'NotFound.html'
$previewCsv   = Join-Path $OutDir 'NotFound.preview.csv'
$logFile      = Join-Path $OutDir 'prune.log'
$columns      = 'RemovedOn', 'Title', 'Studio', 'ReleaseDate', 'Performers', 'StashDbUrl', 'Website', 'AddedOn'

if (-not (Test-Path $OutDir)) { New-Item -ItemType Directory -Path $OutDir -Force | Out-Null }

function Write-Log([string]$Message) {
    "$(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')  $Message" | Out-File -FilePath $logFile -Append -Encoding utf8
}

function Limit-Log {
    if (Test-Path $logFile) {
        $lines = @(Get-Content $logFile -Encoding utf8)
        if ($lines.Count -gt 1000) { $lines[-1000..-1] | Set-Content $logFile -Encoding utf8 }
    }
}

# StrictMode-safe property read (returns $null when the property is absent).
function Get-Prop($Obj, [string]$Name) {
    if ($null -eq $Obj) { return $null }
    $p = $Obj.PSObject.Properties[$Name]
    if ($p) { $p.Value } else { $null }
}

# Accepts a DateTime (ConvertFrom-Json auto-parses ISO strings) or a string; returns DateTimeOffset or $null.
function ConvertTo-Dto($Value) {
    if ($null -eq $Value -or "$Value" -eq '') { return $null }
    if ($Value -is [datetime]) { return [DateTimeOffset]$Value }
    if ($Value -is [DateTimeOffset]) { return $Value }
    [DateTimeOffset]::Parse([string]$Value, [Globalization.CultureInfo]::InvariantCulture)
}

function Format-Day($Value) {
    $d = ConvertTo-Dto $Value
    if ($d) { $d.ToLocalTime().ToString('yyyy-MM-dd') } else { '' }
}

function New-NotFoundRow($Movie, [string]$RemovedOn) {
    $stashId    = Get-Prop $Movie 'stashId'
    $performers = @(Get-Prop $Movie 'performerNames') | Where-Object { $_ }
    [PSCustomObject]@{
        RemovedOn   = $RemovedOn
        Title       = [string](Get-Prop $Movie 'title')
        Studio      = [string](Get-Prop $Movie 'studioTitle')
        ReleaseDate = Format-Day (Get-Prop $Movie 'releaseDate')
        Performers  = ($performers -join ', ')
        StashDbUrl  = if ($stashId) { "https://stashdb.org/scenes/$stashId" } else { '' }
        Website     = [string](Get-Prop $Movie 'website')
        AddedOn     = Format-Day (Get-Prop $Movie 'added')
    }
}

function Write-HtmlReport {
    $enc = { param($s) [System.Net.WebUtility]::HtmlEncode([string]$s) }
    $url = { param($s) [System.Net.WebUtility]::UrlEncode([string]$s) }
    $rowsData = @()
    if (Test-Path $notFoundCsv) { $rowsData = @(Import-Csv $notFoundCsv -Encoding utf8) }
    $sorted = @($rowsData | Sort-Object -Property @{ Expression = 'RemovedOn'; Descending = $true }, Studio, Title)

    $rows = foreach ($r in $sorted) {
        $title = & $enc $r.Title
        $titleCell = if ($r.StashDbUrl) { "<a href=`"$(& $enc $r.StashDbUrl)`">$title</a>" } else { $title }
        $ph = "https://www.pornhub.com/video/search?search=$(& $url ("$($r.Studio) $($r.Title)".Trim()))"
        $gg = "https://www.google.com/search?q=$(& $url ("$($r.Studio) $($r.Title) $($r.Performers)".Trim()))"
        "<tr><td>$(& $enc $r.RemovedOn)</td><td>$(& $enc $r.Studio)</td><td>$titleCell</td><td>$(& $enc $r.ReleaseDate)</td><td>$(& $enc $r.Performers)</td><td class=`"s`"><a href=`"$(& $enc $ph)`">Pornhub</a> <a href=`"$(& $enc $gg)`">Google</a></td></tr>"
    }
    $body = if ($sorted.Count -eq 0) { '<p>Nothing removed yet.</p>' } else {
        "<table><thead><tr><th>Removed</th><th>Studio</th><th>Title</th><th>Release</th><th>Performers</th><th>Search</th></tr></thead><tbody>`n$($rows -join "`n")`n</tbody></table>"
    }
    @"
<!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>Whisparr - scenes not found</title>
<style>
body{background:#121417;color:#e6e6e6;font-family:'Segoe UI',Roboto,sans-serif;margin:24px}
h1{color:#f0a500;margin:0 0 6px}
.meta{color:#9aa4b2;margin-bottom:16px}
table{border-collapse:collapse;width:100%;background:#1b1f24}
th,td{border-bottom:1px solid #2c333b;padding:9px 10px;text-align:left;vertical-align:top}
th{background:#232a31;position:sticky;top:0}
tr:hover td{background:#222a33}
a{color:#58a6ff;text-decoration:none} a:hover{text-decoration:underline}
td.s a{display:inline-block;margin-right:8px}
@media(max-width:700px){body{margin:10px}table{font-size:13px}}
</style></head><body>
<h1>Whisparr - scenes not found</h1>
<div class="meta">$($sorted.Count) scenes removed after $Days days without a download &middot; last run $(Get-Date -Format 'yyyy-MM-dd HH:mm')</div>
$body
</body></html>
"@ | Out-File -FilePath $notFoundHtml -Encoding utf8
}

try {
    Write-Log "Start (DryRun=$DryRun, Days=$Days, AddExclusion=$AddExclusion)"
    $headers = @{ 'X-Api-Key' = $ApiKey; 'Accept' = 'application/json' }

    try {
        # Invoke-RestMethod emits a JSON array as ONE object; unroll it so each scene is its own item.
        $movies = @((Invoke-RestMethod -Uri "$BaseUrl/movie" -Headers $headers -TimeoutSec 120) | ForEach-Object { $_ })
    } catch {
        Write-Log "FATAL: GET /movie failed - nothing deleted. $_"; Write-Output 'FATAL: could not read Whisparr scenes; nothing deleted.'; exit 1
    }

    $queueIds = [System.Collections.Generic.HashSet[int]]::new()
    try {
        $page = 1
        while ($true) {
            $resp = Invoke-RestMethod -Uri "$BaseUrl/queue?page=$page&pageSize=1000&includeUnknownMovieItems=false" -Headers $headers -TimeoutSec 120
            $records = @(Get-Prop $resp 'records')
            foreach ($rec in $records) { $mid = Get-Prop $rec 'movieId'; if ($mid) { [void]$queueIds.Add([int]$mid) } }
            $total = [int](Get-Prop $resp 'totalRecords')
            if ($records.Count -eq 0 -or ($page * 1000) -ge $total) { break }
            $page++
        }
    } catch {
        Write-Log "FATAL: GET /queue failed - nothing deleted. $_"; Write-Output 'FATAL: could not read Whisparr queue; nothing deleted.'; exit 1
    }

    $cutoff = [DateTimeOffset]::Now.AddDays(-$Days)
    $candidates = @($movies | Where-Object {
            (Get-Prop $_ 'hasFile') -eq $false -and
            ($added = ConvertTo-Dto (Get-Prop $_ 'added')) -and $added -lt $cutoff -and
            -not $queueIds.Contains([int](Get-Prop $_ 'id'))
        })
    Write-Log "Scenes=$($movies.Count) queued=$($queueIds.Count) candidates=$($candidates.Count) cutoff=$($cutoff.ToString('yyyy-MM-dd HH:mm'))"
    $today = Get-Date -Format 'yyyy-MM-dd'

    if ($DryRun) {
        @($candidates | ForEach-Object { New-NotFoundRow $_ $today }) | Select-Object $columns |
            Export-Csv -Path $previewCsv -NoTypeInformation -Encoding utf8
        $summary = "DRY RUN: would remove $($candidates.Count) of $($movies.Count) scenes (no file after $Days days). Preview: $previewCsv"
    } else {
        $removed = [System.Collections.Generic.List[object]]::new()
        for ($i = 0; $i -lt $candidates.Count; $i += 200) {
            $batch = @($candidates[$i..([Math]::Min($i + 199, $candidates.Count - 1))])
            $body = @{ movieIds = @($batch | ForEach-Object { [int](Get-Prop $_ 'id') }); deleteFiles = $false; addImportExclusion = $AddExclusion.IsPresent } |
                ConvertTo-Json -Depth 3 -Compress
            try {
                $null = Invoke-RestMethod -Uri "$BaseUrl/movie/editor" -Method Delete -Headers $headers -Body $body -ContentType 'application/json' -TimeoutSec 300
                $batch | ForEach-Object { $removed.Add($_) }
            } catch {
                Write-Log "ERROR deleting batch starting at $i : $_"
            }
        }

        # Record only what was actually removed, then dedupe (latest RemovedOn wins).
        $existing = @()
        if (Test-Path $notFoundCsv) { $existing = @(Import-Csv $notFoundCsv -Encoding utf8) }
        $all = @($existing) + @($removed | ForEach-Object { New-NotFoundRow $_ $today })
        if ($all.Count -gt 0) {
            @($all | Group-Object { if ($_.StashDbUrl) { $_.StashDbUrl } else { "$($_.Studio)|$($_.Title)" } } |
                ForEach-Object { $_.Group | Sort-Object RemovedOn -Descending | Select-Object -First 1 }) |
                Select-Object $columns | Export-Csv -Path $notFoundCsv -NoTypeInformation -Encoding utf8
        }
        $summary = "Removed $($removed.Count) of $($candidates.Count) candidates (of $($movies.Count) scenes). List: $notFoundHtml"
    }

    Write-HtmlReport
    Write-Log $summary
    Write-Output $summary
    Limit-Log
    exit 0
} catch {
    Write-Log "UNHANDLED ERROR: $_"
    Write-Output "Script failed: $_"
    exit 1
}
