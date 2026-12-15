package net.unfamily.colossal_reactors.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.unfamily.colossal_reactors.ColossalReactors;
import net.unfamily.colossal_reactors.builder.BuilderBuildLock;
import net.unfamily.colossal_reactors.client.BuilderBuildLockClient;

/** S2C: global builder construction lock state for GUI disable + tooltip. */
public record BuilderBuildLockPayload(
        boolean active,
        BlockPos pos,
        boolean reactor,
        int progressPercent,
        int sizeW,
        int sizeH,
        int sizeD
) implements CustomPacketPayload {

    public static final Type<BuilderBuildLockPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(ColossalReactors.MODID, "builder_build_lock"));

    /** Manual codec: 1.21 StreamCodec.composite tops out at 6 members. */
    public static final StreamCodec<FriendlyByteBuf, BuilderBuildLockPayload> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public BuilderBuildLockPayload decode(FriendlyByteBuf buffer) {
                    boolean active = buffer.readBoolean();
                    BlockPos pos = buffer.readBlockPos();
                    boolean reactor = buffer.readBoolean();
                    int progressPercent = buffer.readVarInt();
                    int sizeW = buffer.readVarInt();
                    int sizeH = buffer.readVarInt();
                    int sizeD = buffer.readVarInt();
                    return new BuilderBuildLockPayload(active, pos, reactor, progressPercent, sizeW, sizeH, sizeD);
                }

                @Override
                public void encode(FriendlyByteBuf buffer, BuilderBuildLockPayload value) {
                    buffer.writeBoolean(value.active());
                    buffer.writeBlockPos(value.pos());
                    buffer.writeBoolean(value.reactor());
                    buffer.writeVarInt(value.progressPercent());
                    buffer.writeVarInt(value.sizeW());
                    buffer.writeVarInt(value.sizeH());
                    buffer.writeVarInt(value.sizeD());
                }
            };

    public static BuilderBuildLockPayload fromSnapshot(BuilderBuildLock.Snapshot snapshot) {
        if (snapshot == null || !snapshot.active()) {
            return new BuilderBuildLockPayload(false, BlockPos.ZERO, true, 0, 0, 0, 0);
        }
        return new BuilderBuildLockPayload(
                true,
                snapshot.pos(),
                snapshot.reactor(),
                snapshot.progressPercent(),
                snapshot.sizeW(),
                snapshot.sizeH(),
                snapshot.sizeD());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BuilderBuildLockPayload packet, IPayloadContext context) {
        context.enqueueWork(() -> BuilderBuildLockClient.apply(packet));
    }
}
