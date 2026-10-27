from pathlib import Path
import json
root=Path(__file__).resolve().parents[3]
p=root/'docs/09-management/implementation/task-index.md'
rows=json.loads((root/'support/evidence/management/decisions-008-009-backlog-2026-10-27.json').read_text(encoding='utf-8'))['tasks']
targets={'TASK-CANCELLATION-001','TASK-CANCELLATION-002','TASK-CANCELLATION-004','TASK-COMPLETION-001','TASK-COMPLETION-003','TASK-STOCK-COMPENSATION-001','TASK-STOCK-COMPENSATION-002'}
data={r['id']:r for r in rows};lines=p.read_text(encoding='utf-8').splitlines()
for i,line in enumerate(lines):
    if line.startswith('| [TASK-'):
        key=line.split(']')[0][3:]
        if key in targets:
            r=data[key];cells=line.split('|');cells[6]=' '+r['dependencies']+' ';cells[7]=' '+r['blockers']+' '
            lines[i]='|'.join(cells)
p.write_text('\n'.join(lines)+'\n',encoding='utf-8')
