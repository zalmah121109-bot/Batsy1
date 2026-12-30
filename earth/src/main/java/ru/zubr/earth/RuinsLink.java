package ru.zubr.earth;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;

/** С модом на разрушения толчки выбивают из домов опоры. Без него дома только качает. */
final class RuinsLink {
    private RuinsLink() {}

    private static boolean looked;
    private static MethodHandle tremor;

    static void tremor(ServerLevel level, BlockPos at, int radius, int tries) {
        if (!looked) {
            looked = true;
            if (ModList.get().isLoaded("zubrruins")) try {
                tremor = MethodHandles.publicLookup().findStatic(Class.forName("ru.zubr.ruins.Ruins"), "tremor", MethodType.methodType(void.class, ServerLevel.class, BlockPos.class, int.class, int.class));
            } catch (ReflectiveOperationException e) {
                tremor = null; // старая версия
            }
        }
        if (tremor != null) try {
            tremor.invokeExact(level, at, radius, tries);
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }
}
