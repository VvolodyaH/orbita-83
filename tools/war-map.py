"""Generate coarse news map labels. Arguments: Natural Earth 50m countries GeoJSON and geonamescache/data."""
import json,sys,unicodedata,re
from pathlib import Path
w=json.load(open(sys.argv[1]))['features']
base=Path(sys.argv[2])
c=json.load(open(base/'countries.json'))
a=json.load(open(base/'cities15000.json'))
def key(s):return re.sub('[^a-z0-9]+',' ',''.join(t for t in unicodedata.normalize('NFD',s.lower()) if not unicodedata.combining(t))).strip()
with open('app/src/main/assets/war.tsv','w') as f:
 for x in w:
  z=x['properties'];k=z['ISO_A2_EH']
  if k not in c:continue
  names=[c[k]['name'],z['ADMIN'],k,c[k]['iso3']]+{'US':['USA','United States','U.S.','United States of America'],'GB':['UK','Britain'],'TR':['Turkey','Türkiye'],'RU':['Russia'],'KR':['South Korea'],'CD':['DR Congo','Democratic Republic of the Congo','DRC'],'CZ':['Czech Republic'],'PS':['Palestine','Gaza Strip'],'IR':['Iran'],'UA':['Ukraine']}.get(k,[])
  print(k,round(z['LABEL_Y'],1),round(z['LABEL_X'],1),'|'.join(dict.fromkeys(key(n) for n in names)),file=f,sep='\t')
 for x in sorted(a.values(),key=lambda x:-x['population']):
  k=x['countrycode'];name=x['name']
  if k not in c or (x['population']<50000 and name!=c[k]['capital']):continue
  print(k,round(x['latitude'],1),round(x['longitude'],1),key(name),'c',file=f,sep='\t')
