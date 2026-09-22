param(
    [ValidateSet('Issues', 'Repair', 'Relations', 'Verify')]
    [string]$Mode = 'Issues'
)

$ErrorActionPreference = 'Stop'
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot '../../..')).Path
Set-Location $repoRoot

$owner = 'Victorgabrielcruz'
$repo = 'SPACE-FIT'
$apiBase = "https://api.github.com/repos/$owner/$repo"
$baselineCommit = '5719deae79f1dca2535495cf772b950eae91dd35'

$credentialInput = "protocol=https`nhost=github.com`n`n"
$credential = $credentialInput | git credential fill
$passwordLine = $credential | Where-Object { $_ -like 'password=*' } | Select-Object -First 1
if (-not $passwordLine) {
    throw 'No GitHub credential was returned by git credential fill.'
}
$token = $passwordLine.Substring('password='.Length)
$headers = @{
    Accept = 'application/vnd.github+json'
    Authorization = "Bearer $token"
    'X-GitHub-Api-Version' = '2026-03-10'
}

function Invoke-GitHubGet {
    param([Parameter(Mandatory)][string]$Uri)
    Invoke-RestMethod -Method Get -Uri $Uri -Headers $headers
}

function Invoke-GitHubWrite {
    param(
        [Parameter(Mandatory)][ValidateSet('Post', 'Patch')][string]$Method,
        [Parameter(Mandatory)][string]$Uri,
        [Parameter(Mandatory)][hashtable]$Body
    )
    $json = $Body | ConvertTo-Json -Depth 12 -Compress
    Invoke-RestMethod -Method $Method -Uri $Uri -Headers $headers -Body $json -ContentType 'application/json; charset=utf-8'
}

function Get-AllIssues {
    $all = @()
    for ($page = 1; ; $page++) {
        $response = Invoke-GitHubGet "$apiBase/issues?state=all&per_page=100&page=$page"
        $batch = @()
        foreach ($entry in $response) { $batch += $entry }
        # Pull requests are harmless here: downstream maps only accept canonical
        # `[EPIC-*]` and `[TASK-*]` title prefixes.
        $all += $batch
        if ($batch.Count -lt 100) { break }
    }
    $all
}

function Get-Section {
    param(
        [Parameter(Mandatory)][string]$Content,
        [Parameter(Mandatory)][string]$Heading
    )
    $escaped = [regex]::Escape($Heading)
    $match = [regex]::Match($Content, "(?ms)^## $escaped\s+(.*?)(?=^## |\z)")
    if ($match.Success) { return $match.Groups[1].Value.Trim() }
    ''
}

function Compact-Text {
    param([string]$Value, [int]$Limit = 900)
    if (-not $Value) { return 'None recorded.' }
    $compact = ($Value -replace '\r?\n+', ' ' -replace '\s+', ' ').Trim()
    if ($compact.Length -gt $Limit) { return $compact.Substring(0, $Limit - 1) + '…' }
    $compact
}

function Get-CanonicalId {
    param([Parameter(Mandatory)][string]$Content)
    $match = [regex]::Match($Content, '(?m)^#\s+((?:TASK|EPIC)-[A-Z0-9-]+)')
    if (-not $match.Success) { throw 'Canonical ID not found in H1.' }
    $match.Groups[1].Value
}

function Get-CanonicalTitle {
    param(
        [Parameter(Mandatory)][string]$Content,
        [Parameter(Mandatory)][string]$Id
    )
    $h1 = [regex]::Match($Content, '(?m)^#\s+(.+)$').Groups[1].Value.Trim()
    if ($h1.StartsWith($Id)) {
        $title = $h1.Substring($Id.Length).Trim()
        return $title.TrimStart([char[]]@([char]0x2014, [char]0x002D, [char]0x0020)).Trim()
    }
    $h1
}

function Get-ExistingById {
    param([object[]]$Issues)
    $map = @{}
    foreach ($issue in $Issues) {
        $match = [regex]::Match($issue.title, '^\[((?:TASK|EPIC)-[A-Z0-9-]+)\]')
        if (-not $match.Success) { continue }
        $id = $match.Groups[1].Value
        if ($map.ContainsKey($id)) { throw "Duplicate remote Issue ID prefix detected: $id" }
        $map[$id] = $issue
    }
    $map
}

function Assert-ReusableIssue {
    param(
        [Parameter(Mandatory)]$Issue,
        [Parameter(Mandatory)][string]$Id,
        [Parameter(Mandatory)][string]$CanonicalPath
    )
    if (-not $Issue.body -or -not $Issue.body.Contains($CanonicalPath)) {
        throw "Remote Issue for $Id does not reference expected canonical path: #$($Issue.number)"
    }
}

function Get-TaskIndexRows {
    $indexPath = 'docs/09-management/implementation/task-index.md'
    $rows = @{}
    foreach ($line in Get-Content -LiteralPath $indexPath -Encoding UTF8) {
        if ($line -notmatch '^\| \[TASK-') { continue }
        $cells = $line -split '\|'
        $id = [regex]::Match($cells[1], 'TASK-[A-Z0-9-]+').Value
        $rows[$id] = @{
            Dependencies = $cells[6].Trim()
            Blockers = $cells[7].Trim()
            ReleaseImpact = $cells[8].Trim()
        }
    }
    $rows
}

function Get-CanonicalInventory {
    $epics = @()
    foreach ($file in Get-ChildItem 'docs/09-management/implementation/epics' -Recurse -Filter 'overview.md' | Sort-Object FullName) {
        $content = Get-Content -LiteralPath $file.FullName -Raw -Encoding UTF8
        $id = Get-CanonicalId $content
        $relativePath = $file.FullName.Substring($repoRoot.Length + 1).Replace('\', '/')
        $epics += [pscustomobject]@{
            Id = $id
            Title = Get-CanonicalTitle $content $id
            Path = $relativePath
            Content = $content
        }
    }

    $indexRows = Get-TaskIndexRows
    $tasks = @()
    foreach ($file in Get-ChildItem 'docs/09-management/implementation/epics' -Recurse -Filter 'TASK-*.md' | Sort-Object FullName) {
        $content = Get-Content -LiteralPath $file.FullName -Raw -Encoding UTF8
        $id = Get-CanonicalId $content
        $parentEpic = [regex]::Match((Get-Section $content 'Parent Epic'), 'EPIC-[A-Z0-9-]+').Value
        $status = (Get-Section $content 'Status').Trim(' ', '`')
        $priority = (Get-Section $content 'Priority').Trim(' ', '`')
        $relativePath = $file.FullName.Substring($repoRoot.Length + 1).Replace('\', '/')
        if (-not $indexRows.ContainsKey($id)) { throw "Task missing from task-index: $id" }
        $tasks += [pscustomobject]@{
            Id = $id
            Title = Get-CanonicalTitle $content $id
            Path = $relativePath
            ParentEpic = $parentEpic
            Status = $status
            Priority = $priority
            Dependencies = Compact-Text (Get-Section $content 'Dependencies')
            Blockers = Compact-Text (Get-Section $content 'Blocking Conditions')
            ReleaseImpact = $indexRows[$id].ReleaseImpact
            Security = Compact-Text (Get-Section $content 'Security Considerations')
            Content = $content
            IndexDependencies = $indexRows[$id].Dependencies
        }
    }
    [pscustomobject]@{ Epics = $epics; Tasks = $tasks }
}

function New-EpicBody {
    param($Epic)
    $url = "https://github.com/$owner/$repo/blob/$baselineCommit/$($Epic.Path)"
    @"
Canonical overview:
- $($Epic.Path)
- $url

Type:
EPIC

Execution note:
The local Epic Markdown is the canonical specification for objective, scope, dependencies, gates, risks and completion criteria. This Issue is an operational tracker and parent for canonical Task Issues.
"@
}

function New-TaskBody {
    param($Task)
    $url = "https://github.com/$owner/$repo/blob/$baselineCommit/$($Task.Path)"
    @"
Canonical specification:
- $($Task.Path)
- $url

Parent Epic:
$($Task.ParentEpic)

Status:
$($Task.Status)

Priority:
$($Task.Priority)

Dependencies:
$($Task.Dependencies)

Blockers:
$($Task.Blockers)

Release impact:
$($Task.ReleaseImpact)

Security relevance:
$($Task.Security)

Execution note:
The local TASK Markdown is the canonical specification for scope, acceptance criteria, Definition of Done and required evidence.
"@
}

function Ensure-Labels {
    $wanted = @(
        @{ name = 'security-critical'; color = 'B60205'; description = 'Security-critical work traced to canonical security gates.' },
        @{ name = 'release-gate'; color = 'D93F0B'; description = 'Work that produces or protects explicit release-gate evidence.' },
        @{ name = 'external-dependency'; color = '5319E7'; description = 'Work with an explicit external dependency in the canonical Task.' }
    )
    $existing = @{}
    foreach ($label in @(Invoke-GitHubGet "$apiBase/labels?per_page=100")) { $existing[$label.name] = $label }
    foreach ($label in $wanted) {
        if ($existing.ContainsKey($label.name)) {
            Write-Output "REUSED LABEL $($label.name)"
            continue
        }
        $null = Invoke-GitHubWrite Post "$apiBase/labels" $label
        Write-Output "CREATED LABEL $($label.name)"
    }
}

function Publish-Issues {
    $inventory = Get-CanonicalInventory
    if ($inventory.Epics.Count -ne 15 -or $inventory.Tasks.Count -ne 74) {
        throw "Invalid canonical inventory: $($inventory.Epics.Count) Epics / $($inventory.Tasks.Count) Tasks"
    }
    Ensure-Labels
    $existingMap = Get-ExistingById @(Get-AllIssues)
    $issueMap = @{}

    foreach ($epic in $inventory.Epics) {
        if ($existingMap.ContainsKey($epic.Id)) {
            Assert-ReusableIssue $existingMap[$epic.Id] $epic.Id $epic.Path
            $issueMap[$epic.Id] = $existingMap[$epic.Id]
            Write-Output "REUSED $($epic.Id) #$($existingMap[$epic.Id].number)"
            continue
        }
        $body = @{ title = "[$($epic.Id)] $($epic.Title)"; body = (New-EpicBody $epic) }
        $created = Invoke-GitHubWrite Post "$apiBase/issues" $body
        $issueMap[$epic.Id] = $created
        Write-Output "CREATED $($epic.Id) #$($created.number)"
        Start-Sleep -Milliseconds 900
    }

    foreach ($task in $inventory.Tasks) {
        if (-not $issueMap.ContainsKey($task.ParentEpic)) { throw "Missing remote parent Epic for $($task.Id)" }
        if ($existingMap.ContainsKey($task.Id)) {
            Assert-ReusableIssue $existingMap[$task.Id] $task.Id $task.Path
            $issueMap[$task.Id] = $existingMap[$task.Id]
            Write-Output "REUSED $($task.Id) #$($existingMap[$task.Id].number)"
            continue
        }
        $labels = @()
        if ($task.Content -match 'SEC-WO-001|SEC-IDENT-001' -or $task.ParentEpic -eq 'EPIC-SECURITY-VALIDATION') {
            $labels += 'security-critical'
        }
        if ($task.ReleaseImpact -match '(?i)gate|all release evidence') { $labels += 'release-gate' }
        if ($task.IndexDependencies -match '(?i)EXTERNAL') { $labels += 'external-dependency' }
        $body = @{
            title = "[$($task.Id)] $($task.Title)"
            body = New-TaskBody $task
            labels = $labels
            parent_issue_id = [long]$issueMap[$task.ParentEpic].id
        }
        $created = Invoke-GitHubWrite Post "$apiBase/issues" $body
        $issueMap[$task.Id] = $created
        Write-Output "CREATED $($task.Id) #$($created.number)"
        Start-Sleep -Milliseconds 900
    }
    Write-Output "ISSUE_PUBLICATION_COMPLETE Epics=$($inventory.Epics.Count) Tasks=$($inventory.Tasks.Count)"
}

function Repair-Issues {
    $inventory = Get-CanonicalInventory
    $issues = @(Get-AllIssues)
    $remote = Get-ExistingById $issues
    Write-Output "REMOTE_ID_MAP Count=$($remote.Count) Keys=$(@($remote.Keys | Sort-Object) -join ',')"
    foreach ($item in @($inventory.Epics + $inventory.Tasks)) {
        if (-not $remote.ContainsKey($item.Id)) { throw "Missing remote Issue for $($item.Id)" }
    }

    $updated = 0
    foreach ($epic in $inventory.Epics) {
        $expectedTitle = "[$($epic.Id)] $($epic.Title)"
        $expectedBody = New-EpicBody $epic
        $current = $remote[$epic.Id]
        if ($current.title -ne $expectedTitle -or $current.body.Trim() -ne $expectedBody.Trim()) {
            $null = Invoke-GitHubWrite Patch "$apiBase/issues/$($current.number)" @{ title = $expectedTitle; body = $expectedBody }
            $updated++
            Write-Output "REPAIRED $($epic.Id) #$($current.number)"
            Start-Sleep -Milliseconds 350
        } else {
            Write-Output "VALID $($epic.Id) #$($current.number)"
        }
    }

    foreach ($task in $inventory.Tasks) {
        $expectedTitle = "[$($task.Id)] $($task.Title)"
        $expectedBody = New-TaskBody $task
        $expectedLabels = @()
        if ($task.Content -match 'SEC-WO-001|SEC-IDENT-001' -or $task.ParentEpic -eq 'EPIC-SECURITY-VALIDATION') {
            $expectedLabels += 'security-critical'
        }
        if ($task.ReleaseImpact -match '(?i)gate|all release evidence') { $expectedLabels += 'release-gate' }
        if ($task.IndexDependencies -match '(?i)EXTERNAL') { $expectedLabels += 'external-dependency' }
        $current = $remote[$task.Id]
        $currentLabels = @($current.labels.name | Sort-Object)
        $labelsDiffer = (@($expectedLabels | Sort-Object) -join '|') -ne ($currentLabels -join '|')
        if ($current.title -ne $expectedTitle -or $current.body.Trim() -ne $expectedBody.Trim() -or $labelsDiffer) {
            $null = Invoke-GitHubWrite Patch "$apiBase/issues/$($current.number)" @{ title = $expectedTitle; body = $expectedBody; labels = $expectedLabels }
            $updated++
            Write-Output "REPAIRED $($task.Id) #$($current.number)"
            Start-Sleep -Milliseconds 350
        } else {
            Write-Output "VALID $($task.Id) #$($current.number)"
        }
    }
    Write-Output "ISSUE_REPAIR_COMPLETE Updated=$updated Total=89"
}

function Get-HardEdges {
    param([object[]]$Tasks)
    $known = @{}
    foreach ($task in $Tasks) { $known[$task.Id] = $true }
    $edges = @()
    foreach ($task in $Tasks) {
        $dependencyText = Get-Section $task.Content 'Dependencies'
        foreach ($segment in ($dependencyText -split ';')) {
            if ($segment -notmatch '(?i)^\s*HARD(?:\s+EPIC|/DECISION)?\s*:') { continue }
            $pattern = '(?<![A-Z-])(?:TASK-)?(?<family>[A-Z]+(?:-[A-Z]+)*)-(?<first>\d{3})(?<tail>(?:(?:/|\.\.|-)\d{3})*)'
            foreach ($match in [regex]::Matches($segment, $pattern)) {
                $family = $match.Groups['family'].Value
                $first = [int]$match.Groups['first'].Value
                $numbers = @($first)
                $tail = $match.Groups['tail'].Value
                if ($tail) {
                    foreach ($numberMatch in [regex]::Matches($tail, '\d{3}')) {
                        $value = [int]$numberMatch.Value
                        if ($tail.StartsWith('..') -or $tail.StartsWith('-')) {
                            $numbers = @($first..$value)
                            break
                        }
                        $numbers += $value
                    }
                }
                foreach ($number in ($numbers | Select-Object -Unique)) {
                    $target = 'TASK-{0}-{1:d3}' -f $family, $number
                    if ($known.ContainsKey($target) -and $target -ne $task.Id) {
                        $edges += [pscustomobject]@{ Source = $task.Id; Target = $target }
                    }
                }
            }
        }
    }
    $suppress = @(
        'TASK-RETURN-005|TASK-EXCHANGE-001',
        'TASK-NOTIFICATION-003|TASK-PASSWORD-RECOVERY-006',
        'TASK-RETURN-005|TASK-STOCK-COMPENSATION-003'
    )
    @($edges | Sort-Object Source, Target -Unique | Where-Object { $suppress -notcontains ($_.Source + '|' + $_.Target) })
}

function Publish-Relations {
    $inventory = Get-CanonicalInventory
    $issues = @(Get-AllIssues)
    $remote = Get-ExistingById $issues
    foreach ($item in @($inventory.Epics + $inventory.Tasks)) {
        if (-not $remote.ContainsKey($item.Id)) { throw "Missing remote Issue for $($item.Id)" }
    }
    $edges = @(Get-HardEdges $inventory.Tasks)
    if ($edges.Count -ne 135) { throw "Expected 135 acyclic hard edges, got $($edges.Count)" }
    $createdCount = 0
    $reusedCount = 0
    foreach ($edge in $edges) {
        $source = $remote[$edge.Source]
        $target = $remote[$edge.Target]
        $existing = @(Invoke-GitHubGet "$apiBase/issues/$($source.number)/dependencies/blocked_by?per_page=100")
        if ($existing.id -contains $target.id) {
            $reusedCount++
            Write-Output "REUSED DEP $($edge.Source) <- $($edge.Target)"
            continue
        }
        $null = Invoke-GitHubWrite Post "$apiBase/issues/$($source.number)/dependencies/blocked_by" @{ issue_id = [long]$target.id }
        $createdCount++
        Write-Output "CREATED DEP $($edge.Source) <- $($edge.Target)"
        Start-Sleep -Milliseconds 450
    }
    Write-Output "RELATION_PUBLICATION_COMPLETE Total=$($edges.Count) Created=$createdCount Reused=$reusedCount"
}

function Verify-Publication {
    $inventory = Get-CanonicalInventory
    $issues = @(Get-AllIssues)
    $remote = Get-ExistingById $issues
    $missing = @()
    $contentErrors = @()
    $labelErrors = @()
    foreach ($epic in $inventory.Epics) {
        if (-not $remote.ContainsKey($epic.Id)) { $missing += $epic.Id; continue }
        $issue = $remote[$epic.Id]
        $expectedTitle = "[$($epic.Id)] $($epic.Title)"
        $expectedBody = New-EpicBody $epic
        if ($issue.title -ne $expectedTitle -or $issue.body.Trim() -ne $expectedBody.Trim() -or $issue.state -ne 'open') {
            $contentErrors += $epic.Id
        }
        if (@($issue.labels).Count -ne 0) { $labelErrors += $epic.Id }
    }
    foreach ($task in $inventory.Tasks) {
        if (-not $remote.ContainsKey($task.Id)) { $missing += $task.Id; continue }
        $issue = $remote[$task.Id]
        $expectedTitle = "[$($task.Id)] $($task.Title)"
        $expectedBody = New-TaskBody $task
        if ($issue.title -ne $expectedTitle -or $issue.body.Trim() -ne $expectedBody.Trim() -or $issue.state -ne 'open') {
            $contentErrors += $task.Id
        }
        $expectedLabels = @()
        if ($task.Content -match 'SEC-WO-001|SEC-IDENT-001' -or $task.ParentEpic -eq 'EPIC-SECURITY-VALIDATION') {
            $expectedLabels += 'security-critical'
        }
        if ($task.ReleaseImpact -match '(?i)gate|all release evidence') { $expectedLabels += 'release-gate' }
        if ($task.IndexDependencies -match '(?i)EXTERNAL') { $expectedLabels += 'external-dependency' }
        $actualLabels = @($issue.labels.name | Sort-Object)
        if ((@($expectedLabels | Sort-Object) -join '|') -ne ($actualLabels -join '|')) {
            $labelErrors += $task.Id
        }
    }

    $nativeSubIssues = 0
    $subIssueErrors = @()
    foreach ($epic in $inventory.Epics) {
        if (-not $remote.ContainsKey($epic.Id)) { continue }
        $expectedIds = @($inventory.Tasks | Where-Object ParentEpic -eq $epic.Id | ForEach-Object { $_.Id } | Sort-Object)
        # Do not wrap the function call in @(...): Invoke-RestMethod returns an
        # Object[] as one pipeline object here, and @() would create a nested
        # array that hides all but the first title during property projection.
        $children = Invoke-GitHubGet "$apiBase/issues/$($remote[$epic.Id].number)/sub_issues?per_page=100"
        $actualIds = @($children | ForEach-Object {
            [regex]::Match($_.title, '^\[((?:TASK)-[A-Z0-9-]+)\]').Groups[1].Value
        } | Where-Object { $_ } | Sort-Object)
        $nativeSubIssues += $actualIds.Count
        if (($expectedIds -join '|') -ne ($actualIds -join '|')) { $subIssueErrors += $epic.Id }
    }

    $expectedEdges = @(Get-HardEdges $inventory.Tasks)
    $expectedBySource = @{}
    foreach ($edge in $expectedEdges) {
        if (-not $expectedBySource.ContainsKey($edge.Source)) { $expectedBySource[$edge.Source] = @() }
        $expectedBySource[$edge.Source] += $edge.Target
    }
    $idByRemoteId = @{}
    foreach ($task in $inventory.Tasks) {
        if ($remote.ContainsKey($task.Id)) { $idByRemoteId[[string]$remote[$task.Id].id] = $task.Id }
    }
    $nativeHardEdges = 0
    $dependencyErrors = @()
    foreach ($task in $inventory.Tasks) {
        if (-not $remote.ContainsKey($task.Id)) { continue }
        $blockedBy = Invoke-GitHubGet "$apiBase/issues/$($remote[$task.Id].number)/dependencies/blocked_by?per_page=100"
        $actualIds = @($blockedBy | ForEach-Object {
            $key = [string]$_.id
            if ($idByRemoteId.ContainsKey($key)) { $idByRemoteId[$key] }
        } | Where-Object { $_ } | Sort-Object)
        $expectedIds = if ($expectedBySource.ContainsKey($task.Id)) { @($expectedBySource[$task.Id] | Sort-Object) } else { @() }
        $nativeHardEdges += $actualIds.Count
        if (($expectedIds -join '|') -ne ($actualIds -join '|')) { $dependencyErrors += $task.Id }
    }

    $labelCounts = @{}
    foreach ($name in @('security-critical', 'release-gate', 'external-dependency')) {
        $labelCounts[$name] = @($issues | Where-Object { $_.labels.name -contains $name }).Count
    }
    Write-Output "VERIFY Epics=$(@($inventory.Epics | Where-Object { $remote.ContainsKey($_.Id) }).Count)/15 Tasks=$(@($inventory.Tasks | Where-Object { $remote.ContainsKey($_.Id) }).Count)/74 Missing=$($missing.Count) ContentErrors=$($contentErrors.Count) LabelErrors=$($labelErrors.Count)"
    Write-Output "LABEL_COUNTS security-critical=$($labelCounts['security-critical']) release-gate=$($labelCounts['release-gate']) external-dependency=$($labelCounts['external-dependency'])"
    Write-Output "RELATION_COUNTS SubIssues=$nativeSubIssues/74 HardDependencies=$nativeHardEdges/135 SubIssueErrors=$($subIssueErrors.Count) DependencyErrors=$($dependencyErrors.Count)"
    $labelsValid = $labelCounts['security-critical'] -eq 46 -and $labelCounts['release-gate'] -eq 11 -and $labelCounts['external-dependency'] -eq 11
    if ($missing.Count -or $contentErrors.Count -or $labelErrors.Count -or $subIssueErrors.Count -or $dependencyErrors.Count -or -not $labelsValid -or $nativeSubIssues -ne 74 -or $nativeHardEdges -ne 135) {
        throw "Publication verification failed. Missing=$($missing -join ',') ContentErrors=$($contentErrors -join ',') LabelErrors=$($labelErrors -join ',') SubIssueErrors=$($subIssueErrors -join ',') DependencyErrors=$($dependencyErrors -join ',')"
    }
    Write-Output 'PUBLICATION_VERIFICATION_COMPLETE'
}

switch ($Mode) {
    'Issues' { Publish-Issues }
    'Repair' { Repair-Issues }
    'Relations' { Publish-Relations }
    'Verify' { Verify-Publication }
}
