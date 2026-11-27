#!/usr/bin/env python3
"""Fetch only known public Miniclip previews into an optional equipment extension.
Does not access private APIs, accounts, or bypass access controls.
"""
import hashlib,json,pathlib,sys,tempfile,urllib.request,urllib.parse,zipfile
from pack_magic import image_dimensions
HOST="assets.8ballpool.com"
MAX=16*1024*1024
def valid(url):
 p=urllib.parse.urlsplit(url)
 return p.scheme=="https" and p.hostname==HOST and not p.username and not p.password and p.port in (None,443)
class SafeRedirect(urllib.request.HTTPRedirectHandler):
 def redirect_request(self,req,fp,code,msg,headers,newurl):
  if not valid(newurl):raise ValueError("Unexpected redirect host")
  return super().redirect_request(req,fp,code,msg,headers,newurl)
def fetch(url):
 if not valid(url):raise ValueError("Unexpected asset host")
 opener=urllib.request.build_opener(SafeRedirect())
 with opener.open(urllib.request.Request(url,headers={"User-Agent":"ClassicCueTour authorized asset importer"}),timeout=20) as response:
  if not valid(response.geturl()):raise ValueError("Unexpected final asset host")
  data=response.read(MAX+1)
 if len(data)>MAX:raise ValueError("Oversize")
 return data
def pack(catalog,output,download=fetch):
 rows=[];seen=set();output=pathlib.Path(output);output.parent.mkdir(parents=True,exist_ok=True)
 with tempfile.TemporaryDirectory(dir=output.parent) as d:
  temp=pathlib.Path(d)/"pack.zip"
  with zipfile.ZipFile(temp,"w",compression=zipfile.ZIP_DEFLATED) as z:
   for source in catalog["items"]:
    ident=source["id"]
    if ident in seen:raise ValueError("Duplicate ID")
    seen.add(ident)
    data=download(source["image_url"]);w,h,ext=image_dimensions(data)
    if ext!="png" or not 0<h<=4096 or not 4*h<w<=4096 or w*h>8388608:raise ValueError("Invalid cue art: "+ident)
    if not data.endswith(b"IEND\xaeB\x60\x82"):raise ValueError("Truncated PNG: "+ident)
    path="cues/"+ident+".png"
    z.writestr(path,data)
    rows.append({**source,"path":path,"width":w,"height":h,"sha256":hashlib.sha256(data).hexdigest(),"rights_reference":catalog["rights_reference"]})
   z.writestr("catalog.json",json.dumps({"items":rows,"completeness":catalog["completeness"]},indent=2))
  with zipfile.ZipFile(temp) as z:
   if z.testzip() is not None:raise ValueError("Corrupted pack")
  temp.replace(output)
 print("OFFICIAL_PREVIEW_PACK_OK="+str(len(rows)))
if __name__=="__main__":
 if len(sys.argv)!=2:raise SystemExit("Usage: fetch_official_cues.py output.zip")
 pack(json.loads(pathlib.Path(__file__).with_name("official_cue_sources.json").read_text()),sys.argv[1])
