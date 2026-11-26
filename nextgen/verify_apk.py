import pathlib,zipfile,hashlib,sys,json
p=pathlib.Path(sys.argv[1])
with zipfile.ZipFile(p) as z:
 assert z.testzip() is None
 n=set(z.namelist())
 assert 'assets/elite/table0.png' in n and 'assets/elite/ball8.png' in n
 assert any(x.startswith('lib/arm64-v8a/') and x.endswith('.so') for x in n),'arm64 missing'
 assert any(x.startswith('lib/x86_64/') and x.endswith('.so') for x in n),'x86_64 missing'
 m=json.loads(z.read('assets/asset-manifest.json'))
 assert m['count']==1960
 assert all(hashlib.sha256(z.read(k)).hexdigest()==v for k,v in m['entries'].items())
 print('AXMOL_NATIVE_ABI_AND_LEGACY_ASSETS_VERIFIED')
