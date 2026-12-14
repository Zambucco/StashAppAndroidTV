param(
    [switch]$Apply,
    [string]$Server = 'http://192.168.1.172:10000',
    [string]$NasHost = 'root@192.168.1.172',
    [string]$OutDir = "$PSScriptRoot\out",
    [switch]$SkipImages,
    [switch]$SkipScenes
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

# Safe property read (StrictMode throws on missing properties)
function Get-Prop($obj, [string]$name) { if ($null -ne $obj -and $obj.PSObject.Properties[$name]) { $obj.$name } else { $null } }

# Ensure output directory exists
if (-not (Test-Path $OutDir -PathType Container)) {
    New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
}

# GraphQL helper
function Invoke-Gql {
    param(
        [string]$Query,
        [hashtable]$Variables = @{}
    )
    $uri = "$Server/graphql"
    $body = @{
        query     = $Query
        variables = $Variables
    } | ConvertTo-Json -Depth 20 -Compress

    $response = Invoke-RestMethod -Uri $uri -Method Post -ContentType 'application/json' -Body $body -SkipCertificateCheck
    if (Get-Prop $response 'errors') {
        throw "GraphQL errors: $($response.errors | ConvertTo-Json -Depth 5 -Compress)"
    }
    return $response.data
}

# Normalize path to start with "/data/"
function Normalize-Path {
    param([string]$Path)
    if (-not $Path) { return $Path }
    # Ensure leading slash
    if ($Path -notmatch '^/') { $Path = "/$Path" }
    # Ensure it starts with /data/ but may already; no further action needed
    return $Path
}

# Validate a real calendar date with year 1900-2100
function Test-ValidDate {
    param(
        [int]$Year,
        [int]$Month,
        [int]$Day
    )
    if ($Year -lt 1900 -or $Year -gt 2100) { return $false }
    if ($Month -lt 1 -or $Month -gt 12) { return $false }
    if ($Day -lt 1 -or $Day -gt 31) { return $false }
    try {
        $null = [datetime]::new($Year, $Month, $Day)
        return $true
    } catch {
        return $false
    }
}

# Extract date from a text using rules a-e; returns [PSCustomObject]@{Iso;Precision;Text} or $null
function Get-TextDate {
    param(
        [string]$Text
    )
    if (-not $Text) { return $null }

    # Helper to validate and return object
    function Return-Date {
        param([int]$Year, [int]$Month, [int]$Day, [string]$Precision)
        if (Test-ValidDate -Year $Year -Month $Month -Day $Day) {
            return [PSCustomObject]@{
                Iso       = '{0:D4}-{1:D2}-{2:D2}' -f $Year, $Month, $Day
                Precision = $Precision
            }
        }
        return $null
    }

    # a) yyyy-M-d (not adjacent to other digits)
    if ($Text -match '(?<!\d)(?<year>\d{4})-(?<month>\d{1,2})-(?<day>\d{1,2})(?!\d)') {
        $y = [int]$matches['year']
        $m = [int]$matches['month']
        $d = [int]$matches['day']
        $result = Return-Date -Year $y -Month $m -Day $d -Precision 'DAY'
        if ($result) { return $result }
    }

    # b) yyyy-M (not adjacent to other digits)
    if ($Text -match '(?<!\d)(?<year>\d{4})-(?<month>\d{1,2})(?!\d)') {
        $y = [int]$matches['year']
        $m = [int]$matches['month']
        $result = Return-Date -Year $y -Month $m -Day 1 -Precision 'MONTH'
        if ($result) { return $result }
    }

    # c) d/m/y with separators / . -
    if ($Text -match '(?<!\d)(?<first>\d{1,2})[\/\.\-](?<second>\d{1,2})[\/\.\-](?<year>\d{2}(?:\d{2})?)(?!\d)') {
        $f = [int]$matches['first']
        $s = [int]$matches['second']
        $yearStr = $matches['year']
        if ($yearStr.Length -eq 2) {
            $y = 2000 + [int]$yearStr
        } else {
            $y = [int]$yearStr
        }
        # UK day-first, swap if second >12 and first <=12
        if ($s -gt 12 -and $f -le 12) {
            $month = $f
            $day = $s
        } else {
            $day = $f
            $month = $s
        }
        $result = Return-Date -Year $y -Month $month -Day $day -Precision 'DAY'
        if ($result) { return $result }
    }

    # d) Month name (full/abbr/sept) + optional comma/apostrophe + year
    $monthMap = @{
        'january'=1; 'jan'=1; 'february'=2; 'feb'=2; 'march'=3; 'mar'=3;
        'april'=4; 'apr'=4; 'may'=5; 'june'=6; 'jun'=6; 'july'=7; 'jul'=7;
        'august'=8; 'aug'=8; 'september'=9; 'sept'=9; 'sep'=9;
        'october'=10; 'oct'=10; 'november'=11; 'nov'=11; 'december'=12; 'dec'=12
    }
    $monthNames = ($monthMap.Keys -join '|')
    if ($Text -imatch "(?<![a-z])(?<monthName>$monthNames)\.?\s*['`,]?\s*(?<year>\d{2}(?:\d{2})?)\b") {
        $monthKey = $matches['monthName'].ToLower()
        $month = $monthMap[$monthKey]
        $yearStr = $matches['year']
        if ($yearStr.Length -eq 2) { $y = 2000 + [int]$yearStr } else { $y = [int]$yearStr }
        $result = Return-Date -Year $y -Month $month -Day 1 -Precision 'MONTH'
        if ($result) { return $result }
    }

    # e) standalone 4-digit year 1990..2035 (word boundary, not part of longer number, not followed by x or p)
    if ($Text -match '(?<!\d)(?<year>19[9]\d|20[0-2]\d|203[0-5])(?!\d)(?![xp])') {
        $y = [int]$matches['year']
        $result = Return-Date -Year $y -Month 1 -Day 1 -Precision 'YEAR'
        if ($result) { return $result }
    }

    return $null
}

# Run SSH commands (helper)
function Invoke-SshCommand {
    param([string]$Command)
    & ssh $NasHost $Command 2>&1
}

function Invoke-ScpToRemote {
    param([string]$LocalPath, [string]$RemotePath)
    scp $LocalPath "${NasHost}:${RemotePath}"
}

# Extract embedded metadata for videos (batch)
function Get-VideoMetadata {
    param([string[]]$Paths)
    if ($Paths.Count -eq 0) { return @{} }

    $tempDir = [System.IO.Path]::GetTempPath()
    $pathsFile = Join-Path $tempDir "datefill_video_paths_$PID.txt"
    $scriptFile = Join-Path $tempDir "datefill_video_probe_$PID.sh"

    # Write paths (UTF-8, LF, no BOM)
    $Paths -join "`n" | Set-Content -Path $pathsFile -Encoding utf8NoBOM -NoNewline

    # Write probe script
    @'
#!/bin/sh
while IFS= read -r p; do
    t=$(ffprobe -v quiet -show_entries format_tags=creation_time -of default=nw=1:nk=1 "$p" 2>/dev/null | head -1)
    printf "%s\t%s\n" "$p" "$t"
done < /paths.txt
'@ | Set-Content -Path $scriptFile -Encoding utf8NoBOM -NoNewline

    try {
        Invoke-ScpToRemote -LocalPath $pathsFile -RemotePath "/tmp/datefill_paths.txt"
        Invoke-ScpToRemote -LocalPath $scriptFile -RemotePath "/tmp/datefill_probe.sh"

        $dockerCmd = "docker run --rm -i --entrypoint sh -v '/mnt/user/data/media/stash2:/data:ro' -v /tmp/datefill_paths.txt:/paths.txt:ro -v /tmp/datefill_probe.sh:/probe.sh:ro stashapp/stash -c 'sh /probe.sh'"
        $output = Invoke-SshCommand -Command $dockerCmd

        $meta = @{}
        $output -split "`n" | ForEach-Object {
            $line = $_.Trim()
            if ($line -match '^(.+)\t(.*)') {
                $pathNorm = Normalize-Path $matches[1]
                $rawDate = $matches[2]
                $meta[$pathNorm] = $rawDate
            }
        }
        return $meta
    } finally {
        Remove-Item -Force -ErrorAction SilentlyContinue $pathsFile, $scriptFile
    }
}

# Extract embedded metadata for images (batch)
function Get-ImageMetadata {
    param([string[]]$Paths)
    if ($Paths.Count -eq 0) { return @{} }

    $tempDir = [System.IO.Path]::GetTempPath()
    $pathsFile = Join-Path $tempDir "datefill_image_paths_$PID.txt"
    $pyScriptFile = Join-Path $tempDir "datefill_image_probe_$PID.py"

    $Paths -join "`n" | Set-Content -Path $pathsFile -Encoding utf8NoBOM -NoNewline

    # Python script to extract EXIF
    @'
import sys
from PIL import Image

with open('/paths.txt', 'r') as f:
    for line in f:
        path = line.strip()
        if not path:
            continue
        date_str = ''
        try:
            img = Image.open(path)
            exif = img.getexif()
            # Try Exif IFD for DateTimeOriginal (36867)
            exif_ifd = exif.get_ifd(0x8769) if hasattr(exif, 'get_ifd') else None
            dt = None
            if exif_ifd:
                dt = exif_ifd.get(36867)  # DateTimeOriginal
            if not dt:
                # fallback to main DateTime (306)
                dt = exif.get(306)
            if dt:
                # EXIF format "YYYY:MM:DD HH:MM:SS"
                parts = dt.split()
                date_str = parts[0].replace(':', '-')
        except:
            pass
        print(f"{path}\t{date_str}")
'@ | Set-Content -Path $pyScriptFile -Encoding utf8NoBOM -NoNewline

    try {
        Invoke-ScpToRemote -LocalPath $pathsFile -RemotePath "/tmp/datefill_paths.txt"
        Invoke-ScpToRemote -LocalPath $pyScriptFile -RemotePath "/tmp/datefill_image.py"

        $dockerCmd = "docker run --rm -i --entrypoint sh -v '/mnt/user/data/media/stash2:/data:ro' -v /tmp/datefill_paths.txt:/paths.txt:ro -v /tmp/datefill_image.py:/image.py:ro python:3.12-slim -c 'pip install -q pillow && python /image.py'"
        $output = Invoke-SshCommand -Command $dockerCmd

        $meta = @{}
        $output -split "`n" | ForEach-Object {
            $line = $_.Trim()
            if ($line -match '^(.+)\t(.*)') {
                $pathNorm = Normalize-Path $matches[1]
                $rawDate = $matches[2]
                $meta[$pathNorm] = $rawDate
            }
        }
        return $meta
    } finally {
        Remove-Item -Force -ErrorAction SilentlyContinue $pathsFile, $pyScriptFile
    }
}

# Convert raw metadata string to yyyy-MM-dd, discarding invalid dates
function Parse-MetadataDate {
    param([string]$Raw)
    if (-not $Raw) { return $null }
    # Try to extract date part (first 10 chars for ISO, or from EXIF already yyyy-MM-dd)
    if ($Raw -match '^(\d{4}-\d{2}-\d{2})') {
        $dateStr = $matches[1]
    } else {
        return $null
    }
    try {
        $date = [datetime]::ParseExact($dateStr, 'yyyy-MM-dd', $null)
    } catch {
        return $null
    }
    $year = $date.Year
    if ($year -lt 2000 -or $year -eq 1970 -or $year -eq 1904) { return $null }
    if ($date -gt (Get-Date)) { return $null }
    return $dateStr
}

# Determine chosen date per item
function Get-ChosenDate {
    param(
        [string]$TextIso,
        [string]$TextPrecision,
        [string]$MetadataIso
    )
    if (-not $TextIso -and -not $MetadataIso) {
        return @{ Chosen = $null; Precision = $null; Source = $null; Review = $false; Note = 'no date found' }
    }

    if ($TextPrecision -eq 'DAY') {
        return @{
            Chosen    = $TextIso
            Precision = 'DAY'
            Source    = 'title'   # will be overridden with actual text source
            Review    = $false
            Note      = ''
        }
    }

    if ($TextPrecision -in @('MONTH','YEAR')) {
        if ($MetadataIso) {
            $matchPrefix = if ($TextPrecision -eq 'MONTH') { $TextIso.Substring(0,7) } else { $TextIso.Substring(0,4) }
            if ($MetadataIso.StartsWith($matchPrefix)) {
                return @{
                    Chosen    = $MetadataIso
                    Precision = 'DAY'
                    Source    = 'metadata (matches title)'
                    Review    = $false
                    Note      = ''
                }
            } else {
                return @{
                    Chosen    = $TextIso
                    Precision = $TextPrecision
                    Source    = 'title' # overridden
                    Review    = $false
                    Note      = "metadata disagrees: $MetadataIso"
                }
            }
        } else {
            return @{
                Chosen    = $TextIso
                Precision = $TextPrecision
                Source    = 'title'
                Review    = $false
                Note      = ''
            }
        }
    }

    if (-not $TextIso -and $MetadataIso) {
        return @{
            Chosen    = $MetadataIso
            Precision = 'DAY'
            Source    = 'metadata only'
            Review    = $true
            Note      = ''
        }
    }

    return @{ Chosen = $null; Precision = $null; Source = $null; Review = $false; Note = 'no date found' }
}

# Main processing
$timestamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$report = @()

# Gather all undated scenes
$undatedScenes = @()
if (-not $SkipScenes) {
    Write-Host "Fetching undated scenes..."
    $query = @'
query findScenes($filter: FindFilterType!, $sceneFilter: SceneFilterType!) {
  findScenes(filter: $filter, scene_filter: $sceneFilter) {
    scenes {
      id
      title
      custom_fields
      files { path }
    }
  }
}
'@
    $variables = @{
        filter = @{ per_page = -1 }
        sceneFilter = @{ date = @{ value = ""; modifier = "IS_NULL" } }
    }
    $data = Invoke-Gql $query $variables
    $undatedScenes = $data.findScenes.scenes
    Write-Host "Found $($undatedScenes.Count) undated scenes"
}

# Gather all undated images
$undatedImages = @()
if (-not $SkipImages) {
    Write-Host "Fetching undated images..."
    $query = @'
query findImages($filter: FindFilterType!, $imageFilter: ImageFilterType!) {
  findImages(filter: $filter, image_filter: $imageFilter) {
    images {
      id
      title
      custom_fields
      visual_files {
        __typename
        ... on ImageFile { path }
        ... on VideoFile { path }
      }
    }
  }
}
'@
    $variables = @{
        filter = @{ per_page = -1 }
        imageFilter = @{ date = @{ value = ""; modifier = "IS_NULL" } }
    }
    $data = Invoke-Gql $query $variables
    $undatedImages = $data.findImages.images
    Write-Host "Found $($undatedImages.Count) undated images"
}

# Collect paths for metadata extraction
$scenePaths = @()
$sceneItemMap = @{}  # normalized path -> original item
foreach ($scene in $undatedScenes) {
    $path = if ($scene.files -and $scene.files[0].path) { $scene.files[0].path } else { $null }
    if ($path) {
        $norm = Normalize-Path $path
        $scenePaths += $norm
        $sceneItemMap[$norm] = $scene
    }
}
$imagePaths = @()
$imageItemMap = @{}
foreach ($img in $undatedImages) {
    $vf = $img.visual_files | Where-Object { $_.__typename -eq 'ImageFile' -or $_.__typename -eq 'VideoFile' }
    $path = if ($vf -and $vf[0].path) { $vf[0].path } else { $null }
    if ($path) {
        $norm = Normalize-Path $path
        $imagePaths += $norm
        $imageItemMap[$norm] = $img
    }
}

# Fetch video metadata
$videoMeta = @{}
if ($scenePaths.Count -gt 0) {
    Write-Host "Extracting video metadata for $($scenePaths.Count) files..."
    $videoMeta = Get-VideoMetadata -Paths $scenePaths
}
# Fetch image metadata
$imageMeta = @{}
if ($imagePaths.Count -gt 0) {
    Write-Host "Extracting image metadata for $($imagePaths.Count) files..."
    $imageMeta = Get-ImageMetadata -Paths $imagePaths
}

# Process scenes
function Process-Items {
    param(
        [array]$Items,
        [hashtable]$ItemMap,
        [hashtable]$Metadata,
        [string]$Type   # 'Scenes' or 'Images'
    )
    $results = @()
    foreach ($item in $Items) {
        $files = Get-Prop $item 'files'
        $path = if ($files) { Get-Prop $files[0] 'path' } else { $null }
        if (-not $path) { $path = if (Get-Prop $item 'visual_files') { ($item.visual_files | Where-Object { $_.__typename -eq 'ImageFile' -or $_.__typename -eq 'VideoFile' } | Select-Object -First 1).path } else { $null } }
        $normPath = if ($path) { Normalize-Path $path } else { $null }

        $title = $item.title
        $originalTitle = Get-Prop (Get-Prop $item 'custom_fields') 'original_title'
        $filename = if ($path) { [System.IO.Path]::GetFileNameWithoutExtension($path) } else { $null }
        $folder = if ($normPath) {
            $dir = [System.IO.Path]::GetDirectoryName($normPath)
            if ($dir) { $dir.Split('/')[-1] } else { $null }
        } else { $null }

        # Try text sources in order
        $textDate = $null
        $textFrom = $null
        $textPrecision = $null
        foreach ($textSource in @(
            @{ Text = $title; Source = 'title' },
            @{ Text = $originalTitle; Source = 'original_title' },
            @{ Text = $filename; Source = 'filename' },
            @{ Text = $folder; Source = 'folder' }
        )) {
            if (-not $textSource.Text) { continue }
            $td = Get-TextDate -Text $textSource.Text
            if ($td) {
                $textDate = $td.Iso
                $textPrecision = $td.Precision
                $textFrom = $textSource.Source
                break
            }
        }

        # Metadata date
        $rawMeta = if ($normPath -and $Metadata.ContainsKey($normPath)) { $Metadata[$normPath] } else { $null }
        $metaDate = if ($rawMeta) { Parse-MetadataDate -Raw $rawMeta } else { $null }

        # Decision
        $choice = Get-ChosenDate -TextIso $textDate -TextPrecision $textPrecision -MetadataIso $metaDate
        # Override Source if decision used title (i.e., text derived)
        if ($choice.Source -eq 'title') {
            $choice.Source = $textFrom
        } elseif ($choice.Source -eq 'title' -and $choice.Note -match 'metadata disagrees') {
            $choice.Source = $textFrom
        }

        $results += [PSCustomObject]@{
            Type            = $Type
            Id              = $item.id
            Title           = $title
            Path            = $normPath
            TextDate        = $textDate
            TextPrecision   = $textPrecision
            TextFrom        = $textFrom
            MetadataDate    = $metaDate
            Chosen          = $choice.Chosen
            Precision       = $choice.Precision
            Source          = $choice.Source
            Review          = $choice.Review
            Note            = $choice.Note
            OriginalItem    = $item
        }
    }
    return $results
}

$sceneResults = Process-Items -Items $undatedScenes -ItemMap $sceneItemMap -Metadata $videoMeta -Type 'Scenes'
$imageResults = Process-Items -Items $undatedImages -ItemMap $imageItemMap -Metadata $imageMeta -Type 'Images'

$allResults = $sceneResults + $imageResults

# Export CSV
$csvPath = Join-Path $OutDir "datefill-scenes-images-$timestamp.csv"
$allResults | Select-Object Type, Id, Title, Path, TextDate, TextPrecision, TextFrom, MetadataDate, Chosen, Precision, Source, Review, Note |
    Export-Csv -Path $csvPath -NoTypeInformation -Encoding UTF8
Write-Host "Report written to $csvPath"

# Summary
Write-Host "`n=== Summary ==="
$summaryBySource = $allResults | Where-Object { $_.Chosen } | Group-Object -Property Source | ForEach-Object {
    [PSCustomObject]@{
        Source = $_.Name
        Count  = $_.Count
    }
}
$summaryBySource | Format-Table -AutoSize
$skipped = ($allResults | Where-Object { -not $_.Chosen }).Count
$reviewCount = ($allResults | Where-Object { $_.Review -eq $true }).Count
Write-Host "Skipped (no date): $skipped"
Write-Host "Items with Review flag: $reviewCount"

# Apply updates if -Apply
if ($Apply) {
    Write-Host "`nApplying updates..."
    $updates = $allResults | Where-Object { $_.Chosen -and $_.Precision }
    $typeGroups = $updates | Group-Object -Property Type
    foreach ($group in $typeGroups) {
        $type = $group.Name
        $counter = 0
        foreach ($item in $group.Group) {
            try {
                $mutation = ''
                if ($type -eq 'Scenes') {
                    $mutation = @'
mutation($id: ID!, $date: String!, $precision: String!, $source: String!) {
  sceneUpdate(input: { id: $id, date: $date, custom_fields: { partial: { date_precision: $precision, date_source: $source } } }) {
    id
  }
}
'@
                } else {
                    $mutation = @'
mutation($id: ID!, $date: String!, $precision: String!, $source: String!) {
  imageUpdate(input: { id: $id, date: $date, custom_fields: { partial: { date_precision: $precision, date_source: $source } } }) {
    id
  }
}
'@
                }
                $vars = @{
                    id        = $item.Id
                    date      = $item.Chosen
                    precision = $item.Precision
                    source    = $item.Source
                }
                $null = Invoke-Gql -Query $mutation -Variables $vars
                $counter++
                if ($counter % 50 -eq 0) {
                    Write-Host "Updated $counter ${type}..."
                }
            } catch {
                Write-Warning "Failed to update $($item.Id) ($type): $_"
                continue
            }
        }
        Write-Host "Finished updating ${type}: total $counter"
    }
    Write-Host "Apply complete."
}

# Cleanup remote temp files (best effort)
try {
    Invoke-SshCommand -Command 'rm -f /tmp/datefill_paths.txt /tmp/datefill_probe.sh /tmp/datefill_image.py /tmp/datefill_image.py' | Out-Null
} catch {
    # ignore
}

Write-Host "Done."


