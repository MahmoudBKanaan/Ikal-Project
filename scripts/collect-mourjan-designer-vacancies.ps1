[CmdletBinding()]
param(
    [ValidateRange(1, 365)]
    [int]$Days = 30,

    [ValidateRange(1, 200)]
    [int]$MaxPages = 50,

    [ValidateRange(0, 10000)]
    [int]$RequestDelayMs = 250,

    [string]$OutputPath = (Join-Path ([Environment]::GetFolderPath('Desktop')) 'Mourjan_Designer_Vacancies_Last30Days.json')
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$BaseUri = [Uri]'https://www.mourjan.com'
$ListingUri = 'https://www.mourjan.com/sa/designer/vacancies/'
$Cutoff = (Get-Date).AddDays(-$Days)
$UserAgent = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131 Safari/537.36'

# Longer/more-specific names must come before shorter regional names.
$SaudiCityNames = @(
    'المدينة المنورة', 'مكة المكرمة', 'خميس مشيط', 'حفر الباطن', 'ينبع البحر',
    'وادي الدواسر', 'رأس تنورة', 'مدينة الملك عبدالله الاقتصادية', 'الجبيل الصناعية',
    'الرياض', 'جدة', 'مكة', 'المدينة', 'الدمام', 'الخبر', 'الظهران', 'الجبيل',
    'الأحساء', 'الاحساء', 'الهفوف', 'المبرز', 'القطيف', 'الخفجي', 'بقيق',
    'القصيم', 'بريدة', 'عنيزة', 'الرس', 'البكيرية', 'المذنب',
    'أبها', 'ابها', 'النماص', 'محايل عسير', 'بيشة', 'تثليث', 'جازان', 'صبيا',
    'حائل', 'تبوك', 'العلا', 'ينبع', 'الطائف', 'الباحة', 'بلجرشي', 'نجران',
    'سكاكا', 'عرعر', 'القريات', 'الخرج', 'المجمعة', 'الدوادمي', 'الزلفي',
    'شقراء', 'عفيف', 'القويعية', 'رابغ', 'القنفذة', 'الليث', 'العرضيات'
)

function Invoke-MourjanRequest {
    param(
        [Parameter(Mandatory)]
        [string]$Uri,

        [int]$Attempts = 3
    )

    for ($attempt = 1; $attempt -le $Attempts; $attempt++) {
        try {
            $response = Invoke-WebRequest -UseBasicParsing -Uri $Uri -UserAgent $UserAgent -TimeoutSec 30
            if ($RequestDelayMs -gt 0) {
                Start-Sleep -Milliseconds $RequestDelayMs
            }
            return $response
        }
        catch {
            if ($attempt -eq $Attempts) {
                throw
            }
            Start-Sleep -Seconds ([Math]::Min(5, $attempt * 2))
        }
    }
}

function ConvertFrom-HtmlFragment {
    param([AllowEmptyString()][string]$Html)

    if ([string]::IsNullOrWhiteSpace($Html)) {
        return ''
    }

    $withoutTags = [regex]::Replace($Html, '<[^>]+>', ' ')
    $decoded = [System.Net.WebUtility]::HtmlDecode($withoutTags)
    return ([regex]::Replace($decoded, '\s+', ' ')).Trim()
}

function Get-AbsoluteMourjanUri {
    param([Parameter(Mandatory)][string]$Href)

    if ($Href -match '^https?://') {
        return $Href
    }
    return ([Uri]::new($BaseUri, $Href)).AbsoluteUri
}

function ConvertTo-SaudiPhoneNumber {
    param([Parameter(Mandatory)][string]$Value)

    $digits = $Value -replace '\D', ''

    if ($digits -match '^00966(\d{9})$') {
        return "+966$($Matches[1])"
    }
    if ($digits -match '^966(\d{9})$') {
        return "+966$($Matches[1])"
    }
    if ($digits -match '^0(5\d{8})$') {
        return "+966$($Matches[1])"
    }
    if ($digits -match '^(5\d{8})$') {
        return "+966$digits"
    }

    return $null
}

function Get-PhoneNumbers {
    param([Parameter(Mandatory)][string]$Html)

    $rawNumbers = [System.Collections.Generic.List[string]]::new()

    foreach ($match in [regex]::Matches($Html, 'wa\.me/(?:\+|%2B)?(\d+)', 'IgnoreCase')) {
        $rawNumbers.Add($match.Groups[1].Value)
    }
    foreach ($match in [regex]::Matches($Html, 'href\s*=\s*["'']?tel:([+\d\s()-]+)', 'IgnoreCase')) {
        $rawNumbers.Add($match.Groups[1].Value)
    }

    return @(
        $rawNumbers |
            ForEach-Object { ConvertTo-SaudiPhoneNumber $_ } |
            Where-Object { $_ } |
            Sort-Object -Unique
    )
}

function Get-PublishedAt {
    param([Parameter(Mandatory)][string]$Html)

    $patterns = @(
        'نشر في(?:&nbsp;|\s)*</span>\s*<span[^>]*class=["'']?en["'']?[^>]*>([^<]+)',
        '<span[^>]*class=["'']?en["'']?[^>]*>(\d{1,2}\.\d{1,2}\.\d{4}\s+\d{1,2}:\d{2}:\d{2})</span>'
    )

    foreach ($pattern in $patterns) {
        $match = [regex]::Match($Html, $pattern, 'IgnoreCase')
        if (-not $match.Success) {
            continue
        }

        $value = [System.Net.WebUtility]::HtmlDecode($match.Groups[1].Value).Trim()
        $formats = @('dd.MM.yyyy HH:mm:ss', 'd.M.yyyy H:mm:ss')
        foreach ($format in $formats) {
            try {
                return [DateTime]::ParseExact(
                    $value,
                    $format,
                    [Globalization.CultureInfo]::InvariantCulture,
                    [Globalization.DateTimeStyles]::AssumeLocal
                )
            }
            catch [FormatException] {
                # Try the next accepted Mourjan timestamp format.
            }
        }
    }

    return $null
}

function Get-AdText {
    param([Parameter(Mandatory)][string]$Html)

    $match = [regex]::Match($Html, '<p\s+class=["'']?ar["'']?[^>]*>(.*?)</p>', 'IgnoreCase, Singleline')
    if ($match.Success) {
        return ConvertFrom-HtmlFragment $match.Groups[1].Value
    }

    $description = [regex]::Match($Html, '<meta\s+name=["'']description["'']\s+content=["'']([^"'']*)', 'IgnoreCase')
    if ($description.Success) {
        return ConvertFrom-HtmlFragment $description.Groups[1].Value
    }

    return ''
}

function Get-ListingCity {
    param([Parameter(Mandatory)][string]$Html)

    $match = [regex]::Match($Html, '<p\s+class=["'']?info["'']?[^>]*>.*?\sفي\s(.+?)\sالسعودية</p>', 'IgnoreCase, Singleline')
    if ($match.Success) {
        return ConvertFrom-HtmlFragment $match.Groups[1].Value
    }
    return $null
}

function Get-JobCity {
    param(
        [Parameter(Mandatory)][string]$AdText,
        [AllowNull()][string]$FallbackCity
    )

    if (-not [string]::IsNullOrWhiteSpace($AdText)) {
        # Prefer a city close to an explicit work-location phrase.
        $locationPattern = '(?:مكان\s+العمل|مقر\s+العمل|الموقع|للعمل\s+في|العمل\s+في|في\s+مدينة)\s*[:\-–—]?\s*(.{0,90})'
        foreach ($locationMatch in [regex]::Matches($AdText, $locationPattern, 'IgnoreCase')) {
            $segment = $locationMatch.Groups[1].Value
            foreach ($city in $SaudiCityNames) {
                if ($segment.IndexOf($city, [StringComparison]::OrdinalIgnoreCase) -ge 0) {
                    return $city
                }
            }
        }

        foreach ($city in $SaudiCityNames) {
            if ($AdText.IndexOf($city, [StringComparison]::OrdinalIgnoreCase) -ge 0) {
                return $city
            }
        }
    }

    return $FallbackCity
}

function Get-DetailLinksFromListing {
    param([Parameter(Mandatory)][string]$Html)

    return @(
        [regex]::Matches($Html, 'href\s*=\s*["'']?([^\s>"'']+/designer/vacancies/\d+/?)', 'IgnoreCase') |
            ForEach-Object { Get-AbsoluteMourjanUri $_.Groups[1].Value } |
            Where-Object { $_ -match '^https://www\.mourjan\.com/sa/' } |
            Sort-Object -Unique
    )
}

$detailLinks = [System.Collections.Generic.HashSet[string]]::new([StringComparer]::OrdinalIgnoreCase)
$emptyPageCount = 0

Write-Host "Collecting listing URLs from $ListingUri"
for ($page = 1; $page -le $MaxPages; $page++) {
    $pageUri = if ($page -eq 1) { $ListingUri } else { "$ListingUri$page/" }
    Write-Host "Listing page ${page}: $pageUri"

    try {
        $listingResponse = Invoke-MourjanRequest -Uri $pageUri
    }
    catch {
        $statusCode = $null
        if ($_.Exception.Response) {
            $statusCode = [int]$_.Exception.Response.StatusCode
        }
        if ($statusCode -in 404, 410) {
            break
        }
        throw
    }

    $pageLinks = @(Get-DetailLinksFromListing $listingResponse.Content)
    if ($pageLinks.Count -eq 0) {
        $emptyPageCount++
        if ($emptyPageCount -ge 2) {
            break
        }
        continue
    }

    $emptyPageCount = 0
    foreach ($link in $pageLinks) {
        $null = $detailLinks.Add($link)
    }
}

Write-Host "Found $($detailLinks.Count) unique advertisement URLs. Checking publication dates and contacts..."

$results = [System.Collections.Generic.List[object]]::new()
$processed = 0

foreach ($detailUri in $detailLinks) {
    $processed++
    Write-Progress -Activity 'Reading Mourjan vacancies' -Status "$processed of $($detailLinks.Count)" -PercentComplete (($processed / [Math]::Max(1, $detailLinks.Count)) * 100)

    try {
        $detailResponse = Invoke-MourjanRequest -Uri $detailUri
    }
    catch {
        Write-Warning "Skipped unavailable advertisement: $detailUri ($($_.Exception.Message))"
        continue
    }

    $publishedAt = Get-PublishedAt $detailResponse.Content
    if (-not $publishedAt -or $publishedAt -lt $Cutoff) {
        continue
    }

    $phoneNumbers = @(Get-PhoneNumbers $detailResponse.Content)
    if ($phoneNumbers.Count -eq 0) {
        continue
    }

    $adText = Get-AdText $detailResponse.Content
    $listingCity = Get-ListingCity $detailResponse.Content
    $jobCity = Get-JobCity -AdText $adText -FallbackCity $listingCity
    $adIdMatch = [regex]::Match($detailUri, '/(\d+)/?$')

    $results.Add([pscustomobject][ordered]@{
        advertisement_id = if ($adIdMatch.Success) { $adIdMatch.Groups[1].Value } else { $null }
        published_at    = $publishedAt.ToString('yyyy-MM-ddTHH:mm:ss')
        city            = $jobCity
        listing_city    = $listingCity
        phone_numbers   = $phoneNumbers
        advertisement_url = $detailUri
    })
}

Write-Progress -Activity 'Reading Mourjan vacancies' -Completed

$sortedResults = @(
    $results |
        Sort-Object -Property @{ Expression = { [DateTime]$_.published_at }; Descending = $true }, advertisement_id -Unique
)

$outputDirectory = Split-Path -Parent $OutputPath
if (-not [string]::IsNullOrWhiteSpace($outputDirectory) -and -not (Test-Path -LiteralPath $outputDirectory)) {
    $null = New-Item -ItemType Directory -Path $outputDirectory -Force
}

$document = [pscustomobject][ordered]@{
    source_url       = $ListingUri
    generated_at     = (Get-Date).ToString('yyyy-MM-ddTHH:mm:ssK')
    cutoff_date      = $Cutoff.ToString('yyyy-MM-ddTHH:mm:ssK')
    days_included    = $Days
    vacancy_count    = $sortedResults.Count
    vacancies        = $sortedResults
}

$json = $document | ConvertTo-Json -Depth 8
[System.IO.File]::WriteAllText($OutputPath, $json, [System.Text.UTF8Encoding]::new($false))

Write-Host ''
Write-Host "Saved $($sortedResults.Count) vacancies with phone numbers to:"
Write-Host $OutputPath
