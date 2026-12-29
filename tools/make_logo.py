"""로고: 게임에서 찍은 해적선(runPhotos -Ponly=logo) 위에 이름을 얹는다. python3 tools/make_logo.py <Anton.ttf>"""
import sys
from PIL import Image, ImageDraw, ImageFilter, ImageFont

shot = Image.open('run-photos/screenshots/logo_0.png').convert('RGB')
W = 1600
img = shot.crop((300, 70, 900, 670)).resize((W, W), Image.NEAREST)


def line(text, width, bottom, color, right=False):
    size = 10
    while ImageFont.truetype(sys.argv[1], size + 4).getbbox(text)[2] < width: size += 4
    font = ImageFont.truetype(sys.argv[1], size)
    x0, y0, x1, y1 = font.getbbox(text)
    left = W - 100 - (x1 - x0) if right else (W - (x1 - x0)) / 2
    at = (left - x0, bottom - y1)
    shade = Image.new('L', (W, W), 0)
    ImageDraw.Draw(shade).text((at[0], at[1] + 14), text, font=font, fill=230, stroke_width=16, stroke_fill=230)
    img.paste((8, 16, 40), (0, 0), shade.filter(ImageFilter.GaussianBlur(14)))
    ImageDraw.Draw(img).text(at, text, font=font, fill=color)
    return bottom - (y1 - y0)


top = line('FRIENDLY SHIPS', 1400, 1540, (238, 238, 238))
line('NOT SO', 560, top - 45, (226, 62, 52))
img.resize((400, 400), Image.LANCZOS).save('src/main/resources/logo.png')
img.resize((800, 800), Image.LANCZOS).save('/tmp/logo_big.png')
