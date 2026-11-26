import unittest,struct,zlib
from PIL import Image
from extract_classic_rooms import crop,atlas
class TestFrames(unittest.TestCase):
 def test_pixels(self):
  im=Image.new("RGBA",(3,2));im.putdata([(1,2,3,255),(4,5,6,255),(7,8,9,255),(10,11,12,255),(13,14,15,255),(16,17,18,255)])
  self.assertEqual(list(crop(im,{"frame":"{{1,0},{2,2}}"}).getdata()),[im.getpixel(x) for x in [(1,0),(2,0),(1,1),(2,1)]])
  r=crop(im,{"frame":"{{0,0},{2,3}}","rotated":True});self.assertEqual(r.size,(2,3));self.assertEqual(r.getpixel((0,0)),im.getpixel((2,0)))
  p=crop(im,{"frame":"{{0,0},{1,1}}","sourceSize":"{3,3}","sourceColorRect":"{{1,2},{1,1}}"});self.assertEqual(p.getpixel((1,2)),im.getpixel((0,0)));self.assertEqual(p.getpixel((0,0)),(0,0,0,0))
 def test_ccz(self):
  p=bytearray(52);struct.pack_into("<3I",p,0,52,1,1);struct.pack_into("<I",p,24,32);struct.pack_into("<I",p,44,0x21525650);p+=bytes([10,20,30,255])
  d=b"CCZ!"+bytes(8)+struct.pack(">I",len(p))+zlib.compress(p)
  self.assertEqual(atlas(d).getpixel((0,0)),(10,20,30,255))
  with self.assertRaises(AssertionError):atlas(d[:-2])
if __name__=="__main__":unittest.main()
