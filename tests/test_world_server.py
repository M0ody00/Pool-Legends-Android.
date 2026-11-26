import urllib.request, urllib.parse, urllib.error, sys, time
base=sys.argv[1] if len(sys.argv)>1 else 'http://127.0.0.1:8080'
def post(**d):
 req=urllib.request.Request(base+'/v1/match',data=urllib.parse.urlencode(d).encode(),headers={'Content-Type':'application/x-www-form-urlencoded'})
 try:
  with urllib.request.urlopen(req,timeout=15) as r: text=r.read().decode()
 except urllib.error.HTTPError as e: text=e.read().decode()
 return dict(l.split('=',1) for l in text.splitlines() if '=' in l)
for i in range(50):
 try:
  a=post(op='create')
  if a['ok']=='1': break
 except OSError: time.sleep(.2)
else: raise RuntimeError('server did not start')
assert a['ready']=='0' and a['seat']=='0'
b=post(op='join',room=a['room'])
assert b['ok']=='1' and b['seat']=='1' and b['ready']=='1'
assert post(op='state',room=a['room'],token='wrong')['ok']=='0'
p=post(op='state',room=a['room'],token=a['token'])
args=dict(room=a['room'],rev=p['rev'],angle=0,power=.75,sx=0,sy=0)
assert post(op='shot',token=b['token'],**args)['ok']=='0'
assert post(op='shot',token=a['token'],**dict(args,power=1.1))['ok']=='0'
assert post(op='shot',token=a['token'],**dict(args,rev=-1))['ok']=='0'
s=post(op='shot',token=a['token'],**args)
assert s['ok']=='1' and int(s['rev'])==int(p['rev'])+1 and s['event'] and s['state']!=p['state']
q=post(op='state',room=b['room'],token=b['token'])
assert q['state']==s['state'] and q['rev']==s['rev']
assert post(op='shot',token=a['token'],**args)['ok']=='0'
c=post(op='quick');d=post(op='quick')
assert c['room']==d['room'] and c['seat']=='0' and d['seat']=='1'
import base64
alice=post(op='register',name='Alice_Test')
bob=post(op='register',name='Bob_Test')
assert alice['ok']=='1' and bob['ok']=='1'
assert post(op='register',name='Alice_Test')['ok']=='0'
assert post(op='account',accountToken=alice['accountToken'])['rating']=='1000'
assert post(op='account',accountToken='0'*48)['ok']=='0'
blob=base64.urlsafe_b64encode(b'{"xp":23}').decode()
assert post(op='cloudSave',accountToken=alice['accountToken'],blob=blob)['ok']=='1'
assert post(op='cloudLoad',accountToken=alice['accountToken'])['blob']==blob
assert post(op='cloudLoad',accountToken=bob['accountToken'])['blob']==''
assert post(op='ranking')['row0'].startswith('1 | ')
assert post(op='league')['week']
assert post(op='watch',room=a['room'])['ok']=='0'
assert post(op='spectators',room=a['room'],token=b['token'],enabled=1)['ok']=='0'
assert post(op='spectators',room=a['room'],token=a['token'],enabled=1)['ok']=='1'
watch=post(op='watch',room=a['room'])
assert watch['ok']=='1' and watch['seat']=='-1' and 'token' not in watch and watch['state']==s['state']
assert post(op='chat',room=a['room'],token=a['token'],id=1)['chat']=='P1: Nice shot'
assert post(op='chat',room=a['room'],token=a['token'],id=2)['ok']=='0'
assert post(op='chat',room=a['room'],token=b['token'],id=999)['ok']=='0'
assert post(op='report',room=a['room'],token=b['token'],reason='suspected-cheating')['ok']=='1'
assert post(op='clan',accountToken=alice['accountToken'],name='Cue Masters')['clan']=='Cue Masters'
assert post(op='clans')['row0'].startswith('1 | Cue Masters')
assert post(op='clan',accountToken='bad',name='Fake')['ok']=='0'
print('WORLD_SERVER_PROTOCOL_PASSED')
