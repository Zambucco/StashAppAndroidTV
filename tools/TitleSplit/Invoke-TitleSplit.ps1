#Requires -Version 7.0
<#
.SYNOPSIS
    Dry-runs the GigVault title-splitting rules (mirror of PerformanceTitleParser.kt).

.DESCRIPTION
    Reads the same fixture as PerformanceTitleParserTest.kt (app/src/test/resources/title-cases.json) so the
    PowerShell mirror and the Kotlin parser used by the app cannot drift apart.

    Default (fixture) mode verifies every case and exits non-zero on a mismatch.
    Use -Titles or -TitlesFile to split a list of titles and print CSV instead.

.EXAMPLE
    pwsh -File tools/TitleSplit/Invoke-TitleSplit.ps1

.EXAMPLE
    pwsh -File tools/TitleSplit/Invoke-TitleSplit.ps1 -TitlesFile titles.txt -Artists 'Backwater Roll Blues Band' -Venues 'The 1865' | Format-Table
#>
[CmdletBinding(DefaultParameterSetName = 'Verify')]
param(
    [string]$Fixture = (Join-Path $PSScriptRoot '..\..\app\src\test\resources\title-cases.json'),

    [Parameter(ParameterSetName = 'Verify')]
    [switch]$Verify,

    [Parameter(ParameterSetName = 'Titles', Mandatory)]
    [string[]]$Titles,

    [Parameter(ParameterSetName = 'File', Mandatory)]
    [string]$TitlesFile,

    [string[]]$Artists = @(),
    [string[]]$Venues = @(),
    [string[]]$Festivals = @(),

    [int]$MinRepeats = 3
)

$script:Months = @{
    january = 1; jan = 1; february = 2; feb = 2; march = 3; mar = 3; april = 4; apr = 4; may = 5
    june = 6; jun = 6; july = 7; jul = 7; august = 8; aug = 8; september = 9; sept = 9; sep = 9
    october = 10; oct = 10; november = 11; nov = 11; december = 12; dec = 12
}

$script:BlacklistNames = @('various artists', 'various artist', 'va', 'v a', 'tbc', 'tba', 'unknown', 'guests', 'guest', 'festie man')
$script:FestivalWords = @('festival', 'fest', 'weekender', 'fringe', 'carnival', 'gathering', 'jamboree')
$script:VenueWords = @(
    'tavern', 'hotel', 'inn', 'pub', 'bar', 'club', 'hall', 'rooms', 'room', 'arms', 'pavilion', 'theatre',
    'theater', 'arena', 'stadium', 'park', 'centre', 'center', 'venue', 'brewery', 'mill', 'farm', 'church',
    'stage', 'marquee', 'academy', 'ballroom', 'casino', 'cellar', 'cellars', 'tap', 'brewhouse', 'barns',
    'skittle', 'alehouse'
)
$script:NonSongWords = @(
    'festival', 'fest', 'weekender', 'presents', 'compilation', 'highlights', 'trailer', 'interview', 'vlog',
    'official video', 'live at', 'soundcheck', 'backstage', 'awards'
)
$script:SeparatorPattern = '\s+(?:-{1,2}|~)\s+|\s*(?:—|–)\s*|\s*\|\s*'
$script:ArtistJoinerPattern = '\s+(?:&|and|/|\+|feat\.?|featuring|with)\s+'

# Fuzzy second pass: filler words never distinguish one entity from another.
$script:FuzzyStopWords = @('the', 'a', 'an', 'and', 'of', 'at', 'in', 'on', 'to', 'for', 'with', 'live', 'presents')
$script:FuzzyMinSizeRatio = 0.6

function ConvertTo-NormalizedTitle {
    param([string]$Text)
    if ([string]::IsNullOrEmpty($Text)) { return '' }
    $value = $Text.Replace([char]0x00A0, ' ').Replace([char]0x2044, '/').Replace([char]0x2215, '/')
    $value = $value -replace '[\u200B-\u200D\uFEFF\u00AD]', ''
    $value = $value -replace '\s+', ' '
    return $value.Trim().Trim(',', ';', '-', ':').Trim()
}

function Get-EntityKey {
    param([string]$Name)
    $value = (ConvertTo-NormalizedTitle $Name).ToLowerInvariant().Replace('&', ' ')
    $value = $value -replace '\band\b', ' '
    $value = $value -replace '[^a-z0-9]+', ' '
    $value = ($value -replace '\s+', ' ').Trim()
    if ($value.StartsWith('the ')) { $value = $value.Substring(4).Trim() }
    return $value
}

function Clear-TitleNoise {
    param([string]$Raw)
    $value = ConvertTo-NormalizedTitle $Raw
    $value = $value -replace '\.(?:mp4|mkv|mov|m4v|webm|avi|wmv|ts|mpg|mpeg)$', ''
    $value = $value -replace '^clip\s*#?\s*\d{1,4}\s*(?:[-\u2013\u2014:.]|$)\s*', ''
    $value = $value -replace '\(\s*festie\s*man\s*\)', ' '
    $value = $value -replace '\b\d{3,4}\s*[xX×]\s*\d{3,4}\s*[pPiI]?\b', ' '
    $value = $value -replace '\b(?:2160|1440|1080|720|480|360)\s*[pPiI]\b', ' '
    $value = $value -replace '\b[248]\s*[kK]\b', ' '
    $value = $value -replace '\s*\(\s*\d{1,2}\s*\)\s*$', ' '
    return ConvertTo-NormalizedTitle $value
}

function Test-PresentedClip {
    param([string]$Raw)
    $value = ConvertTo-NormalizedTitle $Raw
    $match = [regex]::Match($value, '\bfestie\s*man\b', 'IgnoreCase')
    return $match.Success -and $match.Index -le 24
}

function Split-TitleSegments {
    param([string]$Text)
    return @([regex]::Split($Text, $script:SeparatorPattern) | ForEach-Object { ConvertTo-NormalizedTitle $_ } | Where-Object { $_ })
}

function ConvertTo-IsoDate {
    param([int]$Year, [int]$Month, [int]$Day)
    if ($Year -lt 1900 -or $Year -gt 2100 -or $Month -lt 1 -or $Month -gt 12 -or $Day -lt 1) { return $null }
    $length = switch ($Month) {
        2 { if (($Year % 4 -eq 0 -and $Year % 100 -ne 0) -or $Year % 400 -eq 0) { 29 } else { 28 } }
        { $_ -in 4, 6, 9, 11 } { 30 }
        default { 31 }
    }
    if ($Day -gt $length) { return $null }
    return '{0:D4}-{1:D2}-{2:D2}' -f $Year, $Month, $Day
}

function Resolve-ShortYear {
    param([int]$Year)
    if ($Year -ge 1900 -and $Year -le 2100) { return $Year }
    if ($Year -ge 0 -and $Year -le 99) { return 2000 + $Year }
    return $null
}

function Get-TitleDate {
    param([string]$Segment)
    $residual = {
        param($Match)
        ConvertTo-NormalizedTitle ($Segment.Substring(0, $Match.Index) + ' ' + $Segment.Substring($Match.Index + $Match.Length))
    }

    foreach ($match in [regex]::Matches($Segment, '(?<!\d)(\d{4})-(\d{1,2})-(\d{1,2})(?!\d)')) {
        $iso = ConvertTo-IsoDate ([int]$match.Groups[1].Value) ([int]$match.Groups[2].Value) ([int]$match.Groups[3].Value)
        if ($iso) { return @{ Iso = $iso; Precision = 'DAY'; Note = $null; Rest = (& $residual $match) } }
    }
    foreach ($match in [regex]::Matches($Segment, '(?<!\d)(\d{4})-(\d{1,2})(?![-\d])')) {
        $iso = ConvertTo-IsoDate ([int]$match.Groups[1].Value) ([int]$match.Groups[2].Value) 1
        if ($iso) { return @{ Iso = $iso; Precision = 'MONTH'; Note = $null; Rest = (& $residual $match) } }
    }
    $dmy = '(?<!\d)(\d{1,2})\s*[/.\-\u2044\u2215]\s*(\d{1,2})\s*[/.\-\u2044\u2215]\s*(\d{2,4})(?!\d)'
    foreach ($match in [regex]::Matches($Segment, $dmy)) {
        $first = [int]$match.Groups[1].Value
        $second = [int]$match.Groups[2].Value
        $year = Resolve-ShortYear ([int]$match.Groups[3].Value)
        if ($null -eq $year) { continue }
        $swap = $second -gt 12 -and $first -le 12
        $day = if ($swap) { [int]$second } else { $first }
        $month = if ($swap) { $first } else { [int]$second }
        $note = if ($day -le 12 -and $month -le 12) { 'date_ambiguous' } else { $null }
        $iso = ConvertTo-IsoDate $year $month $day
        if ($iso) { return @{ Iso = $iso; Precision = 'DAY'; Note = $note; Rest = (& $residual $match) } }
    }
    $monthYear = '\b(september|sept|sep|january|jan|february|feb|march|mar|april|apr|may|june|jun|july|jul|august|aug|october|oct|november|nov|december|dec)\.?\s*,?\s*''?(\d{4}|\d{2})\b'
    $match = [regex]::Match($Segment, $monthYear, 'IgnoreCase')
    if ($match.Success) {
        $month = $script:Months[$match.Groups[1].Value.ToLowerInvariant()]
        $year = Resolve-ShortYear ([int]$match.Groups[2].Value)
        if ($month -and $year) {
            $iso = ConvertTo-IsoDate $year $month 1
            if ($iso) { return @{ Iso = $iso; Precision = 'MONTH'; Note = $null; Rest = (& $residual $match) } }
        }
    }
    $match = [regex]::Match($Segment, '^\s*(\d{4})\s*$')
    if ($match.Success) {
        $iso = ConvertTo-IsoDate ([int]$match.Groups[1].Value) 1 1
        if ($iso) { return @{ Iso = $iso; Precision = 'YEAR'; Note = $null; Rest = (& $residual $match) } }
    }
    return $null
}

function Test-ContainsWord {
    param([string]$Key, [string]$Word)
    return [regex]::IsMatch($Key, "(^| )$([regex]::Escape($Word))( |$)")
}

function Get-PromoteType {
    param([string]$Name)
    $key = Get-EntityKey $Name
    if ($script:FestivalWords | Where-Object { Test-ContainsWord $key $_ }) { return 'FESTIVAL' }
    if ($script:VenueWords | Where-Object { Test-ContainsWord $key $_ }) { return 'VENUE' }
    return $null
}

function Test-NameMatch {
    param([string]$Candidate, [string]$KnownName)
    $a = Get-EntityKey $Candidate
    $b = Get-EntityKey $KnownName
    if (-not $a -or -not $b) { return $false }
    if ($a -eq $b) { return $true }
    $shorter = if ($a.Length -le $b.Length) { $a } else { $b }
    $longer = if ($a.Length -le $b.Length) { $b } else { $a }
    return $shorter.Length -ge 8 -and $longer.Contains($shorter)
}

function Find-BestMatch {
    param([string]$Candidate, [string[]]$Names)
    $best = $null
    $bestLength = -1
    foreach ($name in $Names) {
        if (Test-NameMatch $Candidate $name) {
            $length = (Get-EntityKey $name).Length
            if ($length -gt $bestLength) { $best = $name; $bestLength = $length }
        }
    }
    return $best
}

function Get-FuzzyTokens {
    param([string]$Name)
    $tokens = @()
    foreach ($token in ((Get-EntityKey $Name) -split ' ')) {
        if (-not $token) { continue }
        if ($script:FuzzyStopWords -contains $token) { continue }
        if ($script:FuzzyGenericWords -contains $token) { continue }
        if ($token -match '^\d{1,4}$') { continue }
        if ($tokens -contains $token) { continue }
        $tokens += $token
    }
    return $tokens
}

function Test-LevenshteinAtMost {
    param([string]$A, [string]$B, [int]$Max)
    if ([math]::Abs($A.Length - $B.Length) -gt $Max) { return $false }
    $previous = New-Object 'int[]' ($B.Length + 1)
    $current = New-Object 'int[]' ($B.Length + 1)
    for ($j = 0; $j -le $B.Length; $j++) { $previous[$j] = $j }
    for ($i = 1; $i -le $A.Length; $i++) {
        $current[0] = $i
        $rowMin = $current[0]
        for ($j = 1; $j -le $B.Length; $j++) {
            $substitution = $previous[$j - 1] + $(if ($A[$i - 1] -eq $B[$j - 1]) { 0 } else { 1 })
            $value = [math]::Min([math]::Min($current[$j - 1] + 1, $previous[$j] + 1), $substitution)
            $current[$j] = $value
            if ($value -lt $rowMin) { $rowMin = $value }
        }
        if ($rowMin -gt $Max) { return $false }
        $swap = $previous
        $previous = $current
        $current = $swap
    }
    return $previous[$B.Length] -le $Max
}

function Test-CloseToken {
    param([string]$A, [string]$B)
    if ($A -eq $B) { return $true }
    if ($A.Length -ge 4 -and $B.Length -ge 4 -and [math]::Abs($A.Length - $B.Length) -le 2) {
        if ($A.StartsWith($B) -or $B.StartsWith($A)) { return $true }
    }
    return $A.Length -ge 5 -and $B.Length -ge 5 -and (Test-LevenshteinAtMost $A $B 1)
}

function Test-FuzzyNameMatch {
    param([string]$Candidate, [string]$KnownName)
    $a = @(Get-FuzzyTokens $Candidate)
    $b = @(Get-FuzzyTokens $KnownName)
    if ($a.Count -lt 2 -or $b.Count -lt 2) { return $false }
    $shorter = if ($a.Count -le $b.Count) { $a } else { $b }
    $longer = if ($a.Count -le $b.Count) { $b } else { $a }
    if ($shorter.Count -lt $longer.Count * $script:FuzzyMinSizeRatio) { return $false }
    if (-not ($shorter | Where-Object { $_.Length -ge 4 })) { return $false }
    foreach ($token in $shorter) {
        if (-not ($longer | Where-Object { Test-CloseToken $token $_ })) { return $false }
    }
    return $true
}

function Find-BestFuzzyMatch {
    param([string]$Candidate, [string[]]$Names)
    $best = $null
    $bestLength = -1
    foreach ($name in $Names) {
        if (Test-FuzzyNameMatch $Candidate $name) {
            $length = (Get-EntityKey $name).Length
            if ($length -gt $bestLength) { $best = $name; $bestLength = $length }
        }
    }
    return $best
}

function Resolve-KnownEntity {
    param([string]$Candidate, $Known, [switch]$Fuzzy)
    $match = Find-BestMatch $Candidate $Known.Festivals
    if ($match) { return @{ Type = 'FESTIVAL'; Name = $match } }
    $match = Find-BestMatch $Candidate $Known.Venues
    if ($match) { return @{ Type = 'VENUE'; Name = $match } }
    $match = Find-BestMatch $Candidate $Known.Artists
    if ($match) { return @{ Type = 'ARTIST'; Name = $match } }
    if (-not $Fuzzy) { return $null }
    $match = Find-BestFuzzyMatch $Candidate $Known.Festivals
    if ($match) { return @{ Type = 'FESTIVAL'; Name = $match } }
    $match = Find-BestFuzzyMatch $Candidate $Known.Venues
    if ($match) { return @{ Type = 'VENUE'; Name = $match } }
    $match = Find-BestFuzzyMatch $Candidate $Known.Artists
    if ($match) { return @{ Type = 'ARTIST'; Name = $match } }
    return $null
}

function Test-LooksLikeSong {
    param([string]$Text)
    $value = ConvertTo-NormalizedTitle $Text
    if ($value.Length -lt 2 -or $value.Length -gt 80) { return $false }
    if ($value -notmatch '\p{L}') { return $false }
    $key = Get-EntityKey $value
    if (-not $key -or $script:BlacklistKeys -contains $key) { return $false }
    foreach ($word in $script:NonSongWords) {
        if (Test-ContainsWord $key (Get-EntityKey $word)) { return $false }
    }
    return $true
}

function New-TitleInfo {
    param($Raw, $Status, $Song, $Artists, $Venue, $Festival, $Date, $Precision, $Confidence, $Leftovers, $Ignored, $Proposed, $Notes)
    $needsSong = ($null -eq $Song -and $Status -eq 'READY')
    [pscustomobject]@{
        RawTitle     = $Raw
        Status       = $Status
        Confidence   = $Confidence
        Song         = $Song
        Artists      = @($Artists)
        Venue        = $Venue
        Festival     = $Festival
        Date         = $Date
        Precision    = $Precision
        Leftovers    = @($Leftovers)
        Ignored      = @($Ignored)
        Proposed     = @($Proposed)
        Notes        = @($Notes)
        NeedsSong    = $needsSong
        TitleToApply = if ($Status -eq 'READY') { if ($Song) { $Song } else { '♪ Unknown' } } else { $null }
    }
}

function New-BlankTitleInfo {
    param([string]$Raw, [string]$Status, [string]$Note)
    $cleaned = Clear-TitleNoise $Raw
    $ignored = if ($cleaned) { @($cleaned) } else { @() }
    return New-TitleInfo -Raw $Raw -Status $Status -Song $null -Artists @() -Venue $null -Festival $null `
        -Date $null -Precision 'NONE' -Confidence 'LOW' -Leftovers @() -Ignored $ignored -Proposed @() -Notes @($Note)
}

function Convert-TitleInfo {
    param([string]$Raw, $Known, [hashtable]$Promotions, [switch]$Fuzzy)

    $cleaned = Clear-TitleNoise $Raw
    if (Test-PresentedClip $Raw) { return New-BlankTitleInfo $Raw 'NON_PERFORMANCE' 'presenter_clip' }
    if (-not $cleaned) { return New-BlankTitleInfo $Raw 'UNPARSEABLE' 'empty_title' }
    if ($cleaned.StartsWith([char]0x266A)) { return New-BlankTitleInfo $Raw 'UNPARSEABLE' 'already_processed' }

    $notes = @()
    $artists = @()
    $leftLeft = @()
    $leftRight = @()
    $unresolved = @()
    $ignored = @()
    $proposed = @()
    $date = $null
    $precision = 'NONE'
    $venue = $null
    $festival = $null
    $suspicious = $false

    $at = $cleaned.IndexOf('@')
    $hasAt = $at -gt 0 -and $at -lt $cleaned.Length - 1
    $leftSegments = Split-TitleSegments $(if ($hasAt) { $cleaned.Substring(0, $at) } else { $cleaned })
    $rightSegments = if ($hasAt) { Split-TitleSegments $cleaned.Substring($at + 1) } else { @() }

    $segments = @()
    foreach ($segment in $leftSegments) { $segments += , @($segment, $true) }
    foreach ($segment in $rightSegments) { $segments += , @($segment, $false) }

    foreach ($entry in $segments) {
        $segment = $entry[0]
        $isLeft = $entry[1]

        $found = Get-TitleDate $segment
        if ($found) {
            if ($null -eq $date) {
                $date = $found.Iso
                $precision = $found.Precision
                if ($found.Note) { $notes += $found.Note }
            } else {
                $notes += "second_date_ignored:$($found.Iso)"
            }
            $segment = $found.Rest
            if (-not $segment) { continue }
        }

        $key = Get-EntityKey $segment
        if ($script:BlacklistKeys -contains $key) {
            $ignored += $segment
            $notes += "blacklisted:$key"
            continue
        }

        $joined = @(
            [regex]::Split($segment, $script:ArtistJoinerPattern) |
                ForEach-Object { ConvertTo-NormalizedTitle $_ } |
                Where-Object { $_ }
        )
        if ($joined.Count -gt 1) {
            $resolvedParts = @($joined | ForEach-Object { , @($_, (Resolve-KnownEntity $_ $Known -Fuzzy:$Fuzzy)) })
            $allArtists = $true
            foreach ($part in $resolvedParts) {
                if (-not $part[1] -or $part[1].Type -ne 'ARTIST') { $allArtists = $false }
            }
            if ($allArtists) {
                foreach ($part in $resolvedParts) {
                    $name = $part[1].Name
                    if (-not ($artists | Where-Object { (Get-EntityKey $_) -eq (Get-EntityKey $name) })) { $artists += $name }
                }
                continue
            }
        }

        $resolved = Resolve-KnownEntity $segment $Known -Fuzzy:$Fuzzy
        if ($resolved) {
            if ($Fuzzy -and -not (Test-NameMatch $segment $resolved.Name)) {
                # Only visible so the operator can see which name the fuzzy pass picked
                $notes += "fuzzy_$($resolved.Type.ToLowerInvariant()):$($resolved.Name)"
            }
            switch ($resolved.Type) {
                'ARTIST' {
                    if (-not ($artists | Where-Object { (Get-EntityKey $_) -eq (Get-EntityKey $resolved.Name) })) {
                        $artists += $resolved.Name
                    }
                }
                'VENUE' {
                    if (-not $venue) { $venue = $resolved.Name } else { $notes += "second_venue:$key" }
                }
                'FESTIVAL' {
                    if (-not $festival) { $festival = $resolved.Name } else { $notes += "second_festival:$key" }
                }
            }
            continue
        }

        if ($null -ne $Promotions -and $Promotions.ContainsKey($key)) {
            $promotion = $Promotions[$key]
            if (-not $promotion.Type) {
                $notes += "unclassified_repeats:$($promotion.Repeats)"
                $unresolved += $segment
            } else {
                switch ($promotion.Type) {
                    'ARTIST' {
                        if (-not ($artists | Where-Object { (Get-EntityKey $_) -eq (Get-EntityKey $promotion.Name) })) {
                            $artists += $promotion.Name
                        }
                    }
                    'VENUE' {
                        if (-not $venue) { $venue = $promotion.Name } else { $notes += "second_venue:$key" }
                    }
                    'FESTIVAL' {
                        if (-not $festival) { $festival = $promotion.Name } else { $notes += "second_festival:$key" }
                    }
                }
                $label = "$($promotion.Type):$($promotion.Name)"
                if ($proposed -notcontains $label) { $proposed += $label }
            }
            continue
        }

        if ($segment -notmatch '\p{L}') {
            $suspicious = $true
            $notes += 'unparsed_date_like'
        }
        if ($isLeft) { $leftLeft += $segment } else { $leftRight += $segment }
    }

    $candidates = @($leftLeft | Where-Object { Test-LooksLikeSong $_ })
    foreach ($bad in @($leftLeft | Where-Object { -not (Test-LooksLikeSong $_) })) { $notes += "not_a_song:$bad" }
    $song = if ($candidates.Count -eq 1) { $candidates[0] } else { $null }
    if ($candidates.Count -gt 1) { $notes += 'multiple_song_candidates' }
    if ($song -and $artists.Count -eq 0) { $notes += 'artist_missing' }

    if ($leftRight.Count -gt 0 -or $unresolved.Count -gt 0 -or $suspicious -or $candidates.Count -gt 1) {
        $status = 'REVIEW'
    } elseif (-not $date -and -not $venue -and -not $festival -and $artists.Count -eq 0 -and -not $song) {
        $status = 'UNPARSEABLE'
    } else {
        $status = 'READY'
    }
    if ($status -eq 'READY' -and -not $song) { $notes += 'song_unknown' }

    $facts = 0
    if ($artists.Count -gt 0) { $facts++ }
    if ($venue -or $festival) { $facts++ }
    if ($date) { $facts++ }
    if ($song) { $facts++ }
    $confidence = 'LOW'
    if ($status -eq 'READY') {
        if ($artists.Count -gt 0 -and ($venue -or $festival) -and $date) { $confidence = 'HIGH' }
        elseif ($facts -ge 2) { $confidence = 'MEDIUM' }
    }

    return New-TitleInfo -Raw $Raw -Status $status -Song $song -Artists $artists -Venue $venue -Festival $festival `
        -Date $date -Precision $precision -Confidence $confidence `
        -Leftovers (@($leftLeft) + @($leftRight) + @($unresolved)) -Ignored $ignored -Proposed $proposed -Notes $notes
}

function Convert-TitleInfoSafe {
    <#
        Exact pass first; only an ambiguous exact result (several possible songs) is retried with fuzzy names, and the
        fuzzy result is kept only when it actually finds the song. Mirrors PerformanceTitleParser.parseTitle.
    #>
    param([string]$Raw, $Known, [hashtable]$Promotions)
    $exact = Convert-TitleInfo -Raw $Raw -Known $Known -Promotions $Promotions
    if ($exact.Status -ne 'REVIEW' -or $exact.Notes -notcontains 'multiple_song_candidates') { return $exact }
    $lenient = Convert-TitleInfo -Raw $Raw -Known $Known -Promotions $Promotions -Fuzzy
    if ($lenient.Status -eq 'READY' -and $lenient.Song) { return $lenient }
    return $exact
}

function Invoke-TitleSplitCorpus {
    param([string[]]$TitleList, $Known, [int]$MinRepeats = 3)

    $pass1 = @($TitleList | ForEach-Object { Convert-TitleInfo -Raw $_ -Known $Known -Promotions $null })

    $seen = [ordered]@{}
    foreach ($info in $pass1) {
        foreach ($segment in $info.Leftovers) {
            $key = Get-EntityKey $segment
            if ($key -and -not ($script:BlacklistKeys -contains $key)) {
                if (-not $seen.Contains($key)) { $seen[$key] = [System.Collections.Generic.List[string]]::new() }
                $seen[$key].Add($segment)
            }
        }
    }

    $promotions = @{}
    foreach ($key in $seen.Keys) {
        $items = $seen[$key]
        if ($items.Count -ge $MinRepeats) {
            $canonical = ($items | Group-Object | Sort-Object Count -Descending | Select-Object -First 1).Name
            $promotions[$key] = @{ Type = (Get-PromoteType $canonical); Name = $canonical; Repeats = $items.Count }
        }
    }

    return @($TitleList | ForEach-Object { Convert-TitleInfoSafe -Raw $_ -Known $Known -Promotions $promotions })
}

function Compare-StringList {
    param($Actual, $Expected)
    return (@($Actual) -join "`u{1}") -eq (@($Expected) -join "`u{1}")
}

$script:BlacklistKeys = $script:BlacklistNames | ForEach-Object { Get-EntityKey $_ }
$script:FuzzyGenericWords = @($script:FestivalWords + $script:VenueWords | ForEach-Object { Get-EntityKey $_ })

if ($PSCmdlet.ParameterSetName -eq 'Verify') {
    if (-not (Test-Path -LiteralPath $Fixture)) { throw "Fixture not found: $Fixture" }
    $data = Get-Content -LiteralPath $Fixture -Raw | ConvertFrom-Json
    $known = @{
        Artists   = @($data.known.artists)
        Venues    = @($data.known.venues)
        Festivals = @($data.known.festivals)
    }
    $caseList = @($data.cases)
    $results = Invoke-TitleSplitCorpus -TitleList @($caseList | ForEach-Object { $_.title }) -Known $known -MinRepeats $MinRepeats
    $failures = 0
    for ($i = 0; $i -lt $caseList.Count; $i++) {
        $case = $caseList[$i]
        $actual = $results[$i]
        $problems = @()
        foreach ($prop in $case.expect.PSObject.Properties) {
            $expected = $prop.Value
            switch ($prop.Name) {
                'status' { if ($actual.Status -ne $expected) { $problems += "status: expected '$expected', got '$($actual.Status)'" } }
                'confidence' { if ($actual.Confidence -ne $expected) { $problems += "confidence: expected '$expected', got '$($actual.Confidence)'" } }
                'precision' { if ($actual.Precision -ne $expected) { $problems += "precision: expected '$expected', got '$($actual.Precision)'" } }
                'song' { if ($actual.Song -ne $expected) { $problems += "song: expected '$expected', got '$($actual.Song)'" } }
                'venue' { if ($actual.Venue -ne $expected) { $problems += "venue: expected '$expected', got '$($actual.Venue)'" } }
                'festival' { if ($actual.Festival -ne $expected) { $problems += "festival: expected '$expected', got '$($actual.Festival)'" } }
                'date' { if ($actual.Date -ne $expected) { $problems += "date: expected '$expected', got '$($actual.Date)'" } }
                'needsSong' { if ([bool]$actual.NeedsSong -ne [bool]$expected) { $problems += "needsSong: expected '$expected', got '$($actual.NeedsSong)'" } }
                'artists' {
                    if (-not (Compare-StringList $actual.Artists $expected)) {
                        $problems += "artists: expected [$(@($expected) -join ', ')], got [$(@($actual.Artists) -join ', ')]"
                    }
                }
                'leftovers' {
                    if (-not (Compare-StringList $actual.Leftovers $expected)) {
                        $problems += "leftovers: expected [$(@($expected) -join ', ')], got [$(@($actual.Leftovers) -join ', ')]"
                    }
                }
                'proposed' {
                    if (-not (Compare-StringList $actual.Proposed $expected)) {
                        $problems += "proposed: expected [$(@($expected) -join ', ')], got [$(@($actual.Proposed) -join ', ')]"
                    }
                }
                'notesContain' {
                    foreach ($note in @($expected)) {
                        if (-not ($actual.Notes | Where-Object { $_ -like "*$note*" })) {
                            $problems += "notes: missing '$note' in [$(@($actual.Notes) -join ', ')]"
                        }
                    }
                }
                default { $problems += "unknown expectation key '$($prop.Name)'" }
            }
        }
        if ($problems.Count -gt 0) {
            $failures++
            Write-Host "FAIL $($case.name)" -ForegroundColor Red
            Write-Host "     title: $($case.title)" -ForegroundColor DarkGray
            foreach ($problem in $problems) { Write-Host "     $problem" -ForegroundColor Yellow }
        } else {
            Write-Host "ok   $($case.name)" -ForegroundColor DarkGreen
        }
    }
    Write-Host ''
    if ($failures -gt 0) {
        Write-Host "$failures of $($caseList.Count) fixture cases failed." -ForegroundColor Red
        exit 1
    }
    Write-Host "All $($caseList.Count) fixture cases match PerformanceTitleParser." -ForegroundColor Green
    return
}

$titleList =
    if ($PSCmdlet.ParameterSetName -eq 'File') {
        @(Get-Content -LiteralPath $TitlesFile | Where-Object { $_ -and $_.Trim() })
    } else {
        @($Titles)
    }

$knownEntities = @{
    Artists   = @($Artists)
    Venues    = @($Venues)
    Festivals = @($Festivals)
}

Invoke-TitleSplitCorpus -TitleList $titleList -Known $knownEntities -MinRepeats $MinRepeats |
    Select-Object RawTitle, Status, Confidence, Song, Artists, Venue, Festival, Date, Precision, NeedsSong,
        TitleToApply, Leftovers, Proposed, Notes
