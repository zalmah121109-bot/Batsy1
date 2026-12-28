package ru.zubr.ruins.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.zubr.ruins.Ruins;

/** Любая замена блока: рукой, взрывом, огнём, поршнем. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    @Inject(method = "onBlockStateChange", at = @At("HEAD"))
    private void zubrruins$changed(BlockPos pos, BlockState old, BlockState now, CallbackInfo ci) {
        Ruins.changed((ServerLevel) (Object) this, pos, old, now);
    }
}
