package ru.zubr.weather;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

/** Связь с модом на разрушения. Без него буря дома не трогает. */
final class RuinsLink {
    private RuinsLink() {}

    private static boolean looked;
    private static MethodHandle rip, gale;

    static boolean here() {
        if (!looked) {
            looked = true;
            if (ModList.get().isLoaded("zubrruins")) try {
                Class<?> c = Class.forName("ru.zubr.ruins.Ruins");
                rip = MethodHandles.publicLookup().findStatic(c, "rip", MethodType.methodType(boolean.class, ServerLevel.class, BlockPos.class, Vec3.class, float.class));
                gale = MethodHandles.publicLookup().findStatic(c, "gale", MethodType.methodType(int.class, ServerLevel.class, BlockPos.class, Vec3.class, float.class));
            } catch (ReflectiveOperationException e) {
                rip = gale = null; // старая версия мода на разрушения
            }
        }
        return gale != null;
    }

    static boolean rip(ServerLevel level, BlockPos p, Vec3 v, float force) {
        try {
            return (boolean) rip.invokeExact(level, p, v, force);
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    static int gale(ServerLevel level, BlockPos p, Vec3 wind, float force) {
        try {
            return (int) gale.invokeExact(level, p, wind, force);
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }
}
