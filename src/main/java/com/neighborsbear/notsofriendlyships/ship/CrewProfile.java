package com.neighborsbear.notsofriendlyships.ship;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.neighborsbear.notsofriendlyships.NotSoFriendlyShips;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 해적 한 무리. data/&lt;이름&gt;/pirate_crews/*.json 으로 더하거나 바꿀 수 있다. */
public record CrewProfile(int weight, List<ResourceLocation> ships, When when, Look look, Crew crew, Guns guns, Manner manner, Optional<ResourceKey<LootTable>> cargo) {
    /**
     * 언제 나오는지. 비워 두면 언제나.
     *
     * @param deep 배를 타고 다니지 않고 바다 밑의 배를 지킨다
     */
    public record When(List<String> climates, boolean night, boolean storm, boolean deep) {
        static final When ANY = new When(List.of(), false, false, false);
        static final Codec<When> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.listOf().optionalFieldOf("climates", List.of()).forGetter(When::climates),
                Codec.BOOL.optionalFieldOf("night", false).forGetter(When::night),
                Codec.BOOL.optionalFieldOf("storm", false).forGetter(When::storm),
                Codec.BOOL.optionalFieldOf("deep", false).forGetter(When::deep)).apply(i, When::new));
    }

    public record Look(Optional<DyeColor> paint, DyeColor sails, DyeColor flag, DyeColor mark, String wood) {
        static final Look PLAIN = new Look(Optional.empty(), DyeColor.BLACK, DyeColor.BLACK, DyeColor.WHITE, "dark_oak");
        static final Codec<Look> CODEC = RecordCodecBuilder.create(i -> i.group(
                DyeColor.CODEC.optionalFieldOf("paint").forGetter(Look::paint),
                DyeColor.CODEC.optionalFieldOf("sails", DyeColor.BLACK).forGetter(Look::sails),
                DyeColor.CODEC.optionalFieldOf("flag", DyeColor.BLACK).forGetter(Look::flag),
                DyeColor.CODEC.optionalFieldOf("mark", DyeColor.WHITE).forGetter(Look::mark),
                Codec.STRING.optionalFieldOf("wood", "dark_oak").forGetter(Look::wood)).apply(i, Look::new));
    }

    public record Crew(String captain, Item weapon, int deckhands, int gunners, boolean drowned) {
        static final Codec<Crew> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("captain").forGetter(Crew::captain),
                BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("weapon", Items.IRON_SWORD).forGetter(Crew::weapon),
                Codec.intRange(0, 24).optionalFieldOf("deckhands", 3).forGetter(Crew::deckhands),
                Codec.intRange(0, 24).optionalFieldOf("gunners", 2).forGetter(Crew::gunners),
                Codec.BOOL.optionalFieldOf("drowned", false).forGetter(Crew::drowned)).apply(i, Crew::new));
    }

    /** @param error 겨눌 때 어긋나는 각도 */
    public record Guns(int perSide, Item ammo, int rounds, float error) {
        static final Codec<Guns> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0, 32).optionalFieldOf("per_side", 2).forGetter(Guns::perSide),
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("ammo").forGetter(Guns::ammo),
                Codec.intRange(0, 1024).optionalFieldOf("rounds", 48).forGetter(Guns::rounds),
                Codec.floatRange(0, 30).optionalFieldOf("error", 2.5F).forGetter(Guns::error)).apply(i, Guns::new));
    }

    /**
     * @param range   대포를 쏘려고 지키는 거리
     * @param boards  뱃전을 넘어가는 인원
     * @param courage 선체가 이만큼 상하면 달아난다. 1이면 끝까지 싸운다.
     * @param mercy   돛을 내린 배를 놓아주는지
     */
    public record Manner(int range, int boards, float courage, boolean mercy) {
        static final Manner USUAL = new Manner(24, 3, 0.7F, true);
        static final Codec<Manner> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(8, 64).optionalFieldOf("range", 24).forGetter(Manner::range),
                Codec.intRange(0, 24).optionalFieldOf("boards", 3).forGetter(Manner::boards),
                Codec.floatRange(0, 1).optionalFieldOf("courage", 0.7F).forGetter(Manner::courage),
                Codec.BOOL.optionalFieldOf("mercy", true).forGetter(Manner::mercy)).apply(i, Manner::new));
    }

    public static final MapCodec<CrewProfile> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(0, 10000).optionalFieldOf("weight", 10).forGetter(CrewProfile::weight),
            ResourceLocation.CODEC.listOf(1, 64).fieldOf("ships").forGetter(CrewProfile::ships),
            When.CODEC.optionalFieldOf("when", When.ANY).forGetter(CrewProfile::when),
            Look.CODEC.optionalFieldOf("look", Look.PLAIN).forGetter(CrewProfile::look),
            Crew.CODEC.fieldOf("crew").forGetter(CrewProfile::crew),
            Guns.CODEC.fieldOf("guns").forGetter(CrewProfile::guns),
            Manner.CODEC.optionalFieldOf("manner", Manner.USUAL).forGetter(CrewProfile::manner),
            ResourceKey.codec(Registries.LOOT_TABLE).optionalFieldOf("cargo").forGetter(CrewProfile::cargo)).apply(i, CrewProfile::new));

    private static Map<ResourceLocation, CrewProfile> all = Map.of();

    public static Map<ResourceLocation, CrewProfile> all() {
        return all;
    }

    @Nullable
    public static CrewProfile pick(String climate, boolean night, boolean storm, RandomSource random) {
        return pick(climate, night, storm, false, random);
    }

    @Nullable
    public static CrewProfile pick(String climate, boolean night, boolean storm, boolean deep, RandomSource random) {
        List<CrewProfile> fit = all.values().stream().filter(p -> p.when.deep == deep && (p.when.climates.isEmpty() || p.when.climates.contains(climate)) && (!p.when.night || night) && (!p.when.storm || storm)).toList();
        int sum = fit.stream().mapToInt(CrewProfile::weight).sum();
        if (sum == 0) return null;
        int at = random.nextInt(sum);
        for (CrewProfile profile : fit) if ((at -= profile.weight) < 0) return profile;
        return null;
    }

    public static final class Loader extends SimpleJsonResourceReloadListener {
        public Loader() {
            super(new Gson(), "pirate_crews");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
            Map<ResourceLocation, CrewProfile> read = new HashMap<>();
            files.forEach((id, json) -> CODEC.codec().parse(JsonOps.INSTANCE, json)
                    .resultOrPartial(error -> NotSoFriendlyShips.LOGGER.error("Skipped pirate crew {}: {}", id, error)).ifPresent(profile -> read.put(id, profile)));
            all = Map.copyOf(read);
        }
    }
}
