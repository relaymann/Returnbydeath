package com.returnbydeath.events;

import com.returnbydeath.data.ReturnByDeathData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

public final class ReturnByDeathEvents {
    private ReturnByDeathEvents() {}

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ReturnByDeathData data = ReturnByDeathData.get(player.getServer());
        if (!data.hasCheckpoint(player.getUUID())) data.setCheckpoint(player);
    }

    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ReturnByDeathData.get(player.getServer()).recordDeath(
            player.getUUID(),
            event.getSource().getMsgId()
        );
    }

    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        ReturnByDeathData data = ReturnByDeathData.get(server);
        if (!data.consumePendingReturn(player.getUUID())) return;

        ReturnByDeathData.Checkpoint checkpoint = data.getCheckpoint(player.getUUID());
        if (checkpoint == null) return;

        ServerLevel destination = server.getLevel(checkpoint.dimension());
        if (destination == null) destination = server.overworld();

        player.teleportTo(destination, checkpoint.x(), checkpoint.y(), checkpoint.z(),
            checkpoint.yaw(), checkpoint.pitch());
    }
}
