package jp.main.taikun.astralsingularity.network;

import jp.main.taikun.astralsingularity.AstralSingularity;
import jp.main.taikun.astralsingularity.tile.TileSingularityMachine;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

public final class ASPNetwork {

    private static final String VERSION = "1";

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(AstralSingularity.rl("main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    private ASPNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(0, MachineSetting.class, MachineSetting::encode, MachineSetting::decode,
                MachineSetting::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendSetting(BlockPos pos, int key, int value) {
        CHANNEL.sendToServer(new MachineSetting(pos, key, value));
    }

    /** 画面からの設定。送った人が開いている機械だけを変えられる。 */
    record MachineSetting(BlockPos pos, int key, int value) {

        void encode(FriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
            buf.writeVarInt(key);
            buf.writeVarInt(value);
        }

        static MachineSetting decode(FriendlyByteBuf buf) {
            return new MachineSetting(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt());
        }

        void handle(Supplier<NetworkEvent.Context> context) {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player != null && player.containerMenu instanceof MekanismTileContainer<?> container
                        && container.getTileEntity() instanceof TileSingularityMachine tile
                        && tile.getBlockPos().equals(pos)) {
                    tile.handleSetting(key, value);
                }
            });
            context.get().setPacketHandled(true);
        }
    }
}
