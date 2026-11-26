"""Select a real universal release APK, align it, sign it and verify the output."""
import os,pathlib,shutil,subprocess,sys,tempfile,zipfile,base64
from verify_apk import validate
from build_mode import ABIS,DEV,MODE,PACKAGE,VERSION_CODE
def candidates(project,abis=ABIS):
 result=[]
 for p in sorted(pathlib.Path(project).rglob('*.apk')):
  if not p.is_file() or 'outputs' not in p.parts or 'release' not in p.parts:continue
  if 'androidtest' in str(p).lower():continue
  try:
   with zipfile.ZipFile(p) as z:
    n=set(z.namelist())
    if 'AndroidManifest.xml' not in n or 'classes.dex' not in n:continue
    if {x.split('/')[1] for x in n if x.startswith('lib/') and x.endswith('/libCueNext.so')}==set(abis):result.append(p)
  except (OSError,zipfile.BadZipFile):continue
 return result
def pick(project,abis=ABIS):
 found=candidates(project,abis)
 if len(found)!=1:
  raise RuntimeError(f'Expected exactly one universal release APK, found {found}; discovered APK files: {list(pathlib.Path(project).rglob("*.apk"))}')
 return found[0]
def run(*args,**kw):return subprocess.run([str(x) for x in args],check=True,**kw)
def package(project,out):
 raw=pick(project);print('UNIVERSAL_RELEASE_APK',raw,flush=True)
 validate(raw)
 sdk=os.environ.get('ANDROID_HOME') or os.environ.get('ANDROID_SDK_ROOT')
 if not sdk:raise RuntimeError('Android SDK not configured')
 bt=pathlib.Path(sdk)/'build-tools'/'35.0.1'
 for name in ('zipalign','apksigner','aapt'):
  if not (bt/name).is_file():raise RuntimeError(f'Missing {bt/name}')
 out=pathlib.Path(out).resolve();out.parent.mkdir(parents=True,exist_ok=True)
 with tempfile.TemporaryDirectory(prefix='axmol-sign-') as td:
  td=pathlib.Path(td);ks=td/'signing.jks';aligned=td/'aligned.apk';signed=td/'signed.apk'
  env=os.environ.copy()
  if MODE=='stable' and not env.get('OWNER_KEYSTORE_BASE64'):raise RuntimeError('Stable requires owner key')
  if not DEV and env.get('OWNER_KEYSTORE_BASE64'):
   ks.write_bytes(base64.b64decode(env['OWNER_KEYSTORE_BASE64'],validate=True));ks.chmod(0o600)
   for key in ('OWNER_STORE_PASSWORD','OWNER_KEY_ALIAS','OWNER_KEY_PASSWORD'):
    if not env.get(key):raise RuntimeError('Incomplete owner signing configuration: '+key)
   alias=env['OWNER_KEY_ALIAS'];env['SIGN_STORE']=env['OWNER_STORE_PASSWORD'];env['SIGN_KEY']=env['OWNER_KEY_PASSWORD']
   print('SIGNING_MODE=OWNER',flush=True)
  else:
   alias='axmolpreview';env['SIGN_STORE']=env['SIGN_KEY']='android'
   run('keytool','-genkeypair','-keystore',ks,'-storetype','JKS','-storepass','android','-keypass','android','-alias',alias,'-keyalg','RSA','-keysize','2048','-validity','10000','-dname','CN=Axmol Preview Test,O=Independent Game Preview,C=EG')
   print('SIGNING_MODE=EPHEMERAL_TEST_KEY (clean install only across separate builds)',flush=True)
  run(bt/'zipalign','-P','16','-f','4',raw,aligned)
  run(bt/'apksigner','sign','--ks',ks,'--ks-key-alias',alias,'--ks-pass','env:SIGN_STORE','--key-pass','env:SIGN_KEY','--min-sdk-version','23','--v1-signing-enabled','true','--v2-signing-enabled','true','--v3-signing-enabled','true','--v4-signing-enabled','false','--out',signed,aligned,env=env)
  run(bt/'zipalign','-c','-P','16','4',signed)
  run(bt/'apksigner','verify','--verbose','--print-certs','--min-sdk-version','23',signed)
  validate(signed)
  info=run(bt/'aapt','dump','badging',signed,capture_output=True,text=True).stdout
  for expected in ("package: name='"+PACKAGE+"'","sdkVersion:'23'","targetSdkVersion:'34'","versionCode='"+str(VERSION_CODE)+"'","launchable-activity:",*ABIS):
   if expected not in info:raise RuntimeError('Manifest check failed: '+expected)
  permissions=run(bt/'aapt','dump','permissions',signed,capture_output=True,text=True).stdout
  if 'android.permission.INTERNET' in permissions:raise RuntimeError('Offline APK unexpectedly has INTERNET permission')
  shutil.copy2(signed,out)
 print('SIGNED_UNIVERSAL_APK_VERIFIED',out,flush=True)
if __name__=='__main__':package(sys.argv[1],sys.argv[2])
