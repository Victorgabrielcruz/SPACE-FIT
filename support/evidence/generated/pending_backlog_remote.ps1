param([ValidateSet('Inspect','Update')][string]$Mode='Inspect')
$ErrorActionPreference='Stop'
Set-Location (Resolve-Path (Join-Path $PSScriptRoot '../../..')).Path
$credential="protocol=https`nhost=github.com`n`n" | git credential fill
$secret=$credential|Where-Object {$_ -like 'password=*'}|Select-Object -First 1
if (!$secret) {throw 'GitHub credential unavailable'}
$headers=@{Authorization=('Bearer '+$secret.Substring(9));Accept='application/vnd.github+json';'X-GitHub-Api-Version'='2022-11-28'}
$base='https://api.github.com/repos/Victorgabrielcruz/SPACE-FIT'
function Graph($query,$variables=@{}) {
 $r=Invoke-RestMethod -Method Post -Uri 'https://api.github.com/graphql' -Headers $headers -ContentType 'application/json' -Body (@{query=$query;variables=$variables}|ConvertTo-Json -Depth 15)
 if($r.errors){throw ($r.errors|ConvertTo-Json -Depth 8)}
 return $r.data
}
$issues=@()
for($page=1;;$page++){
 $response=Invoke-RestMethod -Uri "$base/issues?state=all&per_page=100&page=$page" -Headers $headers
 $batch=@();foreach($entry in $response){$batch+=$entry}
 $issues+=$batch
 if($batch.Count -lt 100){break}
}
$mapping=Get-Content support/evidence/management/sprint-10-issues-inspect.json -Raw|ConvertFrom-Json
$rows=@()
foreach($m in $mapping){
 $i=@($issues|Where-Object number -eq $m.issue)
 if($i.Count -ne 1){throw "Missing unique issue $($m.issue)"}
 $response=Invoke-RestMethod -Uri "$base/issues/$($m.issue)/dependencies/blocked_by?per_page=100" -Headers $headers
 $deps=@();foreach($entry in $response){$deps+=$entry}
 $rows+=@{id=$m.id;issue=$m.issue;nodeId=$i[0].node_id;restId=$i[0].id;state=$i[0].state;body=$i[0].body;dependencies=@($deps|ForEach-Object number)}
}
$project=$null;$projectError=$null
try {$project=(Graph 'query { user(login:"Victorgabrielcruz") { projectV2(number:5) { id title fields(first:50) {nodes { ... on ProjectV2SingleSelectField {id name options {id name}} }} } } }').user.projectV2}
catch {$projectError='INSUFFICIENT_SCOPES: existing credential lacks read:project; permissions unchanged.'}
$items=@();$cursor=$null
if($project){do{
 $d=Graph 'query($id:ID!,$cursor:String){node(id:$id){... on ProjectV2 {items(first:100,after:$cursor){pageInfo {hasNextPage endCursor} nodes {id content {... on Issue {number title}} fieldValues(first:30){nodes {... on ProjectV2ItemFieldSingleSelectValue {name field {... on ProjectV2SingleSelectField {id name}}}}}}}}}}' @{id=$project.id;cursor=$cursor}
 $items+=@($d.node.items.nodes);$cursor=$d.node.items.pageInfo.endCursor
}while($d.node.items.pageInfo.hasNextPage)}
if($Mode -eq 'Update'){
 $snapshot=Get-Content support/evidence/management/pending-backlog-2026-10-27.json -Raw|ConvertFrom-Json
 $statusField=@($project.fields.nodes|Where-Object name -eq 'Status')[0]
 foreach($t in $snapshot.tasks|Where-Object changed){
  $i=@($rows|Where-Object id -eq $t.id)[0]
  $body=[regex]::Replace($i.body,'(?ms)\n## Pending backlog reconciliation 2026-10-27.*\z','')
  $body=[regex]::Replace($body,'(?m)^(Status:\s*\n)([^\n]+)',('$1'+$t.status))
  $body=[regex]::Replace($body,'(?m)^(Blockers:\s*\n)([^\n]+)',('$1'+$t.review))
  $body+="`n`n## Pending backlog reconciliation 2026-10-27`n`nEngineering status: $($t.status). $($t.review)`n`n[Canonical task](https://github.com/Victorgabrielcruz/SPACE-FIT/blob/chore/pending-backlog-reconciliation-20261027/$($t.path)). [Reconciliation checkpoint](https://github.com/Victorgabrielcruz/SPACE-FIT/blob/chore/pending-backlog-reconciliation-20261027/support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md). Earlier conflicting blockers are historical. Scope/AC/DoD preserved. No Sprint assigned; RELEASE NOT READY.`n"
  $null=Invoke-RestMethod -Method Patch -Uri "$base/issues/$($i.issue)" -Headers $headers -ContentType 'application/json; charset=utf-8' -Body (@{body=$body}|ConvertTo-Json)
  if(!$project){continue}
  $item=@($items|Where-Object {$_.content.number -eq $i.issue})
  if($item.Count -ne 1){throw 'Missing unique Project item'}
  $statusName=@{'READY'='Ready';'READY WITH OPEN DEPENDENCIES'='Backlog';'BLOCKED'='Blocked';'DONE'='Done'}[$t.status]
  $option=@($statusField.options|Where-Object name -eq $statusName)[0]
  $null=Graph 'mutation($project:ID!,$item:ID!,$field:ID!,$value:String!){updateProjectV2ItemFieldValue(input:{projectId:$project,itemId:$item,fieldId:$field,value:{singleSelectOptionId:$value}}){projectV2Item{id}}}' @{project=$project.id;item=$item[0].id;field=$statusField.id;value=$option.id}
 }
 Write-Output "Updated existing Issues; Project updated only if available. Project limitation: $projectError. No Sprint or resource created. Run Inspect for readback."
}else{
 @{date='2026-10-27';project=$project;projectError=$projectError;items=$items;tasks=$rows}|ConvertTo-Json -Depth 30|Set-Content -Encoding utf8 support/evidence/management/pending-backlog-remote.json
 Write-Output "Inspected $($rows.Count) Task Issues and $($items.Count) Project items. Project limitation: $projectError"
}
