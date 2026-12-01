import io,json,pathlib,plistlib,tempfile,unittest,zipfile,sys
from PIL import Image,ImageDraw
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]/"tools"))
import imperial_import as imp
def png(w,h):
    im=Image.new("RGBA",(w,h),(0,0,0,0));ImageDraw.Draw(im).rectangle((1,1,w-2,h-2),fill=(200,150,40,255))
    b=io.BytesIO();im.save(b,format="PNG");return b.getvalue()
class ImportTests(unittest.TestCase):
    def test_pack(self):
        with tempfile.TemporaryDirectory() as tmp:
            d=pathlib.Path(tmp); cue=png(22,200); tex=png(32,32)
            atlas=plistlib.dumps({"frames":{"cue_vertical.png":{"frame":"{{0,0},{22,200}}","rotated":False}}})
            with zipfile.ZipFile(d/"base.apk","w") as z:
                z.writestr("assets/cue.png",cue);z.writestr("assets/rail.png",tex);z.writestr("assets/cue.plist",atlas);z.writestr("assets/event_cue.png",cue)
            with zipfile.ZipFile(d/"source.apks","w") as z:z.write(d/"base.apk","base.apk")
            def ref(n,b):return {"file":"base.apk!assets/"+n,"sha256":imp.sha(b)}
            c={"id":"fixture","name":"Fixture Cue","collection":"miniclip","permanent":True,"kind":"cue","image":ref("cue.png",cue),"power":80,"aim":81,"spin":82,"time":30}
            t={"id":"fixture_table","name":"Fixture Table","collection":"imported","permanent":True,"kind":"table","felt":"#336633","rail":"#997744","metal":"#CCAA88","cloth_texture":ref("rail.png",tex),"rail_texture":ref("rail.png",tex)}
            with imp.Source(d/"source.apks") as src:
                self.assertEqual(imp.scan(src)["nested_apks"],["base.apk"])
                self.assertTrue(any(r["excluded_by_name"] for r in imp.scan(src)["candidates"]))
                frame=dict(ref("cue.png",cue),frame="cue_vertical.png",atlas="base.apk!assets/cue.plist",atlas_sha256=imp.sha(atlas))
                self.assertEqual(imp.crop_asset(src,frame).size,(22,200))
                approval={"schema":1,"license_reference":"synthetic test fixture","items":[c,dict(c,id="duplicate"),dict(c,id="seasonal",permanent=False),t]}
                m=imp.pack(src,approval,d/"pack.zip")
                self.assertEqual((len(m["cues"]),len(m["tables"])),(1,1))
                self.assertEqual(m["cues"][0]["collection"],"miniclip")
                self.assertEqual(m["tables"][0]["collection"],"imported")
                with self.assertRaises(ValueError):imp.prepare(src,dict(approval,items=[dict(c,collection="unknown")]))
                with self.assertRaises(ValueError):imp.prepare(src,dict(approval,license_reference=""))
                with self.assertRaises(ValueError):imp.crop_asset(src,ref("event_cue.png",cue))
                with self.assertRaises(ValueError):imp.crop_asset(src,dict(ref("cue.png",cue),sha256="wrong"))
            with zipfile.ZipFile(d/"game.apk","w") as z:z.writestr("classes.dex",b"fixture")
            imp.embed(d/"game.apk",d/"pack.zip")
            with zipfile.ZipFile(d/"game.apk") as z:
                self.assertIn(imp.PREFIX+"catalog.json",z.namelist())
                self.assertIn("classes.dex",z.namelist())
            with self.assertRaises(ValueError):imp.embed(d/"game.apk",d/"pack.zip")
    def test_traversal(self):
        with tempfile.TemporaryDirectory() as tmp:
            p=pathlib.Path(tmp)/"bad.zip"
            with zipfile.ZipFile(p,"w") as z:z.writestr("../cue.png",b"bad")
            with self.assertRaises(ValueError):imp.Source(p)
if __name__=="__main__":unittest.main()
