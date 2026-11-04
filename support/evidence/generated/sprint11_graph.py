"""Explicit semantic fragment for the reviewed operations catalog; no invented edges."""
import json,re
from pathlib import Path
from graphify.cache import save_semantic_cache
from graphify.build import build_merge
from graphify.cluster import cluster
from graphify.export import to_json
root=Path(__file__).resolve().parents[3]
path='docs/08-operations/monitoring.md';source=str(root/path)
lines=(root/path).read_text(encoding='utf-8').splitlines()
stem='docs_08_operations_monitoring'
nodes=[];edges=[]
def node(label,loc,kind='concept',rationale=None):
    ident=stem+'_'+re.sub('[^a-z0-9]+','_',label.lower()).strip('_')
    item=dict(id=ident,label=label,file_type=kind,source_file=source,source_location='L'+str(loc))
    if rationale:item['rationale']=rationale
    nodes.append(item);return ident
def edge(a,b,loc):edges.append(dict(source=a,target=b,relation='references',confidence='EXTRACTED',confidence_score=1.0,source_file=source,source_location='L'+str(loc),weight=1.0))
catalog=node('Catálogo operacional Sprint 11',1,'document')
owner=node('Owner / Technical Operator',next(i for i,l in enumerate(lines,1) if 'O responsável funcional' in l))
for i,line in enumerate(lines,1):
    if line.startswith('|') and len(line.split('|'))==6 and ' / fonte autoritativa ' not in line and not line.startswith('| ---'):
        cells=[x.strip() for x in line.split('|')[1:-1]]
        if i>50 and cells[0]:
            n=node(cells[0],i,rationale=cells[2]+' Responsabilidade: '+cells[3])
            edge(catalog,n,i);edge(n,owner,i)
for i,line in enumerate(lines,1):
    if line.startswith('## Processo de seleção'):
        n=node('Thresholds dependem de evidência e aprovação',i,'rationale','Defaults não aprovam valores; PEND-OPS-001 permanece PENDING.');edge(catalog,n,i)
    if line.startswith('## Redaction'):
        n=node('Redaction, acesso e integridade',i,'rationale','Segredos e PII não entram em métricas; diagnóstico restrito e auditoria preservada.');edge(catalog,n,i)
fragment=dict(nodes=nodes,edges=edges,hyperedges=[],input_tokens=0,output_tokens=0)
output=root/'support/evidence/management/sprint-11-graph-semantic.json'
output.write_text(json.dumps(fragment,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
saved=save_semantic_cache(nodes,edges,[],root=str(root),allowed_source_files=[source],prompt_file=str(root/'.codex/skills/graphify/references/extraction-spec.md'))
g=build_merge([fragment],graph_path=str(root/'graphify-out/graph.json'),root=str(root),directed=False)
communities=cluster(g)
if not to_json(g,communities,str(root/'graphify-out/graph.json')):raise RuntimeError('Shrink guard rejected merge')
print(json.dumps(dict(savedFiles=saved,semanticNodes=len(nodes),semanticEdges=len(edges),nodes=g.number_of_nodes(),edges=g.number_of_edges(),communities=len(communities),apiCost=0,hostSemanticTokenUsage='unavailable; zero fragment counters do not measure host tokens')))
