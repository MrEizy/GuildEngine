package net.zic.guildengine.client.map;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.zic.guildengine.GuildEngine;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class GuildMapTextureCache {

    private static final int MAX_TEXTURES = 384;
    private static final LinkedHashMap<GuildMapTileKey, Entry> CACHE = new LinkedHashMap<>(64, 0.75F, true);
    private static final Set<GuildMapTileKey> STALE = new LinkedHashSet<>();

    private GuildMapTextureCache() {
    }

    public static synchronized Identifier textureFor(GuildMapTileKey key) {
        Entry existing = CACHE.get(key);
        if (existing != null) {
            if (STALE.contains(key)) {
                int[] pixels = GuildMapTileStore.resolveForRender(key);
                if (pixels != null) {
                    upload(existing.texture(), pixels);
                    STALE.remove(key);
                }
            }
            return existing.id();
        }

        int[] pixels = GuildMapTileStore.resolveForRender(key);
        if (pixels == null) {
            return null;
        }

        NativeImage image = imageFrom(pixels);
        Identifier id = Identifier.fromNamespaceAndPath(
                GuildEngine.MODID,
                "dynamic_map/" + Integer.toHexString(key.hashCode()) + "_" + key.lod()
        );
        DynamicTexture texture = new DynamicTexture(() -> "GuildEngine map tile", image);
        Minecraft.getInstance().getTextureManager().register(id, texture);
        texture.upload();
        CACHE.put(key, new Entry(id, texture));
        STALE.remove(key);
        trim();
        return id;
    }

    public static synchronized void invalidate(GuildMapTileKey key) {
        if (CACHE.containsKey(key)) {
            STALE.add(key);
        }
    }

    public static synchronized void clear() {
        for (Entry entry : CACHE.values()) {
            Minecraft.getInstance().getTextureManager().release(entry.id());
        }
        CACHE.clear();
        STALE.clear();
    }

    private static void upload(DynamicTexture texture, int[] pixels) {
        NativeImage image = texture.getPixels();
        if (image == null || image.getWidth() != GuildMapTileStore.TILE_PIXELS || image.getHeight() != GuildMapTileStore.TILE_PIXELS) {
            texture.setPixels(imageFrom(pixels));
        } else {
            for (int z = 0; z < GuildMapTileStore.TILE_PIXELS; z++) {
                for (int x = 0; x < GuildMapTileStore.TILE_PIXELS; x++) {
                    image.setPixel(x, z, pixels[z * GuildMapTileStore.TILE_PIXELS + x]);
                }
            }
        }
        texture.upload();
    }

    private static NativeImage imageFrom(int[] pixels) {
        NativeImage image = new NativeImage(GuildMapTileStore.TILE_PIXELS, GuildMapTileStore.TILE_PIXELS, false);
        for (int z = 0; z < GuildMapTileStore.TILE_PIXELS; z++) {
            for (int x = 0; x < GuildMapTileStore.TILE_PIXELS; x++) {
                image.setPixel(x, z, pixels[z * GuildMapTileStore.TILE_PIXELS + x]);
            }
        }
        return image;
    }

    private static void trim() {
        while (CACHE.size() > MAX_TEXTURES) {
            Map.Entry<GuildMapTileKey, Entry> eldest = CACHE.entrySet().iterator().next();
            CACHE.remove(eldest.getKey());
            STALE.remove(eldest.getKey());
            Minecraft.getInstance().getTextureManager().release(eldest.getValue().id());
        }
    }

    private record Entry(Identifier id, DynamicTexture texture) {
    }
}
