"""Supplement AST update with the two new canonical decision/checklist documents."""
import argparse,json
from pathlib import Path
from graphify.cache import check_semantic_cache,save_semantic_cache
root=Path(__file__).resolve().parents[3]
files=[str(root/'docs/09-management/decisions/owner-completion-lock-coordination-2026-10-27.md'),str(root/'docs/03-architecture/completion-checklists.md')]
spec=str(root/'.codex/skills/graphify/references/extraction-spec.md')
p=argparse.ArgumentParser();p.add_argument('mode',choices=['prepare','merge']);args=p.parse_args()
if args.mode=='prepare':
    n,e,h,uncached=check_semantic_cache(files,root=str(root),prompt_file=spec)
    (root/'graphify-out/.graphify_uncached.txt').write_text('\n'.join(uncached),encoding='utf-8')
    print(json.dumps({'cached':len(files)-len(uncached),'uncached':uncached}))
else:
    from graphify.build import build_merge
    from graphify.cluster import cluster
    from graphify.export import to_json
    fragment=json.loads((root/'graphify-out/.graphify_semantic_new.json').read_text(encoding='utf-8'))
    assert all(n['source_file'] in files for n in fragment['nodes'])
    saved=save_semantic_cache(fragment['nodes'],fragment['edges'],fragment.get('hyperedges',[]),root=str(root),allowed_source_files=files,prompt_file=spec)
    g=build_merge([fragment],graph_path=str(root/'graphify-out/graph.json'),root=str(root),directed=False)
    communities=cluster(g)
    if not to_json(g,communities,str(root/'graphify-out/graph.json')):raise RuntimeError('Graph shrink guard rejected merge')
    print(json.dumps({'savedFiles':saved,'nodes':g.number_of_nodes(),'edges':g.number_of_edges(),'communities':len(communities)}))
