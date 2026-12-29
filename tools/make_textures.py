"""선원이 걸친 옷을 그린다. 64x32 사람 모양 겉옷 한 장씩. 바닐라 그림은 쓰지 않는다."""
import pathlib, random
from PIL import Image
OUT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources/assets/notsofriendlyships/textures/entity'
OUT.mkdir(parents=True, exist_ok=True)
def shade(c, r, n=12):
    k = r.randint(-n, n); return tuple(max(0, min(255, v + k)) for v in c) + (255,)
class Sheet:
    def __init__(s, seed): s.im = Image.new('RGBA', (64, 32)); s.r = random.Random(seed)
    def box(s, x, y, w, h, c, n=12):
        for i in range(x, x + w):
            for j in range(y, y + h): s.im.putpixel((i, j), shade(c, s.r, n))
    def clear(s, x, y, w, h): s.im.paste((0, 0, 0, 0), (x, y, x + w, y + h))
    def bandana(s, c, dark):
        s.box(8, 0, 8, 8, c)                 # 정수리
        s.box(0, 8, 32, 3, c)                # 둘레
        s.box(0, 10, 32, 1, dark, 6)
        s.box(26, 11, 3, 4, dark)            # 뒤로 묶은 매듭
        for x in range(1, 32, 5): s.im.putpixel((x, 9), shade((225, 220, 205), s.r, 5))
    def patch(s):
        s.box(12, 11, 3, 3, (24, 22, 26), 4); s.box(8, 11, 8, 1, (24, 22, 26), 4)
    def stripes(s, a, b, top=20, rows=8):
        for j in range(rows): s.box(16, top + j, 24, 1, a if j // 2 % 2 else b, 8)
        for j in range(6): s.box(40, 20 + j, 16, 1, a if j // 2 % 2 else b, 8)
        s.box(20, 16, 8, 4, b, 8); s.box(44, 16, 4, 4, b, 8)
    def belt(s, c, buckle):
        s.box(16, 28, 24, 2, c); s.box(23, 28, 2, 2, buckle, 6)
    def trousers(s, c, rows=6): s.box(0, 20, 16, rows, c)
    def coat(s, c, trim, lining):
        s.box(16, 20, 24, 12, c); s.box(20, 16, 8, 4, c); s.box(28, 16, 8, 4, c)
        s.box(22, 20, 4, 12, lining); s.box(21, 20, 1, 12, trim, 8); s.box(26, 20, 1, 12, trim, 8)
        s.box(40, 20, 16, 9, c); s.box(40, 28, 16, 2, trim, 8); s.box(44, 16, 4, 4, trim, 8)
        s.box(0, 20, 16, 4, c); s.clear(5, 20, 2, 4)
        s.box(0, 27, 16, 5, (43, 33, 28)); s.box(0, 27, 16, 1, (66, 50, 40))
    def save(s, name): s.im.save(OUT / (name + '.png'))
hands = [((156, 42, 40), (112, 28, 30), (222, 214, 196), (58, 74, 110)), ((52, 78, 120), (36, 54, 88), (218, 208, 190), (132, 48, 44)), ((196, 146, 52), (148, 106, 36), (206, 198, 180), (70, 96, 72))]
for i, (cloth, dark, white, stripe) in enumerate(hands):
    s = Sheet(i); s.bandana(cloth, dark); s.stripes(white, stripe); s.belt((62, 44, 32), (200, 176, 96)); s.trousers((92, 80, 64) if i != 1 else (74, 70, 78))
    if i == 0: s.patch()
    s.save(f'deckhand_{i}')
for i, (cloth, dark, vest) in enumerate([((38, 48, 76), (26, 32, 54), (96, 62, 40)), ((92, 118, 134), (64, 86, 104), (78, 74, 86)), ((168, 92, 48), (122, 64, 34), (118, 94, 58))]):
    s = Sheet(20 + i); s.bandana(cloth, dark); s.box(16, 20, 24, 8, vest); s.box(20, 16, 16, 4, vest); s.clear(22, 20, 4, 8)
    s.box(16, 20, 1, 8, dark, 6); s.belt((46, 36, 30), (150, 150, 156)); s.trousers((70, 62, 56), 5); s.save(f'gunner_{i}')
for i, (coat, trim, lining) in enumerate([((112, 26, 32), (214, 174, 74), (226, 218, 200)), ((44, 66, 104), (206, 214, 222), (186, 200, 214)), ((54, 40, 66), (222, 178, 70), (212, 186, 140))]):
    s = Sheet(40 + i); s.coat(coat, trim, lining); s.belt((34, 26, 24), trim); s.patch(); s.save(f'captain_{i}')
# 삼각모: 모델의 상자 셋이 이 한 장을 나눠 쓴다
s = Sheet(60); s.box(0, 0, 64, 32, (32, 28, 34), 7)
for y in (11, 21): s.box(0, y, 64, 1, (208, 168, 72), 10)
s.save('captain_hat')
