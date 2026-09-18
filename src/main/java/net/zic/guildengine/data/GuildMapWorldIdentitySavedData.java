package net.zic.guildengine.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.zic.guildengine.GuildEngine;

import java.util.UUID;

public final class GuildMapWorldIdentitySavedData extends SavedData {

    private static final Codec<GuildMapWorldIdentitySavedData> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING
                            .optionalFieldOf("world_id", "")
                            .forGetter(data -> data.worldId.toString())
            ).apply(instance, GuildMapWorldIdentitySavedData::new));

    public static final SavedDataType<GuildMapWorldIdentitySavedData> TYPE =
            new SavedDataType<>(
                    Identifier.fromNamespaceAndPath(GuildEngine.MODID, "map_world_identity"),
                    GuildMapWorldIdentitySavedData::new,
                    CODEC
            );

    private final UUID worldId;

    public GuildMapWorldIdentitySavedData() {
        this.worldId = UUID.randomUUID();
        setDirty();
    }

    private GuildMapWorldIdentitySavedData(String storedWorldId) {
        UUID parsed = parse(storedWorldId);
        this.worldId = parsed == null ? UUID.randomUUID() : parsed;
        if (parsed == null) {
            setDirty();
        }
    }

    public static GuildMapWorldIdentitySavedData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public UUID worldId() {
        return worldId;
    }

    private static UUID parse(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException | NullPointerException ignored) {
            return null;
        }
    }
}
