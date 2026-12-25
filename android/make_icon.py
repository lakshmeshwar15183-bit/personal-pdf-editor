from PIL import Image, ImageDraw, ImageFont
import os
base = os.path.expanduser("~/workspace/android/personal-pdf-editor-app/res")
sizes = {"mipmap-mdpi":48,"mipmap-hdpi":72,"mipmap-xhdpi":96,"mipmap-xxhdpi":144,"mipmap-xxxhdpi":192}
def draw(size):
    S=512
    img=Image.new("RGBA",(S,S),(0,0,0,0))
    d=ImageDraw.Draw(img)
    d.rounded_rectangle([8,8,S-8,S-8],radius=96,fill=(29,78,216,255))
    d.rounded_rectangle([150,80,362,432],radius=18,fill=(255,255,255,255))
    d.polygon([(300,80),(362,142),(300,142)],fill=(191,219,254,255))
    for i,y in enumerate([190,235,280]):
        d.rounded_rectangle([185,y,185+(140 if i<2 else 95),y+18],radius=9,fill=(148,163,184,255))
    d.rounded_rectangle([150,345,362,432],radius=18,fill=(220,38,38,255))
    d.rectangle([150,345,362,375],fill=(220,38,38,255))
    try:
        font=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",64)
    except Exception:
        font=ImageFont.load_default()
    d.text((256,388),"PDF",font=font,fill=(255,255,255,255),anchor="mm")
    return img.resize((size,size),Image.LANCZOS)
for folder,size in sizes.items():
    draw(size).save(os.path.join(base,folder,"ic_launcher.png"))
draw(512).save(os.path.expanduser("~/workspace/android/personal-pdf-editor-app/ic_launcher_512.png"))
print("icons done")
