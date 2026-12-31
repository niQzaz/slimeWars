import csv,statistics as st,collections as c,xml.etree.ElementTree as ET,glob,itertools
def read(p):return list(csv.DictReader(open(p)))
a=read("player.csv")
assert len(a)==1982
for mode,route in [('CAMPAIGN','-'),('REMATCH','moving'),('REMATCH','fixed'),('SECTOR','RELAY_HOLD'),('SECTOR','CONQUEST')]:
 b=[x for x in a if x['mode']==mode and (x['route']==route if mode!='SECTOR' else x['objective']==route)]
 for swap in ['false','true'] if mode=='REMATCH' else ['false']:
  for plan in sorted(set(r['plan'] for r in b)):
   u=[r for r in b if r['plan']==plan and r['swap']==swap]
   v=[r for r in u if r['state']=='VICTORY']
   print(mode,route,swap,plan,len(u),len(v),sum(r['state']=='RUNNING' for r in u),sum(r['boosts']=='0' for r in v))
   if plan=='RUSH' and mode=='CAMPAIGN':
    for step in ['30','60']:
     print(step,'wins',sum(x['step']==step for x in v),'median',st.median(int(x['ticks'])/20 for x in v if x['step']==step))
    for k,g in itertools.groupby(u,key=lambda x:x['map']):
     l=list(g)
     print(k,sum(x['state']=='VICTORY' for x in l),sum(x['boosts']=='0' for x in l if x['state']=='VICTORY'))
  if mode=='REMATCH':
   pairs=[[r['state'] for r in b if r['plan']==p and r['swap']==swap]for p in ['RUSH','SWITCH']]
   print('pairs',c.Counter(zip(*pairs)))
d=read('calendar.csv')
print(c.Counter(x['first'] for x in d),len(set((x['first'],x['second'],x['third'])for x in d)),sum(x['first']==y['first'] for x,y in zip(d,d[1:])),max(len(list(g)) for k,g in itertools.groupby(d,lambda x:x['first'])))
print(c.Counter((r['layout'],r['goal'])for r in d))
for path in ['ci','frames']:
 tests=[ET.parse(f).getroot() for f in glob.glob(path+'/**/*.xml',recursive=True)]
 if not tests: continue
 print(path,[sum(int(r.attrib[k])for r in tests)for k in ['tests','failures','errors','skipped']])
 for r in tests:
  for t in r.iter('testcase'):
   if t.find('failure')!=None:print(t.get('name'),t.find('failure').get('message')[:88])
def index(rows):
 return {(r['map'],r['step'],r['seed']):list(r.values())[1:] for r in rows}
ref=index(r for r in a if r['mode']=='CAMPAIGN' and r['plan']=='RUSH')
p=read('trails.csv')
on,off=[index(r for r in p if r['mode']==m) for m in ['ON','OFF']]
assert len(ref)==len(on)==len(off)==192 and ref==on and on.keys()==off.keys()
print('Traces matched',len(ref))
print(c.Counter((on[k][6],off[k][6])for k in ref))
print('different',sum(on[k]!=off[k] for k in ref))
print('changed',c.Counter(k[0]for k in ref if on[k][6]!=off[k][6]))
print('campaign after first 3',c.Counter((x['plan'],x['state']) for x in a if x['mode']=='CAMPAIGN' and x['map'] not in ['FIRST_CONTACT','CROSSROADS','SPLIT_STREAM']))
shares=read('shares.csv')
for name in sorted({r['mode']for r in shares}):
 print(name, [sum(r['mode']==name and r['step']==t and r['state']=='VICTORY' for r in shares) for t in ['30','60','100']])
goals=read('goals.csv')
early=[r for r in goals if r['early']=='true']
print('goals',len(goals),len(early),sum(x['state']=='VICTORY'for x in early),c.Counter(x['openingTicks'] for x in early),len(set((x['level'],x['stage'])for x in early)))
