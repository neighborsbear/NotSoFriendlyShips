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

# 물에 잠긴 해적: 해진 옷, 뼈에 낀 이끼와 따개비, 물속에서 빛나는 눈
def worn(s, n):
    """군데군데 해지고 물풀이 붙은 옷"""
    px = s.im.load()
    for _ in range(n):
        x, y = s.r.randrange(64), s.r.randrange(32)
        if not px[x, y][3]: continue
        if s.r.random() < 0.45: px[x, y] = (0, 0, 0, 0)
        else:
            for j in range(y, min(32, y + s.r.randint(1, 3))):
                if px[x, j][3]: px[x, j] = shade((58, 104, 62), s.r, 14)
# 갑판원은 바닐라 드라운드의 얼굴과 겉살이 보이도록 바랜 두건과 허리띠, 어깨띠만 걸친다
s = Sheet(80); s.bandana((142, 58, 52), (96, 38, 38)); s.belt((58, 44, 34), (176, 158, 92))
for i in range(8): s.box(20 + i, 20 + i * 3 // 4, 1, 2, (196, 186, 158)); s.box(39 - i, 20 + i * 3 // 4, 1, 2, (196, 186, 158))
worn(s, 110); s.save('deckhand_3')
s = Sheet(81); s.bandana((36, 74, 70), (22, 48, 50)); s.box(16, 20, 24, 8, (70, 70, 52)); s.box(20, 16, 16, 4, (70, 70, 52)); s.clear(22, 20, 4, 8); s.belt((40, 40, 34), (110, 140, 130)); s.trousers((52, 62, 56), 5); worn(s, 240); s.save('gunner_3')
s = Sheet(82); s.coat((30, 72, 74), (142, 160, 88), (150, 164, 146)); s.belt((30, 34, 32), (142, 160, 88)); s.patch(); worn(s, 200); s.save('captain_3')
# 물에 잠긴 뼈의 옅은 물빛. 얼굴은 눈과 입이 보이게 둔다
s = Sheet(83)
for x in range(64):
    for y in range(32): s.im.putpixel((x, y), shade((38, 128, 128), s.r, 8)[:3] + (92,))
s.clear(32, 0, 32, 16)
s.save('drowned_bones')
# 뼈 위로 부풀어 오른 겉살: 이끼, 산호, 앵무조개 줄무늬 껍데기. 나머지는 비워 뼈가 보인다
MOSS, WEED, CORAL, PALE = (74, 122, 58), (46, 92, 62), (206, 92, 112), (226, 178, 170)
s = Sheet(85)
def clump(x, y, w, h, drip):
    """위는 빽빽하고 아래로 갈수록 갈래갈래 늘어지는 이끼"""
    for i in range(x, x + w):
        for j in range(y, min(y + h + s.r.randint(-1, drip), 32)): s.im.putpixel((i, j), shade(MOSS if s.r.random() < 0.65 else WEED, s.r, 14))
def coral(x, y):
    for i, j, c in ((1, 0, PALE), (0, 1, CORAL), (1, 1, CORAL), (2, 0, CORAL), (1, 2, CORAL)): s.im.putpixel((x + i, y + j), shade(c, s.r, 8))
def shell(x, y, w, h):
    """크림색 바탕에 붉은 갈색 물결 줄"""
    for i in range(w):
        for j in range(h): s.im.putpixel((x + i, y + j), shade((172, 84, 48) if (i + j // 2) % 3 == 0 else (236, 222, 194), s.r, 6))
clump(8, 0, 8, 8, 0)                                # 정수리
clump(0, 8, 8, 3, 3); clump(16, 8, 8, 3, 3); clump(24, 8, 8, 4, 3)
clump(8, 8, 3, 1, 1); clump(11, 8, 5, 1, 0)         # 이마는 눈 위까지만
coral(2, 9); coral(26, 10); coral(18, 12)
clump(20, 16, 8, 4, 0); clump(16, 20, 4, 3, 3); clump(20, 20, 4, 2, 3); clump(28, 20, 4, 4, 3); clump(32, 20, 8, 3, 4)
shell(25, 21, 3, 4); shell(35, 24, 4, 4); coral(21, 26); coral(33, 28)
clump(42, 16, 2, 2, 0); clump(40, 18, 8, 3, 3); s.box(41, 24, 1, 2, CORAL, 8); s.box(42, 25, 1, 1, PALE, 8); shell(44, 26, 2, 2)      # 팔 (2x12x2)
clump(0, 18, 8, 1, 2); clump(0, 27, 8, 2, 2); s.box(2, 22, 1, 2, CORAL, 8); s.box(3, 23, 1, 1, PALE, 8)                               # 다리
s.save('foundered_growth')
# 앵무조개 껍데기. 6x4와 4x6 상자를 겹쳐 둥글게 보이게 하므로, 겹치는 곳은 같은 그림을 쓴다
s = Sheet(86); CREAM, RUST, DARK = (238, 226, 200), (178, 86, 46), (112, 52, 34)
SPIRAL = (".RCRC.", "RCRCCR", "CRCCCC", "RCCDCC", "CCCDDK", ".CCCK.")
face = [[shade({'R': RUST, 'C': CREAM, 'D': DARK, 'K': (70, 44, 40)}.get(c, CREAM), s.r, 6) for c in row] for row in SPIRAL]
s.box(0, 0, 16, 6, CREAM, 6); s.box(0, 8, 12, 8, CREAM, 6)
for y in (2, 4): s.box(0, y, 2, 1, RUST, 8); s.box(8, y, 2, 1, RUST, 8)          # 옆 테두리
for x in (2, 7): s.box(x, 0, 1, 2, RUST, 8)
for x in (2, 4): s.box(x, 8, 1, 2, RUST, 8)                                       # 윗 테두리
for y in range(6):
    for x in range(6):
        if 0 < y < 5: s.im.putpixel((2 + x, 1 + y), face[y][x]); s.im.putpixel((15 - x, 1 + y), face[y][x])
        if 0 < x < 5: s.im.putpixel((1 + x, 10 + y), face[y][x]); s.im.putpixel((12 - x, 10 + y), face[y][x])
s.save('nautilus_growth')
s = Sheet(84)
for x in (9, 10, 13, 14): s.im.putpixel((x, 12), (90, 235, 220, 255) if x in (10, 13) else (40, 170, 170, 255))
s.save('drowned_skull_eyes')

# 심해활: 푸른 녹이 슨 구리 활대, 금 손잡이, 물빛 시위
import math
def bow(name, bend, nock):
    im, px = Image.new('RGBA', (16, 16)), {}
    tip, foot, crest = (14.2 - bend * 0.3, 1.2 + bend * 0.7), (1.2 + bend * 0.7, 14.2 - bend * 0.3), (1.2 + bend * 0.2, 1.2 + bend * 0.2)
    curve = lambda t: tuple((1 - t) ** 2 * foot[i] + 2 * t * (1 - t) * crest[i] + t * t * tip[i] for i in (0, 1))
    def line(a, b, c, c2):
        n = int(max(abs(a[0] - b[0]), abs(a[1] - b[1])) + 0.5)
        for k in range(n + 1): px[round(a[0] + (b[0] - a[0]) * k / n), round(a[1] + (b[1] - a[1]) * k / n)] = c if k % 3 else c2
    end = nock or tuple((foot[i] + tip[i]) / 2 for i in (0, 1))
    line(foot, end, (150, 226, 222), (96, 178, 186)); line(end, tip, (150, 226, 222), (96, 178, 186))
    for k in range(61):
        x, y = curve(k / 60)
        for dx, dy, c in ((1, 1, (18, 58, 62)), (0, 0, (62, 152, 132)), (-1, 0, (32, 92, 90)), (0, -1, (32, 92, 90))):
            p = round(x + dx * 0.8), round(y + dy * 0.8)
            if c == (62, 152, 132) or px.get(p, (0,))[0] != 62: px[p] = c
    for k in (9, 10, 50, 51): px[tuple(round(v) for v in curve(k / 60))] = (222, 104, 122)          # 산호
    for k in range(27, 34):
        x, y = curve(k / 60); px[round(x), round(y)] = (236, 192, 82); px[round(x + 0.8), round(y + 0.8)] = (160, 112, 40)
    px[tuple(round(v) for v in tip)] = px[tuple(round(v) for v in foot)] = (236, 192, 82)
    if nock:
        a = nock[0]
        for k in range(int(a), max(0, int(a) - 11), -1): px[k, k] = (170, 128, 70) if k % 2 else (120, 84, 44)
        h = max(0, int(a) - 11)
        for p, c in (((h, h), (255, 255, 255)), ((h + 1, h), (206, 214, 214)), ((h, h + 1), (206, 214, 214))): px[p] = c
    for (x, y), c in px.items():
        if 0 <= x < 16 and 0 <= y < 16: im.putpixel((x, y), c + (255,))
    out = OUT.parent / 'item'; out.mkdir(exist_ok=True); im.save(out / (name + '.png'))
bow('fathom_bow', 0, None); bow('fathom_bow_pulling_0', 0.8, (10, 10)); bow('fathom_bow_pulling_1', 1.4, (11, 11)); bow('fathom_bow_pulling_2', 2, (12, 12))

# 금화 더미: 겹쳐 쌓인 동전
def pile():
    r = random.Random(5); im = Image.new('RGBA', (16, 16), (196, 138, 40, 255))
    coin = ('.###.', '#####', '#####', 'ddddd', '.ddd.')
    spots = [(x * 5 + (y % 2) * 3 + r.randint(0, 1), y * 4 + r.randint(0, 1)) for y in range(4) for x in range(3)]; r.shuffle(spots)
    for x, y in spots:
        lit = r.choice(((250, 206, 76), (244, 196, 66), (252, 214, 92)))
        for dy, row in enumerate(coin):
            for dx, c in enumerate(row):
                if c != '.': im.putpixel(((x + dx) % 16, (y + dy) % 16), ((214, 156, 48) if c == 'd' else (255, 236, 150) if (dx, dy) in ((1, 0), (2, 0), (0, 1)) else (228, 174, 56) if (dx, dy) == (2, 1) else lit) + (255,))
    out = OUT.parent / 'block'; out.mkdir(exist_ok=True); im.save(out / 'coin_pile.png')
pile()
# 낡은 해도: 말린 양끝, 물때, 붉은 가위표
def chart():
    rows = ['................', '..oooooooooooo..', '.obbbbbbbbbbbbo.', '.odddddddddddd o'.replace(' ', ''), '..olllllllllo...', '..ollwlllllllo..', '..olwwllrlrllo..', '..ollwlllrlllo..', '...olllkrlrllo..', '..ollkkllllllo..', '..olkllllwwllo..', '..ollllllwwlo...', '.obbbbbbbbbbbbo.', '.oddddddddddddo.', '..oooooooooooo..', '................']
    key = {'o': (74, 48, 28), 'b': (214, 186, 132), 'd': (160, 122, 74), 'l': (196, 166, 112), 'w': (96, 150, 142), 'r': (186, 50, 40), 'k': (96, 66, 40)}
    im = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        for x, c in enumerate(row[:16]):
            if c in key: im.putpixel((x, y), key[c] + (255,))
    im.save(OUT.parent / 'item' / 'weathered_chart.png')
chart()
