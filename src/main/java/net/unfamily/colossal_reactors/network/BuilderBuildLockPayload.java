package net.unfamily.colossal_reactors.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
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
            Identifier.fromNamespaceAndPath(ColossalReactors.MODID, "builder_build_lock"));

    public static final StreamCodec<FriendlyByteBuf, BuilderBuildLockPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL,
            BuilderBuildLockPayload::active,
            BlockPos.STREAM_CODEC,
            BuilderBuildLockPayload::pos,
            ByteBufCodecs.BOOL,
            BuilderBuildLockPayload::reactor,
            ByteBufCodecs.VAR_INT,
            BuilderBuildLockPayload::progressPercent,
            ByteBufCodecs.VAR_INT,
            BuilderBuildLockPayload::sizeW,
            ByteBufCodecs.VAR_INT,
            BuilderBuildLockPayload::sizeH,
            ByteBufCodecs.VAR_INT,
            BuilderBuildLockPayload::sizeD,
            BuilderBuildLockPayload::new
    );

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
