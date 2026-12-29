package com.neighborsbear.notsofriendlyships;

import net.neoforged.neoforge.common.ModConfigSpec;

/** 서버 설정. 접속한 사람에게도 전해진다. */
public final class Config {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ENABLED, BREAK_BLOCKS, CAPTURE, AVOID_CLAIMS, TELL_WRECKS, MARK_ATLAS;
    public static final ModConfigSpec.IntValue SAFE_RADIUS, REGION_SIZE, SPAWN_DISTANCE, COOLDOWN_MINUTES, MAX_SHIPS, GIVE_UP_DISTANCE, GIVE_UP_SECONDS, BROADSIDE_SECONDS, WRECK_MINUTES, SUNKEN_MINUTES;
    public static final ModConfigSpec.DoubleValue REGION_SHARE, CHANCE, PLAYER_CANNON_DAMAGE, TOLL_SHARE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("encounters");
        ENABLED = b.comment("Pirates sail the seas").define("enabled", true);
        SAFE_RADIUS = b.comment("No pirates within this many blocks of the world spawn").defineInRange("safeRadius", 3000, 0, 1000000);
        REGION_SIZE = b.comment("The sea is divided into squares of this many blocks, some of them hold pirate waters").defineInRange("regionSize", 1536, 256, 16384);
        REGION_SHARE = b.comment("Share of the squares that hold pirate waters").defineInRange("regionShare", 0.4, 0, 1);
        CHANCE = b.comment("Chance to meet pirates, rolled every 10 seconds for a ship under way in pirate waters").defineInRange("chance", 0.06, 0, 1);
        SPAWN_DISTANCE = b.comment("How far away a pirate ship appears, in blocks. Never beyond the simulation distance").defineInRange("spawnDistance", 128, 100, 256);
        COOLDOWN_MINUTES = b.comment("Minutes a player is left alone after an encounter").defineInRange("cooldownMinutes", 40, 0, 100000);
        MAX_SHIPS = b.comment("Pirate ships at the same time, whole world").defineInRange("maxShips", 4, 0, 64);
        AVOID_CLAIMS = b.comment("Stay out of chunks claimed with Open Parties and Claims").define("avoidClaims", true);
        b.pop().push("fight");
        GIVE_UP_DISTANCE = b.comment("Pirates give up on a ship this many blocks away").defineInRange("giveUpDistance", 150, 48, 512);
        GIVE_UP_SECONDS = b.comment("Pirates give up when they cannot catch a ship for this many seconds").defineInRange("giveUpSeconds", 240, 10, 36000);
        BREAK_BLOCKS = b.comment("Pirate cannonballs break blocks").define("breakBlocks", false);
        PLAYER_CANNON_DAMAGE = b.comment("Damage of a direct hit of a pirate cannonball on a player, as a share of the Small Ships value").defineInRange("playerCannonDamage", 0.35, 0, 1);
        BROADSIDE_SECONDS = b.comment("Seconds between two broadsides of the same pirate ship").defineInRange("broadsideSeconds", 8, 0, 600);
        TOLL_SHARE = b.comment("Share of the cargo pirates take from a ship that gives in").defineInRange("tollShare", 0.25, 0, 1);
        b.pop().push("prize");
        CAPTURE = b.comment("Players can steer a pirate ship after beating her crew").define("capture", false);
        WRECK_MINUTES = b.comment("Minutes until an abandoned pirate ship goes down").defineInRange("abandonedMinutes", 20, 1, 100000);
        b.pop().push("logbook");
        SUNKEN_MINUTES = b.comment("A sunken ship stays at least this many minutes. Only time with players nearby counts. The Small Ships setting is used where it is longer").defineInRange("sunkenMinutes", 120, 0, 100000);
        TELL_WRECKS = b.comment("Tell the last sailors where their ship went down, and let bubbles rise above a wreck").define("tellWrecks", true);
        MARK_ATLAS = b.comment("Mark wrecks and seas where pirates were met in the Boundless Atlas of those who were there").define("markAtlas", true);
        b.pop();
        SPEC = b.build();
    }

    /** 배에 관한 질문은 월드가 열리기 전에도 올 수 있다 */
    public static boolean canCapture() {
        return SPEC.isLoaded() && CAPTURE.get();
    }

    private Config() {
    }
}
