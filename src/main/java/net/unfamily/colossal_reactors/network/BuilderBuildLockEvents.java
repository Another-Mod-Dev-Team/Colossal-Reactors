package net.unfamily.colossal_reactors.network;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.unfamily.colossal_reactors.builder.BuilderBuildLock;

/** Syncs / maintains the global builder construction lock. */
public final class BuilderBuildLockEvents {

    private BuilderBuildLockEvents() {}

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BuilderBuildLock.sendToPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // Throttle: every 20 ticks is enough for % tooltip; unload checks stay cheap.
        if (event.getServer().getTickCount() % 20 == 0) {
            BuilderBuildLock.serverTick(event.getServer());
        }
    }
}
