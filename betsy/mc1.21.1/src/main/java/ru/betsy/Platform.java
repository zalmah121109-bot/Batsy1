package ru.betsy;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.network.PacketDistributor;

/** Всё, что отличается между версиями игры. */
public final class Platform {
    private Platform() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(BetsyMod.ID, path);
    }

    public static void setStepHeight(BetsyEntity entity, float height) {
        entity.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(height);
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
        PacketDistributor.sendToPlayer(player, new ScarePayload(variant));
    }

    public static void damageMask(ItemStack stack, ServerPlayer player) {
        stack.hurtAndBreak(1, player, EquipmentSlot.HEAD);
    }
}
