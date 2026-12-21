package mekanism.common.steelpact;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import mekanism.common.Mekanism;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.server.ServerLifecycleHooks;

/**
 * Reflection bridge forwarding Mekanism radiation events directly into
 * HBM SteelPact Edition's unified radiation system (1 Sv = 100 RAD).
 *
 * When HBM is not loaded, calls safely no-op so Mekanism stays standalone-safe.
 */
public final class HbmRadiationBridge {

    public static final double SV_TO_RAD = 100.0D;

    private static volatile boolean initialized;
    private static volatile boolean available;
    private static Object proxyInstance;
    private static Method incrementRadMethod;
    private static Method getRadiationMethod;
    private static Method contaminateMethod;
    private static Object hazardRadiation;
    private static Object contaminationHazmat;

    private HbmRadiationBridge() {
    }

    private static void ensureInit() {
        if (initialized) {
            return;
        }
        synchronized (HbmRadiationBridge.class) {
            if (initialized) {
                return;
            }
            if (!ModList.get().isLoaded("hbm")) {
                available = false;
                initialized = true;
                return;
            }
            try {
                Class<?> crmClass = Class.forName("com.hbm.handler.radiation.ChunkRadiationManager");
                Field proxyField = crmClass.getField("proxy");
                proxyInstance = proxyField.get(null);
                Class<?> proxyClass = proxyInstance.getClass();
                incrementRadMethod = proxyClass.getMethod("incrementRad", Level.class, BlockPos.class, double.class);
                getRadiationMethod = proxyClass.getMethod("getRadiation", Level.class, BlockPos.class);

                Class<?> contUtilClass = Class.forName("com.hbm.util.ContaminationUtil");
                Class<?> hazardTypeClass = Class.forName("com.hbm.util.ContaminationUtil$HazardType");
                Class<?> contTypeClass = Class.forName("com.hbm.util.ContaminationUtil$ContaminationType");
                contaminateMethod = contUtilClass.getMethod("contaminate", LivingEntity.class, hazardTypeClass, contTypeClass, double.class);
                hazardRadiation = Enum.valueOf(hazardTypeClass.asSubclass(Enum.class), "RADIATION");
                contaminationHazmat = Enum.valueOf(contTypeClass.asSubclass(Enum.class), "HAZMAT");

                available = true;
                Mekanism.logger.info("[SteelPact] Bridged Mekanism radiation -> HBM unified radiation system (1 Sv = 100 RAD).");
            } catch (Throwable t) {
                available = false;
                Mekanism.logger.warn("[SteelPact] Failed to bind HBM radiation API; Mekanism radiation will be disabled.", t);
            }
            initialized = true;
        }
    }

    public static boolean isAvailable() {
        ensureInit();
        return available;
    }

    public static void addChunkRadiation(ResourceKey<Level> dimension, BlockPos pos, double sieverts) {
        if (sieverts <= 0 || !isAvailable()) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        ServerLevel level = server.getLevel(dimension);
        if (level == null) {
            return;
        }
        try {
            incrementRadMethod.invoke(proxyInstance, level, pos, sieverts * SV_TO_RAD);
        } catch (Throwable t) {
            Mekanism.logger.debug("[SteelPact] HBM incrementRad failed", t);
        }
    }

    public static double getChunkRadiationSv(ResourceKey<Level> dimension, BlockPos pos) {
        if (!isAvailable()) {
            return 0.0D;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return 0.0D;
        }
        ServerLevel level = server.getLevel(dimension);
        if (level == null) {
            return 0.0D;
        }
        try {
            Object res = getRadiationMethod.invoke(proxyInstance, level, pos);
            if (res instanceof Number n) {
                return n.doubleValue() / SV_TO_RAD;
            }
        } catch (Throwable t) {
            Mekanism.logger.debug("[SteelPact] HBM getRadiation failed", t);
        }
        return 0.0D;
    }

    public static void contaminateEntity(LivingEntity entity, double sieverts) {
        if (entity == null || sieverts <= 0 || entity.level().isClientSide() || !isAvailable()) {
            return;
        }
        try {
            contaminateMethod.invoke(null, entity, hazardRadiation, contaminationHazmat, sieverts * SV_TO_RAD);
        } catch (Throwable t) {
            Mekanism.logger.debug("[SteelPact] HBM contaminate failed", t);
        }
    }
}
