package ru.zubr.ruins;

import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** Уровень: показывает, где постройка держится крепко, а где на честном слове. */
public class GaugeItem extends Item {
    GaugeItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        if (!(c.getLevel() instanceof ServerLevel level) || !(c.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        BlockPos at = c.getClickedPos();
        int kind = Matter.of(level.getBlockState(at));
        level.playSound(null, at, SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 0.7F, 1.3F);
        if (kind <= 0) {
            player.displayClientMessage(Component.translatable(kind == Matter.GROUND ? "zubrruins.gauge.ground" : "zubrruins.gauge.nothing"), true);
            return InteractionResult.CONSUME;
        }
        Stress s = new Stress(level, Map.of(), List.of(at));
        s.solve();
        int i = s.find(at), cost = s.before[i], reach = s.reach[i];
        if (cost > reach) player.displayClientMessage(Component.translatable("zubrruins.gauge.loose").withStyle(ChatFormatting.DARK_PURPLE), true);
        else player.displayClientMessage(Component.translatable("zubrruins.gauge.reach", cost, reach)
                .withStyle(cost * 3 <= reach ? ChatFormatting.GREEN : cost * 3 <= reach * 2 ? ChatFormatting.YELLOW : ChatFormatting.RED), true);
        int shown = 0;
        for (int k = 0; k < s.cells.size() && shown < 500; k++) {
            BlockPos p = BlockPos.of(s.cells.getLong(k));
            if (p.distSqr(at) > 100.0D) continue;
            float f = s.before[k] > s.reach[k] ? -1.0F : (float) s.before[k] / s.reach[k];
            int red = Math.min(255, (int) (f * 510.0F)), green = Math.min(255, (int) (510.0F - f * 510.0F));
            ColorParticleOption dust = ColorParticleOption.create(ZubrRuins.MARK.get(), 0xFF000000 | (f < 0.0F ? 0x9933E6 : red << 16 | green << 8 | 26));
            for (Direction d : Direction.values()) {
                if (Matter.of(level.getBlockState(p.relative(d))) != Matter.NOTHING) continue;
                level.sendParticles(player, dust, true, p.getX() + 0.5D + d.getStepX() * 0.58D, p.getY() + 0.5D + d.getStepY() * 0.58D, p.getZ() + 0.5D + d.getStepZ() * 0.58D, 1, 0, 0, 0, 0);
                shown++;
            }
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.zubrruins.spirit_level.tip").withStyle(ChatFormatting.GRAY));
    }
}
