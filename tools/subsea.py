"""Build with python3 tools/subsea.py OPEN_MAP_DIR ne_110m_admin_0_countries.geojson"""
import gzip, json, sys, re
from pathlib import Path
from collections import defaultdict
root = Path(sys.argv[1])
assets = Path('app/src/main/assets')
def read(file):
    return json.loads((root / file).read_text())
def coarse(point):
    return [round(v, 1) for v in point[:2]]
points = {f['properties']['id']:coarse(f['geometry']['coordinates'])
          for f in read('landing-point/landing-point-geo.json')['features'] if not f['properties']['is_tbd']}
routes = defaultdict(list)
for f in read('cable/cable-geo.json')['features']:
    for branch in f['geometry']['coordinates']:
        line = []
        for pair in branch:
            pos = coarse(pair)
            if not line or line[-1] != pos:
                line.append(pos)
        if len(line)>1:
            routes[f['properties']['id']].append([v for pt in line for v in pt])
nodes, systems = {}, []
for key, lines in sorted(routes.items()):
    c = read('cable/'+key+'.json')
    ids = []
    for n in c['landing_points']:
        k = n['id']
        if k in points and not n['is_tbd']:
            nodes[k] = [n['name'], n['country'], *points[k]]
            if k not in ids:
                ids.append(k)
    length = (c['length'] or '').replace(',', '')
    km = int(length[:-3]) if re.fullmatch('[0-9]+ km',length) else 0
    systems.append([key,c['name'],km,c['rfs'] or '',c['owners'] or '',c['is_planned'],ids,lines])
centers = {}
for f in json.loads(Path(sys.argv[2]).read_text())['features']:
    p = f['properties']
    if len(p['ISO_A2_EH'])==2:
        centers[p['ISO_A2_EH']] = coarse([p['LABEL_X'],p['LABEL_Y']])
data = dict(sites=nodes,cables=systems,centers=centers)
(assets/'subsea.bin').write_bytes(gzip.compress(json.dumps(data,separators=(',',':')).encode(),mtime=0))
(assets/'subsea-license.txt').write_text("""TeleGeography Submarine Cable Map, late 2022 via Steve Song
https://github.com/stevesong/open_undersea_cable_map
Rounded, simplified, grouped and compressed for Orbita 83 under CC BY-NC-SA 3.0
https://creativecommons.org/licenses/by-nc-sa/3.0/
Country labels from Natural Earth (public domain)
""" + (root/'LICENSE').read_text())
print(len(nodes),len(systems),sum(c[5] for c in systems),len(centers))
