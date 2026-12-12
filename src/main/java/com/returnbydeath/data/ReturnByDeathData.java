package com.returnbydeath.data;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ReturnByDeathData extends SavedData {
    private static final String DATA_NAME = "returnbydeath_player_data";
    private final Map<UUID, Checkpoint> checkpoints = new HashMap<>();
    private final Set<UUID> pendingReturns = new HashSet<>();

    public record Checkpoint(ResourceKey<Level> dimension, double x, double y, double z, float yaw, float pitch) {}

    public static ReturnByDeathData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
            new Factory<>(ReturnByDeathData::new, ReturnByDeathData::load, DataFixTypes.LEVEL),
            DATA_NAME
        );
    }

    public static ReturnByDeathData load(CompoundTag tag, HolderLookup.Provider registries) {
        ReturnByDeathData data = new ReturnByDeathData();
        ListTag entries = tag.getList("Checkpoints", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            try {
                UUID playerId = entry.getUUID("Player");
                ResourceLocation dimensionId = ResourceLocation.parse(entry.getString("Dimension"));
                ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, dimensionId);
                data.checkpoints.put(playerId, new Checkpoint(
                    dimension, entry.getDouble("X"), entry.getDouble("Y"), entry.getDouble("Z"),
                    entry.getFloat("Yaw"), entry.getFloat("Pitch")
                ));
            } catch (RuntimeException ignored) {
                // Skip malformed entries without preventing world loading.
            }
        }

        ListTag pending = tag.getList("PendingReturns", Tag.TAG_COMPOUND);
        for (int i = 0; i < pending.size(); i++) {
            try {
                data.pendingReturns.add(pending.getCompound(i).getUUID("Player"));
            } catch (RuntimeException ignored) {
                // Skip malformed pending entries.
            }
        }
        return data;
    }

    public boolean hasCheckpoint(UUID playerId) {
        return checkpoints.containsKey(playerId);
    }

    public void setCheckpoint(ServerPlayer player) {
        checkpoints.put(player.getUUID(), new Checkpoint(
            player.level().dimension(), player.getX(), player.getY(), player.getZ(),
            player.getYRot(), player.getXRot()
        ));
        setDirty();
    }

    public Checkpoint getCheckpoint(UUID playerId) {
        return checkpoints.get(playerId);
    }

    public void markReturnPending(UUID playerId) {
        pendingReturns.add(playerId);
        setDirty();
    }

    public boolean consumePendingReturn(UUID playerId) {
        boolean pending = pendingReturns.remove(playerId);
        if (pending) setDirty();
        return pending;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag entries = new ListTag();
        checkpoints.forEach((playerId, checkpoint) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Player", playerId);
            entry.putString("Dimension", checkpoint.dimension().location().toString());
            entry.putDouble("X", checkpoint.x());
            entry.putDouble("Y", checkpoint.y());
            entry.putDouble("Z", checkpoint.z());
            entry.putFloat("Yaw", checkpoint.yaw());
            entry.putFloat("Pitch", checkpoint.pitch());
            entries.add(entry);
        });
        tag.put("Checkpoints", entries);

        ListTag pending = new ListTag();
        for (UUID playerId : pendingReturns) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Player", playerId);
            pending.add(entry);
        }
        tag.put("PendingReturns", pending);
        return tag;
    }
}
