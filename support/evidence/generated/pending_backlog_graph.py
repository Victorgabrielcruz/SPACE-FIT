"""Prepare semantic cache and merge a skill-governed documentation extraction."""
import json,sys,subprocess
from pathlib import Path
from graphify.cache import check_semantic_cache, save_semantic_cache
ROOT=Path(__file__).resolve().parents[3]
SPEC='C:/Users/vgppl/Documents/SPACE-FIT/.codex/skills/graphify/references/extraction-spec.md'
BASE='0ad69a89cb0126176e3db0254d51be7d4704db6c'
def git(*args):return subprocess.check_output(['git',*args],cwd=ROOT,text=True).splitlines()
names=set(git('diff','--name-only',BASE))|set(git('ls-files','--others','--exclude-standard'))
files=[str(ROOT/name) for name in sorted(names) if name.endswith('.md') and not name.startswith('graphify-out/')]
if sys.argv[1]=='prepare':
    n,e,h,uncached=check_semantic_cache(files,root=str(ROOT),prompt_file=SPEC)
    (ROOT/'graphify-out/.graphify_uncached.txt').write_text('\n'.join(uncached),encoding='utf-8')
    (ROOT/'graphify-out/.graphify_python').write_text(sys.executable,encoding='utf-8')
    print(json.dumps(dict(files=len(files),cached=len(files)-len(uncached),uncached=uncached)))
else:
    from graphify.build import build_merge
    from graphify.cluster import cluster
    from graphify.export import to_json
    from graphify.diagnostics import diagnose_extraction,format_diagnostic_report
    fragment=json.loads((ROOT/'support/evidence/management/pending-backlog-semantic.json').read_text(encoding='utf-8-sig'))
    assert all(n['source_file'] in files for n in fragment['nodes'])
    ids={n['id'] for n in fragment['nodes']}
    assert all(e['source'] in ids and e['target'] in ids for e in fragment['edges'])
    print(format_diagnostic_report(diagnose_extraction(fragment,root=str(ROOT))))
    saved=save_semantic_cache(fragment['nodes'],fragment['edges'],fragment.get('hyperedges',[]),root=str(ROOT),allowed_source_files=files,prompt_file=SPEC)
    g=build_merge([fragment],graph_path=str(ROOT/'graphify-out/graph.json'),root=str(ROOT),directed=False)
    c=cluster(g)
    if not to_json(g,c,str(ROOT/'graphify-out/graph.json')):raise RuntimeError('Shrink guard rejected graph merge')
    print(json.dumps(dict(savedFiles=saved,nodes=g.number_of_nodes(),edges=g.number_of_edges(),communities=len(c))))
