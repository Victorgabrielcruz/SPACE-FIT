"""Keep affected Epic tables as pointers to canonical Task dependency details."""
import json,re
from pathlib import Path
root=Path(__file__).resolve().parents[3]
rows=json.loads((root/'support/evidence/management/pending-backlog-2026-10-27.json').read_text(encoding='utf-8'))['tasks']
byid={r['id']:r for r in rows}
parents={root/r['path'].rsplit('/tasks/',1)[0]/'overview.md' for r in rows if r['changed']}
for p in parents:
    t=p.read_text(encoding='utf-8-sig');lines=t.splitlines()
    for i,line in enumerate(lines):
        m=re.match(r'^\| \[(TASK-[A-Z0-9-]+)\]',line)
        if m and m.group(1) in byid:
            c=line.split('|');c[3]=' '+byid[m.group(1)]['status']+' '
            c[4]=' Ver Dependencies na Task canônica. '
            c[5]=' Ver Blocking Conditions e reavaliação 2026-10-27 na Task canônica. '
            lines[i]='|'.join(c)
    p.write_text('\n'.join(lines)+'\n',encoding='utf-8')
print(f'Aligned changed Task rows in {len(parents)} Epic tables without duplicating full specifications.')
