package ru.zubr.earth;

import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Сейсмограф: предупреждает о толчке и показывает, где вулкан и что он задумал. */
public class SeismographItem extends Item {
    SeismographItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        if (!(level instanceof ServerLevel s)) return InteractionResultHolder.success(stack);
        p.getCooldowns().addCooldown(this, 40);
        s.playSound(null, p.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.8F, 1.4F);
        if (level.dimension() != Level.OVERWORLD || !Earth.on(s)) {
            p.sendSystemMessage(Component.translatable("zubrearth.seismo.silent").withStyle(ChatFormatting.GRAY));
            return InteractionResultHolder.consume(stack);
        }
        int left = Earth.data(s).next / 1200;
        p.sendSystemMessage(Component.translatable(left < 3 ? "zubrearth.seismo.soon" : left < 12 ? "zubrearth.seismo.uneasy" : "zubrearth.seismo.calm").withStyle(left < 3 ? ChatFormatting.RED : left < 12 ? ChatFormatting.YELLOW : ChatFormatting.GREEN));
        Optional<Volcano> v = Earth.nearest(s, p.blockPosition());
        if (v.isPresent() && v.get().cone.away(p.getBlockX(), p.getBlockZ()) < 900.0D) {
            Volcano x = v.get();
            boolean near = x.state == Volcano.ASLEEP && x.timer < 6000;
            p.sendSystemMessage(where(p, x.top()).append(" ").append(Component.translatable("zubrearth.seismo.state." + (near ? "stirs" : x.state))));
        } else {
            BlockPos at = s.findNearestMapStructure(TAG, p.blockPosition(), 40, false);
            p.sendSystemMessage(at == null ? Component.translatable("zubrearth.seismo.none") : where(p, at).append(" ").append(Component.translatable("zubrearth.seismo.state.1")));
        }
        return InteractionResultHolder.consume(stack);
    }

    static final net.minecraft.tags.TagKey<net.minecraft.world.level.levelgen.structure.Structure> TAG = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.STRUCTURE, ZubrEarth.id("volcanoes"));

    private static MutableComponent where(Player p, BlockPos at) {
        double dx = at.getX() - p.getX(), dz = at.getZ() - p.getZ();
        // 0 юг, дальше по часовой стрелке
        int side = Mth.floor(Math.toDegrees(Math.atan2(-dx, dz)) / 45.0D + 0.5D) & 7;
        return Component.translatable("zubrearth.seismo.volcano", (int) Math.hypot(dx, dz), Component.translatable("zubrearth.side." + side));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.zubrearth.seismograph.tip").withStyle(ChatFormatting.GRAY));
    }
}
