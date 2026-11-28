package dev.obsidian.client.mixin;

import dev.obsidian.client.module.ActivityInspector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Schacht-Alarm, zweiter Weg: direkt an den Paketen vom Server.
 * Die Handler laufen erst auf dem Netzwerk-Thread an und werden dann auf dem
 * Spiel-Thread nochmal ausgefuehrt - wir reagieren nur auf dem Spiel-Thread,
 * dort steht am Anfang noch der alte Block in der Welt.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method = "handleBlockUpdate(Lnet/minecraft/network/protocol/game/ClientboundBlockUpdatePacket;)V",
            at = @At("HEAD"), require = 0)
    private void obsidian$blockUpdate(ClientboundBlockUpdatePacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || !mc.isSameThread()) return;
        ActivityInspector.onServerBlockChange(packet.getPos(), level.getBlockState(packet.getPos()),
                packet.getBlockState(), ActivityInspector.SRC_PACKET);
    }

    @Inject(method = "handleChunkBlocksUpdate(Lnet/minecraft/network/protocol/game/ClientboundSectionBlocksUpdatePacket;)V",
            at = @At("HEAD"), require = 0)
    private void obsidian$sectionUpdate(ClientboundSectionBlocksUpdatePacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || !mc.isSameThread()) return;
        packet.runUpdates((pos, state) -> ActivityInspector.onServerBlockChange(pos, level.getBlockState(pos),
                state, ActivityInspector.SRC_SECTION));
    }
}
