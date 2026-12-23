package absolutelyaya.ultracraft.compat;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.Loader;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Optional GokiStats 1.2.9 integration for Minecraft 1.12.2.
 *
 * No GokiStats classes are referenced in the bytecode. All access is reflective,
 * so Ultracraft still loads and runs normally when GokiStats is absent.
 */
public final class GokiStatsCompat
{
    private static final String MOD_ID = "gokistats";
    private static final String STATS_CLASS = "net.infstudio.goki.api.stat.Stats";
    private static final String STAT_BASE_CLASS = "net.infstudio.goki.api.stat.StatBase";
    private static final String DATA_HELPER_CLASS = "net.infstudio.goki.common.utils.DataHelper";

    private static boolean initialized;
    private static boolean available;
    private static Field leaperHorizontalField;
    private static Field leaperVerticalField;
    private static Field swimmingField;
    private static Method getBonusMethod;
    private static Method getPlayerStatLevelMethod;

    private GokiStatsCompat() {}

    private static void initialize()
    {
        if(initialized)
            return;
        initialized = true;

        if(!Loader.isModLoaded(MOD_ID))
            return;

        try
        {
            ClassLoader loader = GokiStatsCompat.class.getClassLoader();
            Class<?> statsClass = Class.forName(STATS_CLASS, true, loader);
            Class<?> statBaseClass = Class.forName(STAT_BASE_CLASS, true, loader);
            Class<?> dataHelperClass = Class.forName(DATA_HELPER_CLASS, true, loader);

            leaperHorizontalField = statsClass.getField("LEAPER_H");
            leaperVerticalField = statsClass.getField("LEAPER_V");
            swimmingField = statsClass.getField("SWIMMING");
            getBonusMethod = statBaseClass.getMethod("getBonus", EntityPlayer.class);
            getPlayerStatLevelMethod = dataHelperClass.getMethod("getPlayerStatLevel", EntityPlayer.class, statBaseClass);
            available = true;
        }
        catch(Throwable ignored)
        {
            // A different GokiStats build or an API error must never break Ultracraft.
            available = false;
        }
    }

    private static Object getStat(Field field)
    {
        try
        {
            return field.get(null);
        }
        catch(Throwable ignored)
        {
            return null;
        }
    }

    private static float getBonus(EntityPlayer player, Field field)
    {
        if(player == null)
            return 0f;
        initialize();
        if(!available)
            return 0f;
        try
        {
            Object stat = getStat(field);
            if(stat == null)
                return 0f;
            Object value = getBonusMethod.invoke(stat, player);
            return value instanceof Number ? Math.max(0f, ((Number)value).floatValue()) : 0f;
        }
        catch(Throwable ignored)
        {
            return 0f;
        }
    }

    /** GokiStats LeaperV: applies the same multiplicative bonus to Ultracraft vertical jump impulses. */
    public static float getVerticalJumpMultiplier(EntityPlayer player)
    {
        initialize();
        return 1f + getBonus(player, leaperVerticalField);
    }

    /** GokiStats LeaperH: applies the same multiplicative bonus to Ultracraft jump horizontal impulses. */
    public static float getHorizontalJumpMultiplier(EntityPlayer player)
    {
        initialize();
        return 1f + getBonus(player, leaperHorizontalField);
    }

    /**
     * GokiStats Swimming uses (1 + 0.25 * stat level) as its movement multiplier.
     * Ultracraft disables vanilla sprinting while its movement mode is active, so
     * its own underwater impulses receive that multiplier here instead.
     */
    public static float getSwimmingMultiplier(EntityPlayer player)
    {
        if(player == null || !player.isInWater())
            return 1f;
        initialize();
        if(!available)
            return 1f;
        try
        {
            Object stat = getStat(swimmingField);
            if(stat == null)
                return 1f;
            Object value = getPlayerStatLevelMethod.invoke(null, player, stat);
            int level = value instanceof Number ? Math.max(0, ((Number)value).intValue()) : 0;
            return 1f + level * 0.25f;
        }
        catch(Throwable ignored)
        {
            return 1f;
        }
    }
}
