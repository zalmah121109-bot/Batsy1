package ru.zubr.ruins;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;

/** Кувалда: сносит кусок стены три на три. Крадучись бьёт по одному блоку. */
public class HammerItem extends PickaxeItem {
    HammerItem() {
        super(Tiers.IRON, new Item.Properties().durability(700).attributes(createAttributes(Tiers.IRON, 6.0F, -3.3F)));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.zubrruins.sledgehammer.tip").withStyle(ChatFormatting.GRAY));
    }
}
