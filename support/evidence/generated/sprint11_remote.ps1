param([ValidateSet('Inspect','Active','Done')][string]$Mode='Inspect')
$ErrorActionPreference='Stop'
$root=(Resolve-Path (Join-Path $PSScriptRoot '../../..')).Path
Set-Location $root
$credential="protocol=https`nhost=github.com`n`n" | git credential fill
$secret=$credential|Where-Object {$_ -like 'password=*'}|Select-Object -First 1
if (!$secret) {throw 'GitHub credential unavailable'}
$headers=@{Authorization=('Bearer '+$secret.Substring(9));Accept='application/vnd.github+json'}
$base='https://api.github.com/repos/Victorgabrielcruz/SPACE-FIT'
$issues=@()
for($page=1;;$page++){
 $response=Invoke-RestMethod -Uri "$base/issues?state=all&per_page=100&page=$page" -Headers $headers
 $batch=@();foreach($entry in $response){$batch+=$entry}
 $issues+=$batch
 if($batch.Count -lt 100){break}
}
$baseline=Get-Content support/evidence/management/pending-backlog-2026-10-27.json -Raw|ConvertFrom-Json
$mapped=@()
foreach($task in $baseline.tasks){
 $match=@($issues|Where-Object {$_.title.StartsWith("[$($task.id)]")})
 if($match.Count -ne 1){throw "Expected one Issue for $($task.id)"}
 $issue=$match[0]
 $response=Invoke-RestMethod -Uri "$base/issues/$($issue.number)/dependencies/blocked_by?per_page=100" -Headers $headers
 $deps=@();foreach($entry in $response){$deps+=$entry}
 $mapped+=@{id=$task.id;issue=$issue.number;state=$issue.state;stateReason=$issue.state_reason;body=$issue.body;dependencies=@($deps|ForEach-Object {$_.number});url=$issue.html_url}
}
if($Mode -ne 'Inspect'){
 $task=$baseline.tasks|Where-Object {$_.id -eq 'TASK-OPERATIONS-READINESS-001'}
 $status=if($Mode -eq 'Done'){'DONE'}else{'IN_PROGRESS'}
 $body="Canonical specification: https://github.com/Victorgabrielcruz/SPACE-FIT/blob/feat/sprint-11/$($task.path)`n`nStatus: $status. Sprint 11. Documentary scope: operational signals, functional ownership or explicit gaps, escalation and threshold selection process. No numerical thresholds or production validation approved.`n`nSprint: https://github.com/Victorgabrielcruz/SPACE-FIT/blob/feat/sprint-11/docs/09-management/sprints/sprint-11.md`n`nPEND-OPS-001 remains PENDING; provider, infrastructure, retention and legal/security release gates preserved. RELEASE NOT READY. No new Task/Issue, production action or Phase 18."
 if($Mode -eq 'Done'){$body+="`n`n4/4 AC and 5/5 DoD verified. Evidence: https://github.com/Victorgabrielcruz/SPACE-FIT/blob/feat/sprint-11/support/evidence/operations/task-operations-readiness-001-2026-11-04.md"}
 $payload=@{body=$body}
 if($Mode -eq 'Done'){$payload.state='closed';$payload.state_reason='completed'}
 $null=Invoke-RestMethod -Method Patch -Uri "$base/issues/131" -Headers $headers -ContentType 'application/json; charset=utf-8' -Body ($payload|ConvertTo-Json)
 $current=Invoke-RestMethod -Uri "$base/issues/131" -Headers $headers
 $row=$mapped|Where-Object {$_.issue -eq 131}
 $row.body=$current.body;$row.state=$current.state;$row.stateReason=$current.state_reason
 if($Mode -eq 'Done'){
  $dependent=Invoke-RestMethod -Uri "$base/issues/132" -Headers $headers
  $note="`n`n## Sprint 11 dependency reconciliation`n`nOPS001/#131 DONE documentary scope. Status remains BLOCKED: INFRASTRUCTURE-READINESS-002, capability instrumentation, approved values/routing and operational alert validation remain required. PEND-OPS-001 PENDING; no Sprint assigned to OPS002. Canonical catalog: https://github.com/Victorgabrielcruz/SPACE-FIT/blob/feat/sprint-11/docs/08-operations/monitoring.md"
  $dependent.body=[regex]::Replace($dependent.body,'(?ms)\n## Sprint 11 dependency reconciliation.*\z','')+$note
  $current=Invoke-RestMethod -Method Patch -Uri "$base/issues/132" -Headers $headers -ContentType 'application/json; charset=utf-8' -Body (@{body=$dependent.body}|ConvertTo-Json)
  $row=$mapped|Where-Object {$_.issue -eq 132};$row.body=$current.body
 }
}
@{tasks=$mapped;observedAt=(Get-Date -Format o);mode=$Mode}|ConvertTo-Json -Depth 12|Set-Content -Encoding utf8 "support/evidence/management/sprint-11-remote-$($Mode.ToLower()).json"
Write-Output "Read back $($mapped.Count) Task/Issue mappings and $(($mapped|ForEach-Object {$_.dependencies.Count}|Measure-Object -Sum).Sum) HARD dependencies; mode=$Mode."
