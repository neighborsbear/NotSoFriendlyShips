"""심해 왕궁을 짓는다. 97x43x97이고 구조물 파일 열여섯 개로 나눈다. 바닥은 18번째 층(y=17)이다. 안에 무엇이 있는지는 게임에서 찾을 것."""
import gzip, math, pathlib, random, struct
OUT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources/data/notsofriendlyships/structure/fathom_palace'
R, F, TOP = 48, 17, 43
rnd = random.Random(2027)
B, E = {}, []          # (x, y, z) -> (이름, 속성, 블록 데이터), 가운데가 0, 바닥이 0
def put(x, y, z, name, data=None, **props):
    if abs(x) <= R and abs(z) <= R and -F <= y < TOP - F: B[x, y, z] = (name, tuple(sorted(props.items())), data)
def any_of(*names): return rnd.choice(names)
def brick(): return any_of('prismarine_bricks', 'prismarine_bricks', 'prismarine_bricks', 'prismarine')
def dark(): return any_of('dark_prismarine', 'dark_prismarine', 'dark_prismarine', 'prismarine_bricks')
def white(): return any_of('calcite', 'smooth_quartz', 'smooth_quartz', 'polished_diorite', 'quartz_bricks')
def copper(): return any_of('waxed_oxidized_cut_copper', 'waxed_oxidized_cut_copper', 'waxed_oxidized_copper', 'waxed_weathered_cut_copper')
def box(x0, y0, z0, x1, y1, z1, make, **props):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(y0, y1 + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1): put(x, y, z, make() if callable(make) else make, **props)
def flood(*a): box(*a, 'water', level='0')
def water(x, y, z): put(x, y, z, 'water', level='0')
def is_water(x, y, z): return B.get((x, y, z), ('',))[0] == 'water'
WET = {'waterlogged': 'true'}
S = lambda v: ('s', v)
def coins(x, y, z, n): put(x, y, z, 'notsofriendlyships:coin_pile', layers=str(max(1, min(8, n))), waterlogged='true')
def chest(x, y, z, table, facing='south'): put(x, y, z, 'chest', {'id': S('minecraft:chest'), 'LootTable': S('notsofriendlyships:' + table)}, facing=facing, type='single', **WET)
def pot(x, y, z, full=None):
    if full is None: full = rnd.random() < 0.4
    put(x, y, z, 'decorated_pot', {'id': S('minecraft:decorated_pot'), **({'LootTable': S('notsofriendlyships:palace/trinket')} if full else {})}, cracked='false', facing=any_of('north', 'south', 'east', 'west'), **WET)
def barrel(x, y, z): put(x, y, z, 'barrel', {'id': S('minecraft:barrel'), 'LootTable': S('notsofriendlyships:palace/stores')}, facing='up', open='false')
def nest(x, y, z, mob):
    rule = ('c', {'min_inclusive': ('i', 0), 'max_inclusive': ('i', 11)})
    data = ('c', {'entity': ('c', {'id': S(mob)}), 'custom_spawn_rules': ('c', {'block_light_limit': rule, 'sky_light_limit': ('c', {'min_inclusive': ('i', 0), 'max_inclusive': ('i', 15)})})})
    put(x, y, z, 'spawner', {'id': S('minecraft:mob_spawner'), 'SpawnData': data, 'SpawnPotentials': ('l', [('c', {'weight': ('i', 1), 'data': data})]), 'Delay': ('h', 60), 'MinSpawnDelay': ('h', 300), 'MaxSpawnDelay': ('h', 900),
        'SpawnCount': ('h', 2), 'MaxNearbyEntities': ('h', 5), 'RequiredPlayerRange': ('h', 14), 'SpawnRange': ('h', 4)})
DROWNED, FOUNDERED = 'minecraft:drowned', 'notsofriendlyships:foundered'
def mob(id, x, y, z): E.append((id, x, y, z))
def coral(x, y, z):
    kind = any_of('fire', 'brain', 'horn', 'tube', 'bubble')
    put(x, y, z, kind + any_of('_coral', '_coral_fan'), **WET)
def hoard(cx, cz, y0, r, h, inside, chests=()):
    """금화를 산처럼 쌓는다. 안쪽에 금 블록이 섞여 있고 상자가 비탈에 박혀 있다"""
    top = {}
    for x in range(cx - r, cx + r + 1):
        for z in range(cz - r, cz + r + 1):
            if not inside(x, z): continue
            v = int(8 * (h * (1 - math.hypot(x - cx, z - cz) / (r + 0.6)) + rnd.uniform(-0.35, 0.35)))
            if v <= 0: continue
            for j in range(v // 8 + (v % 8 > 0)):
                if not is_water(x, y0 + j, z): break
                full = v - 8 * j >= 8
                if full and rnd.random() < 0.05: put(x, y0 + j, z, any_of('gold_block', 'raw_gold_block'))
                else: coins(x, y0 + j, z, v - 8 * j)
                top[x, z] = y0 + j
    for x, z, kind, side in chests:
        y = top.get((x, z), y0)
        for up in range(1, 3):
            if not is_water(x, y + up, z): water(x, y + up, z)
        if kind == 'pot': pot(x, y, z, True)
        elif kind == 'gold': put(x, y, z, 'gold_block')
        else: chest(x, y, z, kind, side)
    return top

# ---- 터: 가운데 섬, 물길, 바깥 고리
for x in range(-R, R + 1):
    for z in range(-R, R + 1):
        d = math.hypot(x, z)
        if d > 47.6: continue
        for y in range(1, 15): water(x, y, z)
        for y in range(-3, 1): put(x, y, z, any_of('prismarine', 'stone_bricks', 'mossy_stone_bricks', 'tuff_bricks') if y < 0 else brick())
        if 28.5 <= d < 34.5:
            for y in (0, -1): water(x, y, z)
            put(x, -2, z, any_of('sand', 'sand', 'gravel'))
            r = rnd.random()
            if r < 0.28: put(x, -1, z, 'seagrass')
            elif r < 0.36: coral(x, -1, z)
        elif d >= 34.5:
            put(x, 0, z, 'dark_prismarine' if d < 35.5 or d > 46.6 else brick())
            if rnd.random() < 0.08: put(x, 0, z, 'sand'); put(x, 1, z, 'seagrass')
        else: put(x, 0, z, 'dark_prismarine' if 27.5 <= d else any_of('smooth_sandstone', 'smooth_sandstone', 'cut_sandstone') if (x + z) % 4 else 'waxed_oxidized_cut_copper')
# 네 방향 다리. 하나는 끊겼다
for s in (-1, 1):
    for d in range(27, 37):
        for w in range(-2, 3):
            for x, z, gone in ((w, s * d, False), (s * d, w, s < 0 and 30 <= d + w % 2 <= 33)):
                if gone: continue
                put(x, 0, z, 'dark_prismarine' if abs(w) == 2 else 'smooth_quartz'); put(x, -1, z, 'prismarine_bricks')
                if abs(w) == 2 and d % 3 == 0: put(x, 1, z, 'prismarine_wall', **WET)

def column(x, z, h, whole=True, y=1):
    """홈이 팬 기둥. 부러진 것은 위가 들쭉날쭉하다"""
    put(x, y, z, 'chiseled_quartz_block')
    for j in range(1, h): put(x, y + j, z, 'quartz_pillar', axis='y')
    if whole: put(x, y + h, z, 'chiseled_quartz_block')
    elif rnd.random() < 0.6: put(x, y + h, z, 'quartz_slab', type='bottom', **WET)
    if rnd.random() < 0.4: put(x, y + rnd.randrange(1, h), z, 'calcite')

# 바깥 고리의 기둥 스물넷
ring, N = [], 24
for i in range(N):
    a = (i + 0.5) * math.tau / N
    x, z = round(45 * math.cos(a)), round(45 * math.sin(a)); whole = i % 8 not in (2, 3, 4) and i not in (9, 16)
    h = 10 if whole else rnd.randint(3, 7); column(x, z, h, whole); ring.append((x, z, whole))
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)): put(x + dx, 1, z + dz, 'quartz_slab', type='bottom', **WET)
    if not whole:
        dx, dz = (1, 0) if abs(x) < abs(z) else (0, 1); s = -1 if (x if dx else z) > 0 else 1
        for j in range(2, 2 + rnd.randint(3, 5)): put(x + dx * j * s, 1, z + dz * j * s, 'quartz_pillar', axis='x' if dx else 'z')
for i in range(N):
    (x0, z0, a), (x1, z1, b) = ring[i], ring[(i + 1) % N]
    if not (a and b): continue
    n = max(abs(x1 - x0), abs(z1 - z0)) * 2
    for j in range(n + 1):
        x, z = round(x0 + (x1 - x0) * j / n), round(z0 + (z1 - z0) * j / n); put(x, 12, z, white()); put(x, 13, z, copper())
    put(round((x0 + x1) / 2), 11, round((z0 + z1) / 2), 'sea_lantern')

# ---- 왕궁 본체
Y, C1, Y2, C2 = 4, 10, 11, 17          # 1층 바닥 위, 1층 천장, 2층 바닥 위, 2층 천장
for y, w, l in ((1, 20, 22), (2, 19, 21), (3, 18, 20)):
    for x in range(-w, w + 1):
        for z in range(-l, l + 1): put(x, y, z, 'smooth_quartz' if abs(x) == w or abs(z) == l else brick())
for x in range(-17, 18):
    for z in range(-19, 20): put(x, 3, z, 'dark_prismarine' if (x // 2 + z // 2) % 2 else 'prismarine_bricks')
flood(-18, Y, -20, 18, C2 + 8, 20)
for z in range(-19, 20):                # 바깥벽
    for x in range(-15, 16):
        if abs(x) == 15 or z in (-17, 17):
            if abs(z) <= 17:
                for y in range(Y, C2 + 1): put(x, y, z, 'chiseled_sandstone' if y in (C1, C2) else 'waxed_oxidized_copper' if y == Y else white())
for z in range(-19, 20, 4):             # 둘레 기둥
    for x in (-17, 17): column(x, z, 13, True, Y)
for x in (-13, -9, -4, 4, 9, 13):
    for z in (-19, 19): column(x, z, 13, True, Y)
for s in (-1, 1):                       # 앞뒤의 창
    for x in (-11, -6, 6, 11):
        for y in (Y + 2, Y + 3, Y + 4, Y2 + 2, Y2 + 3, Y2 + 4): put(x, y, 17 * s, 'light_blue_stained_glass')
box(-2, Y, 17, 2, Y + 6, 17, 'water', level='0')
for x in (-3, 3): put(x, Y + 5, 18, 'sea_lantern')
# 가운데 넓은 홀(두 층 높이)과 양쪽 날개의 방들
ZS = (-17, -9, -1, 8, 17)
for s in (-1, 1):
    for y in range(Y, C2 + 1):
        for z in range(-17, 18): put(s * 7, y, z, 'chiseled_sandstone' if y == C1 else white())
        for z in ZS[1:-1]:
            for x in range(8, 15): put(s * x, y, z, white())
    for x in range(8, 15):
        for z in range(-16, 17): put(s * x, C1, z, 'smooth_quartz' if (x + z) % 5 else 'waxed_oxidized_cut_copper')
def door(x0, z0, x1, z1, y, h=3): flood(x0, y, z0, x1, y + h - 1, z1)
hole = lambda x, z: flood(x, C1, z, x + 1, C1, z + 1)
# 1층: 홀에서 바로 들어가는 방은 몇 안 되고, 나머지는 옆방을 거친다
door(7, 11, 7, 12, Y); door(-7, 3, -7, 4, Y); door(7, -5, 7, -5, Y); door(-7, -13, -7, -13, Y, 2)
door(11, 8, 12, 8, Y); door(10, -9, 10, -9, Y, 2); door(-11, 8, -10, 8, Y); door(-12, -1, -12, -1, Y, 2)
hole(13, 1); hole(-9, -15); hole(-13, 14)
# 2층: 홀을 내려다보는 아치
for s in (-1, 1):
    for z in (-13, -12, -5, -4, 3, 4, 12, 13): flood(s * 7, Y2 + (1 if z % 2 else 1), z, s * 7, Y2 + 3, z)
door(10, 8, 11, 8, Y2); door(-11, -1, -10, -1, Y2); door(12, -9, 12, -9, Y2, 2); door(-12, -9, -11, -9, Y2)
# 창
for s in (-1, 1):
    for z in (-13, -5, 4, 12):
        for y0 in (Y + 2, Y2 + 2):
            if rnd.random() < 0.8:
                for z1 in (z, z + 1):
                    for y in range(y0, y0 + 3): put(s * 15, y, z1, 'light_blue_stained_glass' if rnd.random() < 0.6 else 'water', **({'level': '0'} if False else {}))
for k, v in list(B.items()):
    if v[0] == 'water' and not v[1]: water(*k)
# 지붕. 앞쪽 한 귀퉁이는 무너졌다
broken = lambda x, z: math.hypot(x - 11, z - 9) < 6 + rnd.random() * 1.6
for x in range(-18, 19):
    for z in range(-20, 21):
        if abs(x) >= 15 or abs(z) >= 17: put(x, C2 + 1, z, white())
        elif not broken(x, z): put(x, C2, z, 'smooth_quartz' if (x + z) % 5 else 'waxed_oxidized_cut_copper')
        else: water(x, C2, z)
for k in range(0, 19):
    y = C2 + 2 + k // 3
    for z in range(-20, 21):
        for s in ((-1, 1) if k < 18 else (1,)):
            x = s * (18 - k)
            if broken(x, z): continue
            if k % 3 == 0: put(x, y, z, 'waxed_oxidized_cut_copper_slab', type='bottom', **WET)
            else: put(x, y, z, copper())
    for x in range(-(17 - k), 18 - k):
        for z in (-19, 19): put(x, y, z, 'gold_block' if abs(x) < 2 and k == 7 else white())
for z in (-20, 20): put(0, C2 + 8, z, 'waxed_oxidized_copper')
for _ in range(34):
    x, z = 11 + rnd.randint(-4, 4), 10 + rnd.randint(-5, 5)
    if is_water(x, Y2, z) and B[x, C1, z][0] != 'water': put(x, Y2, z, any_of('waxed_oxidized_cut_copper', 'smooth_quartz', 'calcite', 'prismarine'))

# 바다 신의 상: 왕관과 삼지창
def statue(x, z, y, s=1):
    box(x - 1, y, z - 1, x + 1, y, z + 1, 'dark_prismarine')
    box(x - 1, y + 1, z, x + 1, y + 2, z, 'waxed_oxidized_copper'); box(x - 1, y + 3, z, x + 1, y + 4, z, 'waxed_weathered_copper')
    put(x, y + 5, z, 'waxed_weathered_cut_copper'); put(x, y + 6, z, 'gold_block' if s else 'waxed_oxidized_copper')
    put(x - 2, y + 4, z, 'waxed_weathered_copper'); put(x - 2, y + 3, z + 1, 'waxed_weathered_copper')
    rod = lambda dx, j: put(x - 2 + dx, y + j, z + 2, 'lightning_rod', facing='up', powered='false', **WET)
    for j in (0, 1, 2, 4, 6, 7): rod(0, j)
    put(x - 2, y + 3, z + 2, 'waxed_weathered_copper')
    for dx in (-1, 0, 1): put(x - 2 + dx, y + 5, z + 2, 'waxed_oxidized_cut_copper')
    for dx in (-1, 1): rod(dx, 6)
for x in (-9, 9): statue(x, 26, 1, 0)

# 홀: 두 줄 기둥, 가운데 금빛 길, 안쪽 단 위의 옥좌와 큰 상
for z in range(-7, 16, 5):
    for x in (-5, 5): column(x, z, 12, True, Y)
    for x in (-5, 5): put(x, Y + 7, z, 'sea_lantern')
for z in range(-10, 17):
    for x in (-1, 0, 1): put(x, 3, z, any_of('waxed_cut_copper', 'waxed_exposed_cut_copper') if x else any_of('gold_block', 'waxed_cut_copper', 'waxed_cut_copper'))
box(-6, Y, -16, 6, Y, -11, dark); box(-5, Y + 1, -16, 5, Y + 1, -12, 'smooth_quartz')
statue(0, -15, Y + 2, 1); box(-1, Y + 9, -15, 1, Y + 9, -15, 'gold_block'); put(0, Y + 10, -15, 'gold_block')
put(0, Y + 2, -12, 'gold_block'); put(-1, Y + 2, -12, 'quartz_stairs', facing='west', half='bottom', shape='straight', **WET); put(1, Y + 2, -12, 'quartz_stairs', facing='east', half='bottom', shape='straight', **WET)
chest(-5, Y + 2, -13, 'temple/offering'); chest(5, Y + 2, -15, 'temple/offering')
for x, z, n in ((-4, -13, 6), (-5, -14, 8), (-4, -14, 3), (4, -13, 4), (5, -13, 7), (4, -15, 5), (5, -14, 3), (3, -12, 2), (-3, -12, 1)): coins(x, Y + 2, z, n)
for x, z in ((-6, 15), (6, 15), (-6, -9), (6, -9), (-6, 5)): pot(x, Y, z)
nest(0, Y + 1, -14, DROWNED)

# 날개의 방 열여섯. (줄, 층) 순서로 저마다 다르다
def cell(s, i, up): return s, ZS[i] + 1, ZS[i + 1] - 1, (Y2 if up else Y)
def shelf(s, z0, z1, y, h=3):
    for z in range(z0, z1 + 1):
        for j in range(h):
            if is_water(s * 14, y + j, z): put(s * 14, y + j, z, any_of('bookshelf', 'bookshelf', 'bookshelf', 'dark_prismarine'))
def scatter(s, z0, z1, y, n, *what):
    for _ in range(n):
        x, z = s * rnd.randint(8, 14), rnd.randint(z0, z1)
        if is_water(x, y, z) and not is_water(x, y - 1, z): what[rnd.randrange(len(what))](x, y, z)
drop = lambda x, y, z: coins(x, y, z, rnd.randint(1, 3))
# 1층 오른쪽: 창고, 부엌, 욕실, 무기고
s, a, b, y = cell(1, 3, False)
for x, z in ((14, 9), (14, 10), (13, 9), (14, 16), (13, 16), (14, 15), (8, 16)): barrel(x, y, z)
barrel(14, y + 1, 9); barrel(14, y + 1, 16); scatter(s, a, b, y, 6, pot); mob(DROWNED, 10, y, 13)
s, a, b, y = cell(1, 2, False)
box(9, y, 3, 11, y, 4, 'smooth_quartz_slab', type='top', **WET); put(14, y, 5, 'smoker', facing='west', lit='false'); put(14, y, 6, 'cauldron'); barrel(14, y, 7); pot(9, y + 1, 3, False); scatter(s, a, b, y, 4, pot, drop)
s, a, b, y = cell(1, 1, False)
flood(9, 2, -7, 13, 3, -3); box(9, 1, -7, 13, 1, -3, 'waxed_oxidized_cut_copper')
for _ in range(12): coral(rnd.randint(9, 13), 2, rnd.randint(-7, -3))
chest(13, 2, -7, 'temple/offering', 'west'); mob(DROWNED, 10, y, -4); put(14, y + 3, -5, 'sea_lantern')
s, a, b, y = cell(1, 0, False)
for z in (-15, -12): put(14, y, z, 'waxed_copper_block'); put(14, y + 1, z, 'lightning_rod', facing='up', powered='false', **WET)
put(9, y, -15, 'anvil', facing='north'); put(11, y, -16, 'smithing_table'); chest(12, y, -16, 'palace/armory'); chest(8, y, -10, 'palace/armory', 'east'); mob(FOUNDERED, 11, y, -13); scatter(s, a, b, y, 3, pot)
# 1층 왼쪽: 뜰, 식당, 서재, 사당
s, a, b, y = cell(-1, 3, False)
for x in range(-14, -7):
    for z in range(a, b + 1): put(x, 3, z, any_of('sand', 'moss_block', 'sand')) if (x, z) not in ((-13, 14), (-12, 14)) else None
for _ in range(26):
    x, z = -rnd.randint(8, 14), rnd.randint(a, b)
    if is_water(x, y, z): coral(x, y, z) if rnd.random() < 0.6 else put(x, y, z, 'sea_pickle', pickles=str(rnd.randint(1, 4)), **WET)
chest(-14, y, 9, 'palace/stores', 'east')
s, a, b, y = cell(-1, 2, False)
box(-12, y, 2, -10, y, 5, 'dark_prismarine_slab', type='top', **WET)
for z in (2, 4, 5): pot(-11, y + 1, z, z == 4)
scatter(s, a, b, y, 5, drop, pot); mob(DROWNED, -9, y, 6)
s, a, b, y = cell(-1, 1, False)
shelf(-1, a, b, y); 
for z in (-8, -6, -4): box(-12, y, z, -10, y + 2, z, 'bookshelf')
chest(-14, y, -5, 'palace/study', 'east'); water(-13, y, -5); put(-8, y, -2, 'lectern', facing='west', has_book='false', powered='false'); mob(FOUNDERED, -9, y, -7)
s, a, b, y = cell(-1, 0, False)
put(-13, y, -13, 'gold_block'); put(-13, y + 1, -13, 'sea_lantern'); chest(-13, y, -12, 'temple/offering', 'east'); chest(-13, y, -14, 'palace/stores', 'east')
for x, z in ((-14, -15), (-14, -11), (-12, -10)): put(x, y, z, 'amethyst_block'); put(x, y + 1, z, 'amethyst_cluster', facing='up', **WET)
scatter(s, a, b, y, 4, drop)
# 2층 오른쪽: 무너진 방, 침실, 금고, 작업실
s, a, b, y = cell(1, 3, True); chest(14, y, 16, 'temple/offering', 'west'); mob(FOUNDERED, 10, y, 15)
s, a, b, y = cell(1, 2, True)
for z in (3, 4): put(14, y, z, 'white_wool'); put(13, y, z, 'cyan_wool'); put(12, y, z, 'cyan_wool')
chest(14, y, 5, 'palace/stores', 'west'); scatter(s, a, b, y, 4, pot, drop); mob(DROWNED, 9, y, 6)
s, a, b, y = cell(1, 1, True)              # 금화가 구석에서 쏟아진 방
hoard(14, -8, y, 7, 5, lambda x, z: 8 <= x <= 14 and -8 <= z <= -2, ((14, -7, 'temple/offering', 'west'), (11, -8, 'pot', ''), (13, -4, 'pot', '')))
mob(FOUNDERED, 9, y, -3)
s, a, b, y = cell(1, 0, True)
put(9, y, -16, 'cartography_table'); put(10, y, -16, 'loom', facing='south'); chest(14, y, -16, 'palace/study', 'west'); shelf(1, -14, -11, y, 2); mob(FOUNDERED, 11, y, -13)
# 2층 왼쪽: 전망방, 별의 방, 왕의 침실, 숨은 다락
s, a, b, y = cell(-1, 3, True)
chest(-8, y, 16, 'palace/stores'); scatter(s, a, b, y, 7, pot, drop); mob(DROWNED, -10, y, 12)
s, a, b, y = cell(-1, 2, True)
for x, z in ((-13, 1), (-9, 2), (-11, 4), (-13, 6), (-9, 7)): put(x, C2, z, 'sea_lantern')
put(-11, y, 3, 'lodestone'); chest(-14, y, 7, 'palace/study', 'east'); scatter(s, a, b, y, 4, drop)
s, a, b, y = cell(-1, 1, True)
for z in (-6, -5, -4): put(-14, y, z, 'white_wool'); put(-13, y, z, 'purple_wool'); put(-12, y, z, 'purple_wool')
chest(-14, y, -7, 'temple/offering', 'east'); chest(-14, y, -3, 'palace/armory', 'east'); put(-14, y + 3, -5, 'gold_block'); scatter(s, a, b, y, 5, drop, pot); nest(-11, y, -7, FOUNDERED)
s, a, b, y = cell(-1, 0, True); chest(-14, y, -16, 'palace/study', 'east'); scatter(s, a, b, y, 5, pot); mob(FOUNDERED, -12, y, -13)

# ---- 지하: 고리 모양 회랑의 방 여덟과 가운데 큰 방
G, T = -14, -3                              # 바닥, 천장 아래
box(-24, -F, -24, 24, -1, 24, dark)
def cellar(x0, z0, x1, z1, y1=T - 5): flood(x0, G + 1, z0, x1, y1, z1)
cellar(-9, -9, 9, 9, T)
for x0, z0, x1, z1 in ((-22, -22, -12, -12), (-9, -22, 9, -12), (12, -22, 22, -12), (12, -9, 22, 9), (12, 12, 22, 22), (-9, 12, 9, 22), (-22, 12, -12, 22), (-22, -9, -12, 9)): cellar(x0, z0, x1, z1)
g = G + 1
def cut(x0, z0, x1, z1, h=3): flood(x0, g, z0, x1, g + h - 1, z1)
cut(-11, -18, -10, -16); cut(10, -17, 11, -16); cut(16, -11, 18, -10); cut(15, 10, 16, 11); cut(-18, -11, -17, -10, 2); cut(-17, 10, -15, 11)
cut(10, 17, 11, 18, 2); cut(-1, 10, 1, 11, 4)            # 남쪽 회랑으로만 큰 방에 든다. 서쪽은 막다른 길처럼 보인다
box(-11, g, 14, -10, g + 1, 15, 'cracked_stone_bricks'); 
for x0, z0, x1, z1 in ((-22, -22, -12, -12), (12, -22, 22, -12), (12, 12, 22, 22), (-22, 12, -12, 22)):
    for x in (x0, x1):
        for z in (z0, z1): box(x, g, z, x, T - 5, z, 'quartz_pillar', axis='y')
    put((x0 + x1) // 2, T - 5, (z0 + z1) // 2, 'sea_lantern')
for x, z in ((-6, -17), (6, -17), (-6, 17), (6, 17), (17, -5), (17, 5), (-17, -5), (-17, 5)): put(x, T - 5, z, 'sea_lantern')
for z in range(-6, 7, 4):
    for x in (15, 19, -15, -19): box(x, g, z, x, T - 5, z, 'quartz_pillar', axis='y')
def strew(x0, z0, x1, z1, n, *what):
    for _ in range(n):
        x, z = rnd.randint(x0, x1), rnd.randint(z0, z1)
        if is_water(x, g, z): what[rnd.randrange(len(what))](x, g, z)
rubble = lambda x, y, z: put(x, y, z, any_of('cracked_stone_bricks', 'prismarine', 'mossy_stone_bricks'))
weed = lambda x, y, z: put(x, y, z, 'sea_pickle', pickles=str(rnd.randint(1, 3)), **WET)
strew(-9, -22, 9, -12, 16, rubble, pot, weed); strew(12, -9, 22, 9, 16, rubble, drop, weed); strew(-22, -9, -12, 9, 16, rubble, pot, weed); strew(-9, 12, 9, 22, 14, drop, weed)
mob(DROWNED, 5, g, -15); mob(FOUNDERED, 17, g, 0); mob(DROWNED, -17, g, 3); mob(FOUNDERED, -5, g, 18); mob(FOUNDERED, 5, g, 16)
# 구석방 넷: 저장고, 감옥, 묘실, 금화 방
for x, z in ((14, -21), (15, -21), (21, -21), (21, -14), (20, -21), (13, -13)): barrel(x, g, z)
barrel(21, g + 1, -21); chest(17, g, -21, 'palace/stores'); strew(13, -21, 21, -13, 6, pot); mob(DROWNED, 16, g, -15)
for z in (-20, -16): box(-22, g, z, -18, T - 5, z, 'dark_prismarine')
for z in range(-21, -12):
    if z not in (-20, -16) and is_water(-18, g, z): box(-18, g, z, -18, T - 5, z, 'waxed_oxidized_copper_grate', **WET)
flood(-18, g, -18, -18, g + 1, -18); chest(-21, g, -18, 'palace/armory', 'east'); chest(-21, g, -14, 'palace/stores', 'east'); mob(DROWNED, -20, g, -17); nest(-14, g, -20, DROWNED)
for x in (14, 17, 20):
    for z0 in (14, 19): box(x, g, z0, x, g, z0 + 1, 'polished_diorite'); put(x, g + 1, z0, 'quartz_slab', type='bottom', **WET); put(x, g + 1, z0 + 1, 'quartz_slab', type='bottom', **WET)
chest(17, g, 21, 'temple/offering', 'north'); chest(21, g, 17, 'palace/armory', 'west'); nest(17, g, 17, FOUNDERED)
hoard(-21, 21, g, 9, 5, lambda x, z: -22 <= x <= -12 and 12 <= z <= 22, ((-19, 20, 'temple/offering', 'east'), (-21, 17, 'temple/offering', 'north'), (-16, 21, 'pot', ''), (-20, 15, 'pot', '')))
mob(FOUNDERED, -14, g, 14)
# 가운데 큰 방: 금화의 산
for x in (-9, 9):
    for z in range(-9, 10, 6):
        box(x, g, z, x, T, z, 'quartz_pillar', axis='y'); put(x, T - 3, z, 'sea_lantern'); put(x, T, z, 'gold_block')
for x in (-4, 4):
    for z in (-6, 0, 6): put(x, T, z, 'sea_lantern')
peak = hoard(0, -1, g, 10, 9, lambda x, z: abs(x) <= 9 and abs(z) <= 9, ((-3, 2, 'temple/vault', 'south'), (4, 0, 'temple/vault', 'east'), (-5, -4, 'temple/offering', 'west'), (1, 5, 'temple/offering', 'south'), (3, -6, 'temple/vault', 'north'), (6, 4, 'pot', ''), (-7, 3, 'pot', ''), (-1, 7, 'pot', ''), (7, -3, 'pot', ''), (-2, -7, 'gold', ''), (2, 3, 'gold', '')))
nest(8, g + 5, 8, FOUNDERED); mob(FOUNDERED, 3, g + 3, 8); mob(FOUNDERED, -6, g + 3, 7); mob(DROWNED, 7, g + 3, -7)
# 내려가는 길: 옥좌 뒤의 수직 굴, 바깥 고리의 우물에서 오는 굴
flood(5, T - 5, -16, 6, Y + 1, -15); flood(5, T - 6, -16, 6, T - 5, -15)
put(5, Y + 1, -16, 'waxed_oxidized_copper_trapdoor', facing='south', half='top', open='false', powered='false', **WET); put(6, Y + 1, -16, 'waxed_oxidized_copper_trapdoor', facing='south', half='top', open='false', powered='false', **WET)
for x in (5, 6): put(x, Y + 1, -15, 'waxed_oxidized_copper_trapdoor', facing='north', half='top', open='false', powered='false', **WET)
water(5, Y + 2, -15); chest(4, Y + 2, -16, 'temple/offering')

# ---- 바깥 고리의 둥근 집 넷
def dome(cx, cz, ruined):
    for x in range(-7, 8):
        for z in range(-7, 8):
            d = math.hypot(x, z)
            if d > 6.7: continue
            put(cx + x, 0, cz + z, 'smooth_quartz' if d > 5.5 else 'dark_prismarine' if (x + z) % 2 else 'prismarine_bricks')
            for y in range(1, 14):
                r = 6.5 if y <= 6 else math.sqrt(max(0, 6.5 ** 2 - (y - 6) ** 2 * 0.98))
                shell = r - 1.1 < d <= r + 0.15 or (y > 6 and d <= r and y >= 12)
                if ruined and y > 4 and x * ruined > 1 + rnd.random() * 2 and z < 3: shell = False
                if y > 12: continue
                if shell: put(cx + x, y, cz + z, copper() if y > 6 else 'chiseled_sandstone' if y == 6 else white())
                elif d <= r: water(cx + x, y, cz + z)
    sx, sz = (-1 if cx > 0 else 1), (-1 if cz > 0 else 1)
    for y in range(1, 5):                # 안쪽으로 난 문
        for k in range(3, 8):
            for w in (-1, 0, 1):
                px, pz = cx + round(sx * k * 0.707) + (w if sx * sz < 0 else -w), cz + round(sz * k * 0.707) + w
                if math.hypot(px - cx, pz - cz) > 4.4: water(px, y, pz)
    put(cx, 12, cz, 'sea_lantern')
dome(29, 29, 0); dome(-29, 29, 1); dome(29, -29, -1); dome(-29, -29, 0)
# 산호 온실
for _ in range(60):
    x, z = 29 + rnd.randint(-5, 5), 29 + rnd.randint(-5, 5)
    if is_water(x, 1, z) and math.hypot(x - 29, z - 29) < 5: put(x, 0, z, 'sand'); coral(x, 1, z) if rnd.random() < 0.7 else put(x, 1, z, any_of('brain_coral_block', 'tube_coral_block', 'fire_coral_block'))
chest(29, 1, 29, 'temple/offering', 'north'); mob(DROWNED, 27, 2, 31)
# 별을 보던 집
box(-30, 1, 28, -28, 1, 30, 'waxed_cut_copper'); put(-29, 2, 29, 'lodestone'); put(-29, 3, 29, 'lightning_rod', facing='up', powered='false', **WET)
chest(-33, 1, 30, 'palace/study', 'east'); pot(-32, 1, 32); pot(-29, 1, 34, True); mob(FOUNDERED, -27, 1, 32)
# 곳간
for x, z in ((33, -30), (33, -29), (32, -32), (29, -34), (30, -34)): barrel(x, 1, z)
chest(28, 1, -34, 'palace/stores'); pot(33, 1, -27, True); mob(DROWNED, 30, 1, -30)
# 우물집: 지하 감옥방 옆으로 이어지는 굴
flood(-30, g, -30, -28, 0, -28)
for x in range(-31, -26):
    for z in range(-31, -26):
        if max(abs(x + 29), abs(z + 29)) == 2: put(x, 1, z, 'prismarine_wall', **WET); box(x, -F, z, x, -1, z, brick)
box(-31, -F, -31, -27, G, -27, brick)
box(-30, G, -27, -22, g + 3, -18, brick); flood(-29, g, -28, -28, g + 2, -20); flood(-29, g, -21, -23, g + 2, -20)
flood(-23, g, -21, -19, g + 1, -21)
chest(-32, 1, -31, 'palace/stores', 'east'); mob(FOUNDERED, -31, 1, -33)
# ---- 무너진 작은 집 여덟
for i in range(8):
    a = (i + 0.5) * math.tau / 8; cx, cz = round(40 * math.cos(a)), round(40 * math.sin(a)); tall = rnd.randint(3, 5)
    for x in range(-3, 4):
        for z in range(-3, 4):
            put(cx + x, 0, cz + z, 'dark_prismarine' if (x + z) % 2 else 'smooth_sandstone')
            if max(abs(x), abs(z)) < 3: water(cx + x, 1, cz + z); continue
            if (x == 0 and abs(cz) > abs(cx) and z * cz < 0) or (z == 0 and abs(cx) > abs(cz) and x * cx < 0): water(cx + x, 1, cz + z); water(cx + x, 2, cz + z); continue
            for y in range(1, max(1, tall + 1 - (0 if abs(x) == abs(z) else rnd.randint(0, 4)))): put(cx + x, y, cz + z, white())
    for _ in range(3): pot(cx + rnd.randint(-2, 2), 1, cz + rnd.randint(-2, 2))
    if i % 2 == 0: chest(cx, 1, cz, 'palace/stores' if i % 4 else 'temple/offering', any_of('north', 'south'))
    if i % 3 == 0: mob(any_of(DROWNED, FOUNDERED), cx, 2, cz)
    for _ in range(4): 
        x, z = cx + rnd.randint(-2, 2), cz + rnd.randint(-2, 2)
        if is_water(x, 1, z): coins(x, 1, z, rnd.randint(1, 2))
# 산호와 풀
for _ in range(520):
    a, d = rnd.random() * math.tau, rnd.choice((rnd.uniform(35, 47), rnd.uniform(23, 28))); x, z = round(math.cos(a) * d), round(math.sin(a) * d)
    if is_water(x, 1, z) and B[x, 0, z][0] not in ('sand', 'water', 'smooth_quartz') and min(abs(x), abs(z)) > 3:
        r = rnd.random()
        if r < 0.5: coral(x, 1, z)
        elif r < 0.75: put(x, 1, z, 'sea_pickle', pickles=str(rnd.randint(1, 3)), **WET)
        else: put(x, 1, z, any_of('prismarine', 'calcite', 'smooth_quartz'))
for x, z in ((0, 40), (4, 25), (-12, 24), (12, -25), (-25, 4)): mob(DROWNED, x, 1, z)

# 자리가 막힌 몹은 가까운 물로 옮긴다
for n, (i, x, y, z) in enumerate(E):
    near = sorted(((x + a, y + b, z + c) for a in range(-3, 4) for b in (0, 1, 2) for c in range(-3, 4)), key=lambda p: (abs(p[0] - x) + abs(p[2] - z) + 2 * (p[1] - y)))
    E[n] = (i, *next(p for p in near if is_water(*p) and is_water(p[0], p[1] + 1, p[2])))

# ---- 파일로
ID = {'b': 1, 'h': 2, 'i': 3, 'd': 6, 's': 8, 'l': 9, 'c': 10}
def text(s): s = s.encode(); return struct.pack('>H', len(s)) + s
def body(t, v):
    if t in 'bhid': return struct.pack({'b': '>b', 'h': '>h', 'i': '>i', 'd': '>d'}[t], v)
    if t == 's': return text(v)
    if t == 'l': return (b'\x0a' if not v else bytes([ID[v[0][0]]])) + struct.pack('>i', len(v)) + b''.join(body(*x) for x in v)
    return b''.join(bytes([ID[x[0]]]) + text(k) + body(*x) for k, x in v.items()) + b'\0'
full = lambda n: n if ':' in n else 'minecraft:' + n
CUT = ((0, 25), (25, 24), (49, 24), (73, 24))
def write(path, x0, nx, z0, nz):
    palette, blocks = {}, []
    here = lambda x, z: x0 <= x + R < x0 + nx and z0 <= z + R < z0 + nz
    for (x, y, z), (name, props, data) in sorted(((k, v) for k, v in B.items() if here(k[0], k[2])), key=lambda e: (e[0][1], e[0][2], e[0][0])):
        i = palette.setdefault((name, props), len(palette))
        entry = {'pos': ('l', [('i', x + R - x0), ('i', y + F), ('i', z + R - z0)]), 'state': ('i', i)}
        if data: entry['nbt'] = ('c', data)
        blocks.append(('c', entry))
    names = [('c', {'Name': S(full(n)), **({'Properties': ('c', {k: S(v) for k, v in p})} if p else {})}) for n, p in palette]
    mobs = [('c', {'pos': ('l', [('d', x + R - x0 + 0.5), ('d', float(y + F)), ('d', z + R - z0 + 0.5)]), 'blockPos': ('l', [('i', x + R - x0), ('i', y + F), ('i', z + R - z0)]), 'nbt': ('c', {'id': S(i), 'PersistenceRequired': ('b', 1)})}) for i, x, y, z in E if here(x, z)]
    root = {'DataVersion': ('i', 3955), 'size': ('l', [('i', nx), ('i', TOP), ('i', nz)]), 'palette': ('l', names), 'blocks': ('l', blocks), 'entities': ('l', mobs)}
    path.write_bytes(gzip.compress(b'\x0a\0\0' + body('c', root), mtime=0))
OUT.mkdir(parents=True, exist_ok=True)
for i, (x0, nx) in enumerate(CUT):
    for j, (z0, nz) in enumerate(CUT): write(OUT / f'{i}_{j}.nbt', x0, nx, z0, nz)

# ---- 살펴보기: 물길로 입구에서 닿지 못하는 상자와 몹이 없는지
seen, todo = {(0, 1, 40)}, [(0, 1, 40)]
soft = ('water', 'seagrass', 'sea_pickle', 'trapdoor', 'coral', 'coin_pile', 'grate')
while todo:
    x, y, z = todo.pop()
    for d in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
        p = x + d[0], y + d[1], z + d[2]
        if p in seen or p not in B: continue
        seen.add(p)
        n = B[p][0]
        if n == 'water' or any(k in n for k in ('seagrass', 'sea_pickle', 'trapdoor')) or 'coral' in n and 'block' not in n: todo.append(p)
kinds = {}
for p, v in B.items():
    if v[2]:
        kinds[v[0], str(v[2].get('LootTable', ('', ''))[1])] = kinds.get((v[0], str(v[2].get('LootTable', ('', ''))[1])), 0) + 1
        if p not in seen: print('닿지 못함', p, v[0])
for i, x, y, z in E:
    if not is_water(x, y, z): print('몹 자리가 막힘', i, (x, y, z), B.get((x, y, z), ('없음',))[0])
    elif (x, y, z) not in seen: print('몹에 닿지 못함', i, (x, y, z))
print(len(B), 'blocks', sum(v[0].endswith('coin_pile') for v in B.values()), 'coins', sum('gold_block' in v[0] for v in B.values()), 'gold', sum(f.stat().st_size for f in OUT.iterdir()), 'bytes, top', max(k[1] for k, v in B.items() if v[0] != 'water'))
for k, n in sorted(kinds.items()): print(n, *k)
print(sum(e[0] == DROWNED for e in E), 'drowned', sum(e[0] == FOUNDERED for e in E), 'foundered')
