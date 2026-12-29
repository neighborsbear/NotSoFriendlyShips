package com.neighborsbear.notsofriendlyships.sea;

import bear.boundlessatlas.net.Net;
import bear.boundlessatlas.server.Cartographer;
import bear.boundlessatlas.server.MapActions;
import bear.boundlessatlas.server.Survey;
import bear.boundlessatlas.survey.Pin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import pepjebs.mapatlases.utils.AtlasLookup;

/** Boundless Atlas 지도책의 표시. 그 모드가 없으면 아무 일도 하지 않는다. */
final class AtlasLink {
    static final boolean LOADED = ModList.get().isLoaded("boundless_atlas");
    /** Boundless Atlas의 아이콘 번호 */
    static final int ANCHOR = 19, SKULL = 25;

    /** 표시를 넣거나 뺀다. 지도책을 지니지 않아 아직 못 했으면 거짓. */
    static boolean mark(ServerPlayer player, ResourceLocation dim, int x, int z, int icon, String name, boolean beam, boolean remove) {
        return LOADED && Atlas.mark(player, new Pin(dim, x, z, icon, name, beam), remove);
    }

    /** 그 모드가 있을 때만 읽히는 부분 */
    private static final class Atlas {
        static boolean mark(ServerPlayer player, Pin pin, boolean remove) {
            ItemStack atlas = AtlasLookup.getAtlasFromPlayerByConfig(player);
            if (atlas.isEmpty() || player.isSpectator()) return false;
            MapActions.editPin(new Net.EditPin(pin, remove), player);
            Survey survey = Cartographer.survey(player, atlas);
            return survey != null && survey.pins.contains(pin) != remove;
        }
    }

    private AtlasLink() {
    }
}
