package com.neighborsbear.notsofriendlyships.sea;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.neighborsbear.notsofriendlyships.Config;
import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 사람마다의 항해 기록. 가라앉은 배의 자리와 해적을 만난 바다를 적고, 지도책이 있으면 거기에도 표시한다.
 * 만난 사람만 알게 되고 남에게 전해지지 않는다.
 */
public final class Logbook extends SavedData {
    private static final int KEPT_WRECKS = 16, KEPT_WATERS = 256;

    public enum Kind { WRECK, WATERS }

    /** 지도책에 아직 못 적음, 적음, 지워야 함 */
    private enum State { NEW, MARKED, GONE }

    /**
     * @param key  무엇인지. 배의 UUID이거나 바다 구역의 이름
     * @param name 지도에 적는 이름. 지울 때 같은 이름이어야 한다
     */
    public record Entry(Kind kind, String key, ResourceLocation dim, int x, int z, String name, int state) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.xmap(n -> Kind.values()[n], Kind::ordinal).fieldOf("kind").forGetter(Entry::kind),
                Codec.STRING.fieldOf("key").forGetter(Entry::key),
                ResourceLocation.CODEC.fieldOf("dim").forGetter(Entry::dim),
                Codec.INT.fieldOf("x").forGetter(Entry::x),
                Codec.INT.fieldOf("z").forGetter(Entry::z),
                Codec.STRING.fieldOf("name").forGetter(Entry::name),
                Codec.INT.fieldOf("state").forGetter(Entry::state)).apply(i, Entry::new));

        Entry with(State state) {
            return new Entry(kind, key, dim, x, z, name, state.ordinal());
        }

        boolean is(State state) {
            return this.state == state.ordinal();
        }
    }

    private static final Codec<Map<UUID, List<Entry>>> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Entry.CODEC.listOf());
    private final Map<UUID, List<Entry>> pages = new HashMap<>();

    public static Logbook of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Logbook::new, Logbook::load), NotSoFriendlyShips.ID + "_logbook");
    }

    private static Logbook load(CompoundTag tag, HolderLookup.Provider registries) {
        Logbook out = new Logbook();
        CODEC.parse(NbtOps.INSTANCE, tag.get("pages")).resultOrPartial(NotSoFriendlyShips.LOGGER::error).ifPresent(read -> read.forEach((id, list) -> out.pages.put(id, new ArrayList<>(list))));
        return out;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("pages", CODEC.encodeStart(NbtOps.INSTANCE, pages).getOrThrow());
        return tag;
    }

    /** 이 사람의 기록. 이미 사라진 것은 빼고 준다. */
    public List<Entry> of(UUID player) {
        return pages.getOrDefault(player, List.of()).stream().filter(entry -> !entry.is(State.GONE)).toList();
    }

    /** 배가 바닥으로 내려갔다. 타고 있던 사람들에게 자리를 알려 준다. shipName이 null이면 해적선. */
    public void wreck(ServerLevel level, UUID ship, BlockPos pos, Collection<UUID> sailors, @Nullable String shipName, boolean pirates) {
        for (UUID id : sailors) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            String name = shipName != null ? shipName : word(player, pirates ? "가라앉은 해적선" : "가라앉은 배", pirates ? "Sunken pirate ship" : "Sunken ship");
            add(id, new Entry(Kind.WRECK, ship.toString(), level.dimension().location(), pos.getX(), pos.getZ(), name, 0), KEPT_WRECKS);
            if (player != null) player.sendSystemMessage(Component.translatable("message.notsofriendlyships.wreck", name, pos.getX(), pos.getZ()));
        }
    }

    /** 배가 사라졌거나 건질 것이 남지 않았다 */
    public void salvaged(UUID ship) {
        String key = ship.toString();
        pages.values().forEach(page -> {
            for (int i = page.size() - 1; i >= 0; i--) {
                Entry entry = page.get(i);
                if (entry.kind != Kind.WRECK || !entry.key.equals(key) || entry.is(State.GONE)) continue;
                if (entry.is(State.MARKED)) page.set(i, entry.with(State.GONE));
                else page.remove(i);
                setDirty();
            }
        });
    }

    /** 해적을 만난 바다. 같은 바다는 한 번만 적는다. */
    public void met(ServerLevel level, BlockPos pos, Collection<UUID> sailors) {
        String key = PirateWaters.name(level, pos.getX(), pos.getZ());
        if (key == null) return;
        for (UUID id : sailors) {
            if (pages.getOrDefault(id, List.of()).stream().anyMatch(entry -> entry.kind == Kind.WATERS && entry.key.equals(key) && entry.dim.equals(level.dimension().location()))) continue;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            add(id, new Entry(Kind.WATERS, key, level.dimension().location(), pos.getX(), pos.getZ(), word(player, "해적을 만난 바다", "Pirate waters"), 0), KEPT_WATERS);
        }
    }

    private void add(UUID player, Entry entry, int kept) {
        List<Entry> page = pages.computeIfAbsent(player, id -> new ArrayList<>());
        page.add(entry);
        List<Entry> same = page.stream().filter(other -> other.kind == entry.kind && !other.is(State.GONE)).toList();
        if (same.size() > kept) {
            Entry old = same.getFirst();
            if (old.is(State.MARKED)) page.set(page.indexOf(old), old.with(State.GONE));
            else page.remove(old);
        }
        setDirty();
    }

    /** 지도책을 지닌 사람의 지도에 밀린 표시를 옮긴다. 죽어서 지도책을 잃었다면 되찾았을 때 적힌다. */
    public static void tick(MinecraftServer server) {
        if (!AtlasLink.LOADED || !Config.MARK_ATLAS.get()) return;
        Logbook book = of(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            List<Entry> page = book.pages.get(player.getUUID());
            if (page == null || !player.isAlive()) continue;
            boolean marked = false;
            for (int i = page.size() - 1; i >= 0; i--) {
                Entry entry = page.get(i);
                if (entry.is(State.MARKED)) continue;
                boolean remove = entry.is(State.GONE), wreck = entry.kind == Kind.WRECK;
                if (!AtlasLink.mark(player, entry.dim, entry.x, entry.z, wreck ? AtlasLink.ANCHOR : AtlasLink.SKULL, entry.name, wreck, remove)) continue;
                if (remove) page.remove(i);
                else page.set(i, entry.with(State.MARKED));
                marked |= !remove;
                book.setDirty();
            }
            if (marked) player.displayClientMessage(Component.translatable("message.notsofriendlyships.marked"), true);
        }
    }

    /** 명령어로 자기 기록을 읽는다 */
    public int read(ServerPlayer player) {
        List<Entry> page = of(player.getUUID());
        if (page.isEmpty()) player.sendSystemMessage(Component.translatable("commands.notsofriendlyships.logbook.empty"));
        for (Entry entry : page) {
            boolean here = entry.dim.equals(player.level().dimension().location());
            double dx = entry.x - player.getX(), dz = entry.z - player.getZ();
            int turn = Math.floorMod(Math.round((float) (Mth.atan2(dx, -dz) * 4 / Math.PI)), 8);
            Component way = here ? Component.translatable("commands.notsofriendlyships.logbook.way", Component.translatable("commands.notsofriendlyships.way." + turn), (int) Math.hypot(dx, dz)) : Component.literal(entry.dim.toString());
            player.sendSystemMessage(Component.translatable("commands.notsofriendlyships.logbook.line", entry.name, entry.x, entry.z, way));
        }
        return page.size();
    }

    /** 지도의 이름은 글자 그대로 저장되므로 그 사람의 언어로 미리 적는다 */
    private static String word(@Nullable ServerPlayer player, String korean, String english) {
        return player != null && player.clientInformation().language().startsWith("ko") ? korean : english;
    }

    private Logbook() {
    }
}
