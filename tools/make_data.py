"""선원 무리, 전리품, 태그, 스폰알 모델을 만든다. 내용은 게임에서 직접 만나 보는 편이 재미있다."""
import json, pathlib
R = pathlib.Path(__file__).resolve().parent.parent / 'src/main/resources'
M = 'notsofriendlyships'
def put(path, data):
    p = R / path; p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(json.dumps(data, indent=2, ensure_ascii=False) + '\n', encoding='utf-8')

BALL, CHAIN, GRAPE = ('smallships:' + n for n in ('cannon_ball', 'chained_shot', 'grape_shot'))
S = lambda *n: ['smallships:' + x for x in n]
def crew(id, weight, ships, captain, weapon, hands, gunners, per_side, ammo, rounds, error, cargo, when=None, look=None, manner=None, drowned=False):
    d = {'weight': weight, 'ships': ships, 'crew': {'captain': f'{M}.captain.{captain}', 'weapon': 'minecraft:' + weapon, 'deckhands': hands, 'gunners': gunners},
         'guns': {'per_side': per_side, 'ammo': ammo, 'rounds': rounds, 'error': error}, 'cargo': f'{M}:cargo/{cargo}'}
    if drowned: d['crew']['drowned'] = True
    if when: d['when'] = when
    if look: d['look'] = look
    if manner: d['manner'] = manner
    put(f'data/{M}/pirate_crews/{id}.json', d)

crew('drifters', 30, S('cog', 'dhow'), 'drifters', 'stone_sword', 2, 1, 1, BALL, 24, 4.0, 'small', look={'wood': 'spruce', 'sails': 'gray'}, manner={'courage': 0.45, 'boards': 1})
crew('toll_takers', 22, S('caravel', 'cog'), 'toll_takers', 'iron_sword', 3, 2, 2, BALL, 36, 3.0, 'small', manner={'courage': 0.6, 'boards': 2})
crew('riggers', 14, S('caravel', 'dhow'), 'riggers', 'iron_axe', 3, 2, 2, CHAIN, 32, 2.5, 'medium', look={'sails': 'brown', 'mark': 'light_gray'}, manner={'range': 20, 'boards': 3})
crew('reavers', 12, S('brigg'), 'reavers', 'iron_axe', 5, 2, 2, GRAPE, 32, 3.0, 'medium', look={'paint': 'red', 'sails': 'red', 'flag': 'red', 'mark': 'black'}, manner={'range': 16, 'boards': 5, 'courage': 0.85, 'mercy': False})
crew('frost_wake', 16, S('brigg', 'drakkar'), 'frost_wake', 'iron_axe', 4, 3, 3, BALL, 40, 2.5, 'cold', when={'climates': ['cold']}, look={'sails': 'light_blue', 'flag': 'light_blue', 'wood': 'spruce', 'mark': 'white'}, manner={'boards': 4})
crew('sun_bleached', 16, S('dhow', 'galley'), 'sun_bleached', 'golden_sword', 4, 2, 2, BALL, 36, 2.5, 'warm', when={'climates': ['warm']}, look={'sails': 'yellow', 'wood': 'acacia', 'flag': 'black', 'mark': 'yellow'}, manner={'boards': 3})
crew('lanternless', 8, S('galleon', 'brigg'), 'lanternless', 'diamond_sword', 6, 4, 4, BALL, 64, 2.0, 'large', when={'night': True}, look={'paint': 'black', 'sails': 'black'}, manner={'range': 26, 'boards': 4, 'courage': 0.9, 'mercy': False})
crew('storm_chasers', 9, S('galleon'), 'storm_chasers', 'diamond_axe', 5, 4, 4, CHAIN, 56, 2.0, 'large', when={'storm': True}, look={'paint': 'cyan', 'sails': 'cyan', 'mark': 'white'}, manner={'range': 24, 'boards': 4, 'courage': 0.85})
crew('old_admiral', 4, ['shipwright:ship_of_the_line'], 'old_admiral', 'diamond_sword', 8, 8, 6, BALL, 160, 2.2, 'huge', look={'paint': 'black', 'sails': 'white'}, manner={'range': 34, 'boards': 6, 'courage': 1.0})
crew('gilded', 2, ['shipwright:treasure_ship'], 'gilded', 'golden_axe', 12, 8, 5, BALL, 128, 3.0, 'gilded', look={'paint': 'yellow', 'sails': 'purple', 'flag': 'purple', 'mark': 'yellow'}, manner={'range': 36, 'boards': 8, 'courage': 0.8})

SEA = {'sails': 'green', 'flag': 'cyan', 'mark': 'lime', 'wood': 'dark_oak'}
crew('sunken_watch', 15, S('caravel', 'brigg'), 'sunken_watch', 'trident', 5, 2, 2, BALL, 32, 3.0, 'deep', look=SEA, manner={'range': 20, 'boards': 4, 'courage': 0.9}, drowned=True)
crew('tide_bells', 6, S('galleon'), 'tide_bells', 'trident', 7, 4, 4, GRAPE, 56, 2.5, 'deep_rich', when={'night': True}, look={**SEA, 'paint': 'green'}, manner={'range': 18, 'boards': 6, 'courage': 1.0, 'mercy': False}, drowned=True)
crew('bottom_dwellers', 10, S('cog', 'caravel', 'brigg'), 'bottom_dwellers', 'trident', 3, 2, 1, BALL, 12, 3.0, 'deep', when={'deep': True}, look=SEA, drowned=True)
crew('black_trench', 4, S('galleon'), 'black_trench', 'trident', 5, 4, 1, BALL, 24, 3.0, 'deep_rich', when={'deep': True}, look={**SEA, 'paint': 'black'}, drowned=True)

def item(name, weight=1, lo=1, hi=1, extra=None):
    e = {'type': 'minecraft:item', 'name': name if ':' in name else 'minecraft:' + name, 'weight': weight}
    f = []
    if (lo, hi) != (1, 1): f.append({'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}})
    if extra: f += extra
    if f: e['functions'] = f
    return e
pool = lambda rolls, *e: {'rolls': rolls if not isinstance(rolls, tuple) else {'type': 'minecraft:uniform', 'min': rolls[0], 'max': rolls[1]}, 'entries': list(e)}
ench = [{'function': 'minecraft:enchant_with_levels', 'levels': {'type': 'minecraft:uniform', 'min': 15, 'max': 30}, 'options': '#minecraft:on_random_loot'}]
def table(path, kind, *pools): put(f'data/{M}/loot_table/{path}.json', {'type': 'minecraft:' + kind, 'pools': list(pools)})
stores = [item('bread', 8, 3, 9), item('dried_kelp', 6, 6, 20), item('salmon', 5, 3, 8), item('string', 6, 4, 12), item('oak_planks', 6, 8, 32), item('iron_nugget', 6, 8, 24), item('gunpowder', 6, 2, 8), item('white_wool', 4, 2, 8), item('paper', 4, 2, 8)]
goods = [item('iron_ingot', 8, 3, 10), item('gold_ingot', 6, 2, 7), item('emerald', 6, 2, 8), item('copper_ingot', 6, 8, 24), item('lapis_lazuli', 4, 4, 14), item('sugar', 4, 6, 20), item('cocoa_beans', 4, 4, 14), item('honey_bottle', 3, 2, 5), item('leather', 4, 3, 9), item('glass', 3, 8, 24), item('compass', 2), item('spyglass', 2), item('name_tag', 2)]
prizes = [item('diamond', 6, 1, 3), item('book', 5, extra=ench), item('golden_apple', 4, 1, 2), item('nautilus_shell', 5, 1, 3), item('amethyst_shard', 4, 6, 16), item('music_disc_far', 1), item('experience_bottle', 4, 3, 9), item('saddle', 3), item('bell', 1), item('smallships:fine_grain_powder', 4, 4, 12), item('smallships:cannon', 2)]
found = lambda c: {**pool(1, item(f'{M}:weathered_chart')), 'conditions': [{'condition': 'minecraft:random_chance', 'chance': c}]}
table('cargo/small', 'chest', pool((3, 5), *stores), pool((1, 3), *goods), found(0.05))
table('cargo/medium', 'chest', pool((4, 6), *stores), pool((3, 5), *goods), pool((0, 2), *prizes), found(0.05))
table('cargo/large', 'chest', pool((5, 8), *stores), pool((5, 8), *goods), pool((2, 4), *prizes), found(0.07))
table('cargo/huge', 'chest', pool((8, 12), *stores), pool((8, 12), *goods), pool((5, 7), *prizes), pool(1, item('heart_of_the_sea', 1), item('trident', 1), item('enchanted_golden_apple', 1)), found(0.1))
table('cargo/gilded', 'chest', pool((6, 10), *stores), pool((6, 9), *goods), pool((5, 8), *prizes), pool((4, 7), item('gold_block', 4, 2, 5), item('gold_ingot', 6, 12, 32), item('clock', 2), item('golden_carrot', 4, 8, 24)), pool(1, item('enchanted_golden_apple', 1), item('heart_of_the_sea', 1)), found(0.1))
table('cargo/cold', 'chest', pool((4, 6), *stores), pool((2, 4), *goods), pool((2, 4), item('blue_ice', 4, 4, 12), item('sweet_berries', 5, 8, 24), item('rabbit_hide', 4, 4, 12), item('snowball', 2, 8, 16), item('spruce_log', 4, 8, 24)), pool((0, 2), *prizes), found(0.05))
table('cargo/warm', 'chest', pool((4, 6), *stores), pool((2, 4), *goods), pool((2, 4), item('melon_slice', 5, 8, 24), item('cactus', 3, 4, 12), item('sponge', 3, 1, 4), item('tropical_fish', 3, 2, 6), item('bamboo', 3, 8, 32), item('sea_pickle', 3, 4, 10)), pool((0, 2), *prizes), found(0.05))
wet = [item('prismarine_shard', 6, 4, 14), item('prismarine_crystals', 5, 3, 10), item('kelp', 5, 6, 20), item('sea_lantern', 3, 1, 4), item('nautilus_shell', 4, 1, 3), item('sponge', 3, 1, 3), item('copper_block', 3, 2, 6), item('gold_ingot', 5, 3, 9), item('turtle_scute', 2, 1, 2)]
table('cargo/deep', 'chest', pool((3, 5), *wet), pool((2, 4), *goods), pool((1, 2), *prizes), found(0.07))
table('cargo/deep_rich', 'chest', pool((5, 7), *wet), pool((4, 6), *goods), pool((3, 5), *prizes), pool(1, item('heart_of_the_sea', 1), item('trident', 1, extra=ench), item('conduit', 1)), found(0.1))
killed = [{'condition': 'minecraft:killed_by_player'}]
chance = lambda c: {'condition': 'minecraft:random_chance', 'chance': c}
table('entities/pirate_deckhand', 'entity', pool(1, item('rotten_flesh', 1, 0, 2)), {**pool(1, item('gold_nugget', 3, 1, 4), item('emerald', 1), item('dried_kelp', 2, 1, 3)), 'conditions': killed + [chance(0.35)]})
table('entities/pirate_gunner', 'entity', pool(1, item('bone', 1, 0, 2)), pool(1, item('arrow', 1, 0, 2)), {**pool(1, item('gunpowder', 3, 1, 3), item('smallships:cannon_ball', 1, 1, 2)), 'conditions': killed + [chance(0.4)]})
table('entities/foundered', 'entity', pool(1, item('bone', 1, 0, 2)), pool(1, item('arrow', 1, 0, 2)), {**pool(1, item('nautilus_shell', 1)), 'conditions': killed + [chance(0.03)]})
chart = lambda dest, icon, name: item('map', 1, extra=[{'function': 'minecraft:exploration_map', 'destination': dest, 'decoration': icon, 'zoom': 2, 'search_radius': 40, 'skip_existing_chunks': False}, {'function': 'minecraft:set_name', 'target': 'item_name', 'name': {'translate': name}}])
table('entities/pirate_captain', 'entity', pool((1, 3), item('gold_ingot', 3, 1, 4), item('emerald', 3, 1, 5), item('spyglass', 1)),
      {**pool(1, chart('minecraft:on_treasure_maps', 'minecraft:red_x', f'item.{M}.captains_chart'), chart('minecraft:shipwreck', 'minecraft:target_x', f'item.{M}.captains_chart')), 'conditions': killed + [chance(0.6)]}, {**pool(1, item(f'{M}:weathered_chart')), 'conditions': killed + [chance(0.03)]})

put(f'data/{M}/tags/entity_type/left_alone.json', {'values': ['shipwright:rowboat']})
put(f'data/{M}/tags/item/tempting.json', {'values': ['#c:ingots/gold', '#c:gems', '#c:storage_blocks/gold', '#c:ingots/iron', '#c:ingots/netherite', {'id': '#c:music_discs', 'required': False}]})
mobs = [f'{M}:pirate_{n}' for n in ('deckhand', 'gunner', 'captain')]
foundered = f'{M}:foundered'
for t in ('undead', 'can_breathe_under_water'): put(f'data/minecraft/tags/entity_type/{t}.json', {'values': mobs + [foundered]})
put('data/minecraft/tags/entity_type/arrows.json', {'values': [f'{M}:bone_dart']})
put('data/minecraft/tags/entity_type/zombies.json', {'values': mobs[:1]})
put('data/minecraft/tags/entity_type/skeletons.json', {'values': mobs[1:] + [foundered]})
put('data/minecraft/tags/entity_type/axolotl_always_hostiles.json', {'values': [foundered]})
for n in ('pirate_deckhand', 'pirate_gunner', 'pirate_captain', 'foundered'): put(f'assets/{M}/models/item/{n}_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})
put(f'data/{M}/neoforge/biome_modifier/foundered.json', {'type': 'neoforge:add_spawns', 'biomes': '#minecraft:is_ocean', 'spawners': {'type': foundered, 'weight': 3, 'minCount': 1, 'maxCount': 2}})

# 심해활. 드라운드의 삼지창처럼 들고 있던 것을 떨어뜨린다
hold = lambda r, t, k: {'rotation': r, 'translation': t, 'scale': [k] * 3}
show = {'thirdperson_righthand': hold([-80, 260, -40], [-1, -2, 2.5], 0.9), 'thirdperson_lefthand': hold([-80, -280, 40], [-1, -2, 2.5], 0.9), 'firstperson_righthand': hold([0, -90, 25], [1.13, 3.2, 1.13], 0.68), 'firstperson_lefthand': hold([0, 90, -25], [1.13, 3.2, 1.13], 0.68)}
pulls = [{'predicate': {'minecraft:pulling': 1, **({'minecraft:pull': p} if p else {})}, 'model': f'{M}:item/fathom_bow_pulling_{i}'} for i, p in enumerate((0, 0.65, 0.9))]
put(f'assets/{M}/models/item/fathom_bow.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{M}:item/fathom_bow'}, 'display': show, 'overrides': pulls})
for i in range(3): put(f'assets/{M}/models/item/fathom_bow_pulling_{i}.json', {'parent': f'{M}:item/fathom_bow', 'textures': {'layer0': f'{M}:item/fathom_bow_pulling_{i}'}})
for t in ('minecraft/tags/item/enchantable/bow', 'minecraft/tags/item/enchantable/durability', 'c/tags/item/tools/bow'): put(f'data/{t}.json', {'values': [f'{M}:fathom_bow']})

# 심해 왕궁. 바다의 신전보다 훨씬 드물고, 가까이에는 함께 생기지 않는다
sea = [item('prismarine_shard', 6, 6, 18), item('prismarine_crystals', 6, 4, 14), item('nautilus_shell', 5, 1, 4), item('gold_ingot', 7, 4, 12), item('raw_gold', 5, 4, 10), item('copper_block', 3, 2, 6), item('emerald', 5, 3, 9), item('lapis_lazuli', 4, 6, 16), item('sponge', 3, 1, 3), item('sea_lantern', 3, 1, 4), item('amethyst_shard', 3, 4, 12), item('arrow', 5, 8, 24)]
gems = [item('diamond', 7, 1, 4), item('gold_block', 4, 1, 3), item('book', 6, extra=ench), item('golden_apple', 4, 1, 2), item('experience_bottle', 5, 4, 12), item('turtle_helmet', 2, extra=ench), item('tube_coral_block', 2, 2, 6), item('name_tag', 2), item('spyglass', 2)]
table('temple/offering', 'chest', pool((4, 6), *sea), pool((1, 2), *gems))
table('temple/vault', 'chest', pool((3, 5), *sea), pool((3, 5), *gems), pool(1, item('heart_of_the_sea', 5), item(f'{M}:fathom_bow', 3, extra=ench), item('trident', 2, extra=ench), item('enchanted_golden_apple', 1), item('tide_armor_trim_smithing_template', 3)))
table('palace/stores', 'chest', pool((3, 5), item('dried_kelp', 6, 6, 20), item('cod', 5, 3, 10), item('salmon', 5, 3, 8), item('string', 4, 4, 12), item('copper_ingot', 6, 6, 18), item('iron_ingot', 5, 3, 9), item('gold_nugget', 7, 8, 28), item('prismarine_shard', 5, 4, 12), item('glow_ink_sac', 4, 3, 9), item('sea_pickle', 3, 3, 8), item('sponge', 2, 1, 2), item('tnt', 1, 1, 3)))
table('palace/armory', 'chest', pool((3, 5), item('arrow', 7, 12, 40), item('gold_ingot', 6, 4, 12), item('iron_ingot', 6, 4, 12), item('turtle_scute', 4, 1, 4), item('golden_horse_armor', 2), item('diamond_horse_armor', 1), item('spectral_arrow', 4, 6, 18)), pool((1, 2), *(item(n, w, extra=ench) for n, w in (('diamond_sword', 2), ('diamond_helmet', 2), ('diamond_boots', 2), ('iron_chestplate', 3), ('iron_leggings', 3), ('turtle_helmet', 2), ('crossbow', 3)))))
table('palace/study', 'chest', pool((3, 5), item('paper', 6, 4, 14), item('ink_sac', 5, 3, 10), item('glow_ink_sac', 4, 2, 8), item('book', 5, 2, 6), item('map', 3, 1, 3), item('compass', 3), item('spyglass', 3), item('amethyst_shard', 4, 4, 12), item('experience_bottle', 5, 4, 12)), pool((1, 2), item('book', 1, extra=ench)))
table('palace/trinket', 'chest', pool(1, item('gold_nugget', 7, 4, 14), item('gold_ingot', 5, 1, 4), item('emerald', 4, 1, 4), item('nautilus_shell', 3), item('prismarine_crystals', 4, 2, 6), item('lapis_lazuli', 3, 3, 9), item('diamond', 1), item('angler_pottery_sherd', 1), item('shelter_pottery_sherd', 1), item('snort_pottery_sherd', 1)))
put(f'data/{M}/worldgen/structure/fathom_palace.json', {'type': f'{M}:fathom_palace', 'biomes': '#minecraft:is_deep_ocean', 'step': 'surface_structures',
    'spawn_overrides': {'monster': {'bounding_box': 'piece', 'spawns': [{'type': 'minecraft:drowned', 'weight': 1, 'minCount': 1, 'maxCount': 2}, {'type': foundered, 'weight': 1, 'minCount': 1, 'maxCount': 2}]}}})
put(f'data/{M}/worldgen/structure_set/fathom_palaces.json', {'structures': [{'structure': f'{M}:fathom_palace', 'weight': 1}], 'placement': {'type': 'minecraft:random_spread', 'spacing': 72, 'separation': 28, 'salt': 1914112025, 'exclusion_zone': {'other_set': 'minecraft:ocean_monuments', 'chunk_count': 10}}})

# 금화 더미와 낡은 해도
layers = lambda n: f'{M}:block/coin_pile' + (f'_{n}' if n < 8 else '')
put(f'assets/{M}/blockstates/coin_pile.json', {'variants': {f'layers={n}': [{'model': layers(n), **({'y': r} if r else {})} for r in (0, 90, 180, 270)] for n in range(1, 9)}})
for n in range(1, 8):
    h = n * 2; side = {'uv': [0, 16 - h, 16, 16], 'texture': '#coins'}
    put(f'assets/{M}/models/block/coin_pile_{n}.json', {'parent': 'minecraft:block/block', 'textures': {'coins': f'{M}:block/coin_pile', 'particle': f'{M}:block/coin_pile'}, 'elements': [{'from': [0, 0, 0], 'to': [16, h, 16], 'faces': {'down': {'texture': '#coins', 'cullface': 'down'}, 'up': {'texture': '#coins'}, **{d: {**side, 'cullface': d} for d in ('north', 'south', 'west', 'east')}}}]})
put(f'assets/{M}/models/block/coin_pile.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'{M}:block/coin_pile'}})
put(f'assets/{M}/models/item/coin_pile.json', {'parent': f'{M}:block/coin_pile_2'})
put(f'assets/{M}/models/item/weathered_chart.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{M}:item/weathered_chart'}})
put('data/minecraft/tags/block/mineable/shovel.json', {'values': [f'{M}:coin_pile']})
