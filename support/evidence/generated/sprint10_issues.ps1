param([ValidateSet('Inspect','Decisions','Execution')][string]$Mode='Inspect')
$ErrorActionPreference='Stop'
$root=(Resolve-Path (Join-Path $PSScriptRoot '../../..')).Path
Set-Location $root
$credential="protocol=https`nhost=github.com`n`n" | git credential fill
$secret=$credential|Where-Object {$_ -like 'password=*'}|Select-Object -First 1
if (!$secret) {throw 'GitHub credential unavailable'}
$headers=@{Authorization=('Bearer '+$secret.Substring(9));Accept='application/vnd.github+json';'X-GitHub-Api-Version'='2022-11-28'}
$base='https://api.github.com/repos/Victorgabrielcruz/SPACE-FIT'
$issues=@()
for($page=1;;$page++){
 $response=Invoke-RestMethod -Uri "$base/issues?state=all&per_page=100&page=$page" -Headers $headers
 $batch=@()
 foreach($entry in $response){$batch+=$entry}
 $issues+=$batch
 if($batch.Count -lt 100){break}
}
$snapshot=Get-Content support/evidence/management/decisions-008-009-backlog-2026-10-27.json -Raw|ConvertFrom-Json
$mapped=@()
foreach($task in $snapshot.tasks){
 $match=@($issues|Where-Object {$_.title.StartsWith("[$($task.id)]")})
 if($match.Count -ne 1 -or $match[0].number -is [array]){throw "Expected one scalar issue for $($task.id)"}
 $issue=$match[0]
 $mapped+=@{id=$task.id;issue=$issue.number;state=$issue.state;url=$issue.html_url}
 if($Mode -eq 'Decisions' -and ($task.id -eq 'TASK-COMPLETION-001' -or $task.blockers -match 'PEND-TECH-008|PEND-TECH-009')){
  $body=$issue.body
  $body=[regex]::Replace($body,'(?ms)\n## Owner reconciliation 2026-10-27.*\z','')
  $body+="`n`n## Owner reconciliation 2026-10-27`n`nPEND-TECH-008/009 DECIDED. [Canonical owner decision](https://github.com/Victorgabrielcruz/SPACE-FIT/blob/chore/decisions-008-009/docs/09-management/decisions/owner-completion-lock-coordination-2026-10-27.md).`n`nCurrent engineering status: $($task.status). Blockers: $($task.blockers)`n`nHistorical pending references above are superseded only for 008/009; remaining predecessors/PENDs and release gates remain. No Sprint assigned by this reconciliation.`n"
  if($task.id -eq 'TASK-COMPLETION-001'){
   $body=[regex]::Replace($body,'(?m)^(Status:\s*\n)([^\n]+)','$1READY')
   $body=[regex]::Replace($body,'(?m)^(Blockers:\s*\n)([^\n]+)','$1Owner 008/009 decided; no blocker to documentary checklist consolidation.')
  }
  $null=Invoke-RestMethod -Method Patch -Uri "$base/issues/$($issue.number)" -Headers $headers -ContentType 'application/json; charset=utf-8' -Body (@{body=$body}|ConvertTo-Json)
 }
}
if($Mode -eq 'Execution'){
 $row=$mapped|Where-Object {$_.id -eq 'TASK-COMPLETION-001'}
 if($row.issue -ne 104){throw 'Unexpected Completion issue mapping'}
 $issue=Invoke-RestMethod -Uri "$base/issues/104" -Headers $headers
 $body=@'
Canonical specification: [TASK-COMPLETION-001](https://github.com/Victorgabrielcruz/SPACE-FIT/blob/feat/sprint-10/docs/09-management/implementation/epics/EPIC-COMPLETION/tasks/TASK-COMPLETION-001-resolve-completion-checklists.md).

Parent Epic: EPIC-COMPLETION. Status: DONE — Sprint 10. Documentary scope only; no Completion runtime delivered.

PEND-TECH-008/009 DECIDED by owner 2026-10-27. [Owner decision](https://github.com/Victorgabrielcruz/SPACE-FIT/blob/feat/sprint-10/docs/09-management/decisions/owner-completion-lock-coordination-2026-10-27.md). [Canonical checklist](https://github.com/Victorgabrielcruz/SPACE-FIT/blob/feat/sprint-10/docs/03-architecture/completion-checklists.md). [AC/DoD evidence](https://github.com/Victorgabrielcruz/SPACE-FIT/blob/feat/sprint-10/support/evidence/architecture/task-completion-001-2026-10-27.md).

4/4 AC and 5/5 DoD documented. Notification predicate is durable recoverable intention, independent of provider delivery; business effects and financial ambiguity checks remain mandatory. Locks follow Order → Return → Payment → Refund → RefundAttempt → Stock, with post-lock revalidation and no external provider under domain locks. Future runtime and other PENDs remain in their existing Tasks.

Release remains NOT READY. SEC-WO-001, SEC-IDENT-001, CONF-011, RISK-ARCH-001 and legal/operational gates preserved. No new Task, provider action, deployment or Phase 18.
'@
 $updated=Invoke-RestMethod -Method Patch -Uri "$base/issues/104" -Headers $headers -ContentType 'application/json; charset=utf-8' -Body (@{body=$body;state='closed';state_reason='completed'}|ConvertTo-Json)
 if ($updated.state -ne 'closed' -or $updated.state_reason -ne 'completed') {throw 'Completion Issue was not closed as completed'}
 $row.state=$updated.state
}
if (@($mapped|ForEach-Object {$_.issue}|Sort-Object -Unique).Count -ne 79) {throw 'Mappings must have 79 distinct Issue numbers'}
$mapped|ConvertTo-Json -Depth 8|Set-Content -Encoding utf8 "support/evidence/management/sprint-10-issues-$($Mode.ToLower()).json"
Write-Output "Verified $($mapped.Count) unique Task/Issue mappings; mode=$Mode; no Issue created."
