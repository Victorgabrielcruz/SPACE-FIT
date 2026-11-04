param([ValidateSet('Inspect','Active','Done')][string]$Mode='Inspect')
$ErrorActionPreference='Stop'
Set-Location (Resolve-Path (Join-Path $PSScriptRoot '../../..')).Path
$credential="protocol=https`nhost=github.com`n`n" | git credential fill
$secret=$credential|Where-Object {$_ -like 'password=*'}|Select-Object -First 1
if (!$secret) {throw 'GitHub credential unavailable'}
$headers=@{Authorization=('Bearer '+$secret.Substring(9));Accept='application/vnd.github+json'}
$base='https://api.github.com/repos/Victorgabrielcruz/SPACE-FIT'
$issues=@()
for($page=1;;$page++){
 $response=Invoke-RestMethod -Uri "$base/issues?state=all&per_page=100&page=$page" -Headers $headers
 $batch=@();foreach($entry in $response){$batch+=$entry};$issues+=$batch
 if($batch.Count -lt 100){break}
}
$baseline=Get-Content support/evidence/management/sprint-11-backlog.json -Raw|ConvertFrom-Json
$mapped=@()
foreach($task in $baseline.tasks){
 $match=@($issues|Where-Object {$_.title.StartsWith("[$($task.id)]")})
 if($match.Count -ne 1){throw "Expected one Issue for $($task.id)"}
 $issue=$match[0]
 $response=Invoke-RestMethod -Uri "$base/issues/$($issue.number)/dependencies/blocked_by?per_page=100" -Headers $headers
 $deps=@();foreach($entry in $response){$deps+=$entry.number}
 if($Mode -ne 'Inspect' -and $issue.number -in @(100,170)){
  $status=if($Mode -eq 'Done'){'DONE'}else{'IN_PROGRESS'}
  $body="Canonical specification: https://github.com/Victorgabrielcruz/SPACE-FIT/blob/feat/sprint-12/$($task.path)`n`nStatus: $status. Sprint 12. Approved foundation scope only: Cancellation intent persistence/ownership or causal Stock types/references/protected generic API. No cancel-versus-ship decision, Refund, stock consumers, Notification or Completion delivered by these tasks.`n`nSprint and evidence: https://github.com/Victorgabrielcruz/SPACE-FIT/blob/feat/sprint-12/docs/09-management/sprints/sprint-12.md`n`nExisting decisions 008/009/010 preserved. SEC-WO-001/SEC-IDENT-001/PEND-SEC-001, CONF-011/RISK-ARCH-001 and legal/operational/provider gates are not closed. RELEASE NOT READY. Stop after Phase 17; no Sprint 13 or Phase 18."
  $payload=@{body=$body}
  if($Mode -eq 'Done'){$payload.state='closed';$payload.state_reason='completed'}
  $issue=Invoke-RestMethod -Method Patch -Uri "$base/issues/$($issue.number)" -Headers $headers -ContentType 'application/json; charset=utf-8' -Body ($payload|ConvertTo-Json)
 }
 if($Mode -eq 'Done' -and $issue.number -in @(101,108,171,172,173)){
  $note=if($issue.number -eq 101){'READY: CANCELLATION-001/#100 and ORDER-ALIGNMENT-002/#137 are DONE; PEND-TECH-009 DECIDED. Atomic cancel-versus-ship remains NOT IMPLEMENTED. No future Sprint assigned.'}else{'STILL BLOCKED: STOCK-COMPENSATION-001/#170 is DONE; remaining HARD predecessors and applicable decisions remain open. No scope or native dependency changed.'}
  if($issue.body -notmatch 'Sprint 12 dependency reconciliation'){
   $body=$issue.body+"`n`n## Sprint 12 dependency reconciliation`n`n$note`n`nCurrent canonical specification: https://github.com/Victorgabrielcruz/SPACE-FIT/blob/feat/sprint-12/$($task.path)`n`nSprint evidence: https://github.com/Victorgabrielcruz/SPACE-FIT/blob/feat/sprint-12/support/evidence/testing/sprint-12-foundations.md. RELEASE NOT READY; stop after Phase 17."
   $issue=Invoke-RestMethod -Method Patch -Uri "$base/issues/$($issue.number)" -Headers $headers -ContentType 'application/json; charset=utf-8' -Body (@{body=$body}|ConvertTo-Json)
  }
 }
 $mapped+=@{id=$task.id;issue=$issue.number;state=$issue.state;stateReason=$issue.state_reason;body=$issue.body;dependencies=$deps;url=$issue.html_url}
}
@{tasks=$mapped;observedAt=(Get-Date -Format o);mode=$Mode}|ConvertTo-Json -Depth 12|Set-Content -Encoding utf8 "support/evidence/management/sprint-12-remote-$($Mode.ToLower()).json"
Write-Output "Read back $($mapped.Count) Task/Issue mappings and $(($mapped|ForEach-Object {$_.dependencies.Count}|Measure-Object -Sum).Sum) HARD dependencies; mode=$Mode."
