package ru.betsy;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import ru.betsy.client.ScareOverlay;

/** Всё, что отличается между версиями игры. */
public final class Platform {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private Platform() {}

    public record Scare(int variant) {
        static void encode(Scare msg, FriendlyByteBuf buf) {
            buf.writeVarInt(msg.variant);
        }

        static Scare decode(FriendlyByteBuf buf) {
            return new Scare(buf.readVarInt());
        }

        static void handle(Scare msg, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context context = ctx.get();
            if (context.getDirection().getReceptionSide().isClient()) {
                context.enqueueWork(() -> ScareOverlay.trigger(msg.variant));
            }
            context.setPacketHandled(true);
        }
    }

    public static void registerPackets() {
        CHANNEL.registerMessage(0, Scare.class, Scare::encode, Scare::decode, Scare::handle);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(BetsyMod.ID, path);
    }

    public static void setStepHeight(BetsyEntity entity, float height) {
        entity.setMaxUpStep(height);
    }

    public static Block scratches() {
        return BetsyMod.SCRATCHES.get();
    }

    public static Block tracks() {
        return BetsyMod.TRACKS.get();
    }

    public static EntityType<BetsyEntity> entityType() {
        return BetsyMod.SKREZHET.get();
    }

    public static void sendScare(ServerPlayer player, int variant) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Scare(variant));
    }

    public static void damageMask(ItemStack stack, ServerPlayer player) {
        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.HEAD));
    }
}
