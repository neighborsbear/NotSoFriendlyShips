package bear.boundlessatlas.survey;

import net.minecraft.resources.ResourceLocation;

public record Pin(ResourceLocation dim, int x, int z, int style, String name, boolean beacon, String art) {
    public Pin(ResourceLocation dim, int x, int z, int style, String name, boolean beacon) {
        this(dim, x, z, style, name, beacon, "");
    }
}
