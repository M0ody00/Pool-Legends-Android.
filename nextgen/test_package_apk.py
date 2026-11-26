import pathlib,tempfile,unittest,zipfile
from package_apk import pick
class SelectionTests(unittest.TestCase):
 def setUp(self):
  self.tmp=tempfile.TemporaryDirectory();self.addCleanup(self.tmp.cleanup);self.root=pathlib.Path(self.tmp.name)
 def apk(self,name,abis,folder='app/build/outputs/apk/release'):
  p=self.root/folder/name;p.parent.mkdir(parents=True,exist_ok=True)
  with zipfile.ZipFile(p,'w') as z:
   for n in ['AndroidManifest.xml','classes.dex']+['lib/'+a+'/libCueNext.so' for a in abis]:z.writestr(n,b'test')
  return p
 def test_unsigned_universal_selected(self):
  p=self.apk('app-release-unsigned.apk',['arm64-v8a','x86_64'])
  self.apk('split.apk',['arm64-v8a']);self.apk('debug.apk',['arm64-v8a','x86_64'],'app/build/outputs/apk/debug')
  self.assertEqual(pick(self.root,('arm64-v8a','x86_64')),p)
 def test_missing_universal_rejected(self):
  self.apk('split.apk',['arm64-v8a'])
  with self.assertRaises(RuntimeError):pick(self.root,('arm64-v8a','x86_64'))
 def test_ambiguous_rejected(self):
  self.apk('a.apk',['arm64-v8a','x86_64']);self.apk('b.apk',['arm64-v8a','x86_64'])
  with self.assertRaises(RuntimeError):pick(self.root,('arm64-v8a','x86_64'))
 def test_single_abi_development(self):
  p=self.apk('dev.apk',['x86_64'])
  self.apk('universal.apk',['arm64-v8a','x86_64'])
  self.assertEqual(pick(self.root,('x86_64',)),p)
if __name__=='__main__':unittest.main(verbosity=2)
