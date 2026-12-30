"""가라앉은 신전을 짓는다. 49x33x49 구조물 파일 하나. 바닥은 9번째 층(y=8)이다. 안에 무엇이 있는지는 게임에서 찾을 것."""
import gzip, math, pathlib, random, struct
OUT = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources/data/notsofriendlyships/structure/lost_temple.nbt'
R, F, TOP = 24, 8, 33
rnd = random.Random(1211)
B, E = {}, []          # (x, y, z) -> (이름, 속성, 블록 데이터), 가운데가 0, 바닥이 0
def put(x, y, z, name, data=None, **props):
    if abs(x) <= R and abs(z) <= R and -F <= y < TOP - F: B[x, y, z] = (name, tuple(sorted(props.items())), data)
def any_of(*names): return rnd.choice(names)
def brick(): return any_of('prismarine_bricks', 'prismarine_bricks', 'prismarine_bricks', 'prismarine')
def white(): return any_of('calcite', 'smooth_quartz', 'smooth_quartz', 'polished_diorite', 'quartz_bricks')
def copper(): return any_of('waxed_oxidized_cut_copper', 'waxed_oxidized_cut_copper', 'waxed_oxidized_copper', 'waxed_weathered_cut_copper')
def box(x0, y0, z0, x1, y1, z1, make, **props):
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            for z in range(z0, z1 + 1): put(x, y, z, make() if callable(make) else make, **props)
water = lambda x, y, z: put(x, y, z, 'water', level='0')

# 땅에 파묻히지 않도록 터를 물로 비우고, 아래는 기초로 채운다
for x in range(-R, R + 1):
    for z in range(-R, R + 1):
        d = math.hypot(x, z)
        if d > 23.6: continue
        for y in range(1, 15): water(x, y, z)
        for y in range(-F, 1):
            put(x, y, z, any_of('prismarine', 'stone_bricks', 'mossy_stone_bricks', 'tuff_bricks') if y < 0 else brick())
        # 고리 모양의 땅과 물길
        if 15 <= d < 18.6:
            for y in (0, -1): water(x, y, z)
            put(x, -2, z, any_of('sand', 'sand', 'gravel'))
            if rnd.random() < 0.3: put(x, -1, z, 'seagrass')
            elif rnd.random() < 0.07: put(x, -1, z, any_of('fire_coral', 'brain_coral', 'horn_coral', 'tube_coral', 'bubble_coral'), waterlogged='true')
        elif d >= 18.6:
            put(x, 0, z, 'dark_prismarine' if d < 19.6 or d > 22.6 else brick())
            if rnd.random() < 0.07: put(x, 0, z, 'sand'); put(x, 1, z, 'seagrass')
        else: put(x, 0, z, 'dark_prismarine' if 13.8 <= d else any_of('smooth_sandstone', 'smooth_sandstone', 'cut_sandstone') if (x + z) % 4 else 'waxed_oxidized_cut_copper')
# 네 방향 다리
for s in (-1, 1):
    for d in range(14, 20):
        for w in range(-2, 3):
            for x, z in ((w, s * d), (s * d, w)):
                put(x, 0, z, 'dark_prismarine' if abs(w) == 2 else 'smooth_quartz'); put(x, -1, z, 'prismarine_bricks')
                if abs(w) == 2 and d % 3 == 0: put(x, 1, z, 'prismarine_wall', waterlogged='true')

def column(x, z, h, whole=True, y=1):
    """홈이 팬 기둥. 부러진 것은 위가 들쭉날쭉하다"""
    put(x, y, z, 'chiseled_quartz_block')
    for j in range(1, h): put(x, y + j, z, 'quartz_pillar', axis='y')
    if whole: put(x, y + h, z, 'chiseled_quartz_block')
    elif rnd.random() < 0.6: put(x, y + h, z, 'quartz_slab', type='bottom', waterlogged='true')
    if rnd.random() < 0.4: put(x, y + rnd.randrange(1, h), z, 'calcite')
def fat(x, z, h, whole=True, y=1):
    for dx, dz in ((0, 0), (1, 0), (0, 1), (1, 1)): column(x + dx, z + dz, h if whole else max(2, h - rnd.randrange(4)), whole, y)

# 바깥 고리의 기둥 열여섯. 성한 것끼리는 들보로 잇는다
ring = []
for i in range(16):
    a = (i + 0.5) * math.pi / 8
    x, z = round(21 * math.cos(a)), round(21 * math.sin(a)); whole = i not in (2, 3, 6, 9, 12, 13)
    h = 9 if whole else rnd.randint(3, 6); column(x, z, h, whole); ring.append((x, z, whole))
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)): put(x + dx, 1, z + dz, 'quartz_slab', type='bottom', waterlogged='true')
    if not whole:           # 쓰러진 기둥
        dx, dz = (1, 0) if abs(x) < abs(z) else (0, 1); s = -1 if (x if dx else z) > 0 else 1
        for j in range(2, 2 + rnd.randint(3, 4)): put(x + dx * j * s, 1, z + dz * j * s, 'quartz_pillar', axis='x' if dx else 'z')
for i in range(16):
    (x0, z0, a), (x1, z1, b) = ring[i], ring[(i + 1) % 16]
    if not (a and b): continue
    n = max(abs(x1 - x0), abs(z1 - z0)) * 2
    for j in range(n + 1):
        x, z = round(x0 + (x1 - x0) * j / n), round(z0 + (z1 - z0) * j / n)
        put(x, 11, z, white()); put(x, 12, z, copper())
    mx, mz = round((x0 + x1) / 2), round((z0 + z1) / 2)
    put(mx, 10, mz, 'sea_lantern')

# 가운데 신전: 세 단 위의 기둥 회랑, 가운데 방, 구리 지붕
for y, w, l in ((1, 11, 13), (2, 10, 12), (3, 9, 11)):
    for x in range(-w, w + 1):
        for z in range(-l, l + 1):
            if abs(x) * 0.55 + abs(z) * 0.55 > 13.5: continue
            put(x, y, z, 'smooth_quartz' if abs(x) == w or abs(z) == l else brick())
Y = 4
for x in range(-9, 10):
    for z in range(-11, 12):
        if abs(x) < 9 and abs(z) < 11: put(x, 3, z, 'dark_prismarine' if (x // 2 + z // 2) % 2 else 'prismarine_bricks')
for z in range(-10, 11, 4):
    for x in (-8, 8): column(x, z, 7, True, Y)
for x in range(-8, 9, 4):
    for z in (-10, 10): column(x, z, 7, True, Y)
# 방의 벽. 앞(z+)은 넓게 트였다
for y in range(Y, Y + 8):
    for x in range(-5, 6):
        for z in range(-7, 7):
            edge = abs(x) == 5 or z in (-7, 6)
            if not edge: water(x, y, z); continue
            if z == 6 and abs(x) <= 2 and y < Y + 6: water(x, y, z); continue
            if abs(x) == 5 and z in (-3, 1) and Y + 3 <= y <= Y + 5: water(x, y, z); continue
            put(x, y, z, 'chiseled_sandstone' if y == Y + 6 else 'waxed_oxidized_copper' if y == Y else white())
# 들보와 지붕. 뒤쪽 한 귀퉁이는 무너졌다
broken = lambda x, z: math.hypot(x - 6, z + 5) < 4.2 + rnd.random()
for x in range(-9, 10):
    for z in range(-11, 12):
        if abs(x) >= 8 or abs(z) >= 10: put(x, Y + 8, z, white()); 
        elif not broken(x, z): put(x, Y + 8, z, 'smooth_quartz' if (x + z) % 5 else 'waxed_oxidized_cut_copper')
for k in range(0, 10):
    y = Y + 9 + k // 2
    for z in range(-11, 12):
        for s in (-1, 1):
            x = s * (9 - k)
            if broken(x, z): continue
            if k % 2 == 0: put(x, y, z, 'waxed_oxidized_cut_copper_slab', type='bottom', waterlogged='true')
            else: put(x, y, z, copper())
    # 앞뒤 박공
    for x in range(-(8 - k), 9 - k):
        for z in (-10, 10): put(x, y, z, 'gold_block' if (x, z, y) == (0, 10, Y + 10) else white())
for z in range(-11, 12, 1): 
    if not broken(0, z): put(0, Y + 13, z, 'waxed_oxidized_cut_copper')
for z in (-11, 11): put(0, Y + 14, z, 'waxed_oxidized_copper'); put(0, Y + 15, z, 'lightning_rod', facing='up', waterlogged='true', powered='false')
# 무너진 조각
for _ in range(16):
    x, z = 6 + rnd.randint(-3, 3), -5 + rnd.randint(-3, 3)
    if B.get((x, Y, z), ('water',))[0] == 'water': put(x, Y, z, any_of('waxed_oxidized_cut_copper', 'smooth_quartz', 'calcite', 'prismarine'))

# 바다 신의 상: 왕관과 삼지창
def statue(x, z, y, s=1):
    box(x - 1, y, z - 1, x + 1, y, z + 1, 'dark_prismarine')
    box(x - 1, y + 1, z, x + 1, y + 2, z, 'waxed_oxidized_copper'); box(x - 1, y + 3, z, x + 1, y + 4, z, 'waxed_weathered_copper')
    put(x, y + 5, z, 'waxed_weathered_cut_copper'); put(x, y + 6, z, 'gold_block' if s else 'waxed_oxidized_copper')
    put(x - 2, y + 4, z, 'waxed_weathered_copper'); put(x - 2, y + 3, z + 1, 'waxed_weathered_copper')
    rod = lambda dx, j: put(x - 2 + dx, y + j, z + 2, 'lightning_rod', facing='up', waterlogged='true', powered='false')
    for j in (0, 1, 2, 4, 6, 7): rod(0, j)
    put(x - 2, y + 3, z + 2, 'waxed_weathered_copper')
    for dx in (-1, 0, 1): put(x - 2 + dx, y + 5, z + 2, 'waxed_oxidized_cut_copper')
    for dx in (-1, 1): rod(dx, 6)
statue(0, -5, Y, 1); statue(-6, 15, 1, 0); statue(8, 15, 1, 0)

# 빛
for x, z in ((-4, 5), (4, 5)): put(x, Y + 6, z, 'sea_lantern')
for x, z in ((-12, 0), (12, 0), (-8, -14), (8, -14)): put(x, 1, z, 'prismarine_wall', waterlogged='true'); put(x, 2, z, 'sea_lantern')
for x, z in ((-2, 14), (2, 14)): put(x, 1, z, 'sea_lantern')
# 상자
S = lambda v: ('s', v)
def chest(x, y, z, table, facing='south'): put(x, y, z, 'chest', {'id': S('minecraft:chest'), 'LootTable': S('notsofriendlyships:temple/' + table)}, facing=facing, type='single', waterlogged='true')
def nest(x, y, z, mob):
    rule = ('c', {'min_inclusive': ('i', 0), 'max_inclusive': ('i', 11)})
    data = ('c', {'entity': ('c', {'id': S(mob)}), 'custom_spawn_rules': ('c', {'block_light_limit': rule, 'sky_light_limit': ('c', {'min_inclusive': ('i', 0), 'max_inclusive': ('i', 15)})})})
    put(x, y, z, 'spawner', {'id': S('minecraft:mob_spawner'), 'SpawnData': data, 'SpawnPotentials': ('l', [('c', {'weight': ('i', 1), 'data': data})]), 'Delay': ('h', 60), 'MinSpawnDelay': ('h', 300), 'MaxSpawnDelay': ('h', 900),
        'SpawnCount': ('h', 2), 'MaxNearbyEntities': ('h', 5), 'RequiredPlayerRange': ('h', 16), 'SpawnRange': ('h', 4)})
chest(-3, Y, -5, 'offering'); chest(3, Y, -4, 'offering'); chest(-10, 1, 9, 'offering', 'east')
for x, z in ((-4, -6), (4, -6), (-4, -2), (4, -1)): put(x, Y, z, any_of('gold_block', 'raw_gold_block'))
for x, z in ((-2, -6), (2, -6), (4, -3)): put(x, Y, z, 'decorated_pot', {'id': S('minecraft:decorated_pot')}, cracked='false', facing='south', waterlogged='true')
# 신상 아래의 보물 방
box(-4, -6, -9, 4, 2, 1, lambda: 'dark_prismarine' if rnd.random() < 0.8 else 'prismarine_bricks')
for x in range(-3, 4):
    for z in range(-8, 1):
        for y in range(-5, 0): water(x, y, z)
for x in (-3, 3):
    for z in (-8, -4, 0): 
        for y in range(-5, 0): put(x, y, z, 'waxed_oxidized_copper' if y in (-5, -1) else 'quartz_pillar', **({} if y in (-5, -1) else {'axis': 'y'}))
for x, z in ((0, -8), (0, 0)): put(x, -1, z, 'sea_lantern')
for x in (-3, -2): 
    for y in range(0, 4): water(x, y, -6)
put(-3, Y, -6, 'waxed_oxidized_copper_trapdoor', facing='south', half='bottom', open='false', powered='false', waterlogged='true'); put(-2, Y, -6, 'water', level='0')
put(-2, 3, -6, 'waxed_oxidized_copper_trapdoor', facing='south', half='top', open='false', powered='false', waterlogged='true'); put(-3, 3, -6, 'dark_prismarine')
water(-3, Y, -6)
chest(-1, -5, -8, 'vault'); chest(1, -5, -8, 'vault'); put(0, -5, -8, 'gold_block'); put(0, -4, -8, 'gold_block')
for x, z, y in ((-2, -7, -5), (2, -7, -5), (2, -6, -5), (-2, -3, -5), (2, -1, -5)): put(x, y, z, any_of('gold_block', 'raw_gold_block', 'raw_gold_block'))
nest(0, -5, -3, 'notsofriendlyships:foundered'); nest(0, Y, -6, 'minecraft:drowned')
# 산호와 풀
for _ in range(150):
    a, d = rnd.random() * math.tau, rnd.uniform(19, 23); x, z = round(math.cos(a) * d), round(math.sin(a) * d)
    if B.get((x, 1, z), ('',))[0] == 'water' and B[x, 0, z][0] != 'sand':
        r = rnd.random()
        if r < 0.45: put(x, 1, z, any_of('fire_coral_fan', 'brain_coral_fan', 'horn_coral_fan', 'tube_coral', 'bubble_coral'), waterlogged='true')
        elif r < 0.7: put(x, 1, z, 'sea_pickle', pickles=str(rnd.randint(1, 3)), waterlogged='true')
        else: put(x, 1, z, any_of('prismarine', 'calcite', 'smooth_quartz'))
def mob(id, x, y, z): E.append((id, x, y, z))
for x, z in ((-3, 2), (3, 3), (0, 9), (12, 8)): mob('minecraft:drowned', x, Y if abs(x) < 9 else 1, z)
for x, y, z in ((-7, Y, 0), (7, Y, 5), (0, Y + 1, -1), (-13, 1, -3), (2, -5, -5)): mob('notsofriendlyships:foundered', x, y, z)

# ---- 파일로
ID = {'b': 1, 'h': 2, 'i': 3, 'd': 6, 's': 8, 'l': 9, 'c': 10}
def text(s): s = s.encode(); return struct.pack('>H', len(s)) + s
def body(t, v):
    if t in 'bhid': return struct.pack({'b': '>b', 'h': '>h', 'i': '>i', 'd': '>d'}[t], v)
    if t == 's': return text(v)
    if t == 'l': return (b'\x0a' if not v else bytes([ID[v[0][0]]])) + struct.pack('>i', len(v)) + b''.join(body(*x) for x in v)
    return b''.join(bytes([ID[x[0]]]) + text(k) + body(*x) for k, x in v.items()) + b'\0'
palette, blocks = {}, []
for (x, y, z), (name, props, data) in sorted(B.items(), key=lambda e: (e[0][1], e[0][2], e[0][0])):
    i = palette.setdefault((name, props), len(palette))
    entry = {'pos': ('l', [('i', x + R), ('i', y + F), ('i', z + R)]), 'state': ('i', i)}
    if data: entry['nbt'] = ('c', data)
    blocks.append(('c', entry))
names = [('c', {'Name': S('minecraft:' + n), **({'Properties': ('c', {k: S(v) for k, v in p})} if p else {})}) for n, p in palette]
mobs = [('c', {'pos': ('l', [('d', x + R + 0.5), ('d', float(y + F)), ('d', z + R + 0.5)]), 'blockPos': ('l', [('i', x + R), ('i', y + F), ('i', z + R)]), 'nbt': ('c', {'id': S(i), 'PersistenceRequired': ('b', 1)})}) for i, x, y, z in E]
root = {'DataVersion': ('i', 3955), 'size': ('l', [('i', 2 * R + 1), ('i', TOP), ('i', 2 * R + 1)]), 'palette': ('l', names), 'blocks': ('l', blocks), 'entities': ('l', mobs)}
OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_bytes(gzip.compress(b'\x0a\0\0' + body('c', root), mtime=0))
print(len(blocks), 'blocks', len(palette), 'states', OUT.stat().st_size, 'bytes, top', max(k[1] for k, v in B.items() if v[0] != 'water'))
