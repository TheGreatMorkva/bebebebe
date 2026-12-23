package absolutelyaya.ultracraft.compat;

import absolutelyaya.ultracraft.HivelData;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Optional compatibility with GokiStats 1.2.9 (Minecraft 1.12.2).
 *
 * GokiStats applies its Swimming stat from PlayerTickEvent.START by calling
 * EntityPlayer.move() directly. That extra movement fights Ultracraft's own
 * dash/slide/slam velocity controller when both mods are active underwater.
 *
 * We temporarily hide only the Swimming level for the duration of that player
 * tick while an Ultracraft movement ability is active, then restore the exact
 * saved value at END. The stat is untouched at all other times and no hard
 * dependency on GokiStats is added.
 */
public final class GokiStatsCompat
{
	// GokiStats 1.2.9's Stats.SWIMMING registry key (verified from its supplied JAR).
	private static final String SWIMMING_STAT_KEY = "grpg_Swimming";
	private static final String PLAYER_PERSISTED_KEY = "PlayerPersisted";
	private static final String GOKI_STATS_KEY = "gokistats_Stats";

	private static final Map<UUID, Integer> suspendedLevels = new ConcurrentHashMap<>();

	private GokiStatsCompat() {}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void onPlayerTickStart(TickEvent.PlayerTickEvent event)
	{
		if(event.phase != TickEvent.Phase.START || !Loader.isModLoaded("gokistats"))
			return;

		EntityPlayer player = event.player;
		if(!player.isInWater())
			return;

		HivelData data = HivelData.of(player);
		if(!data.enabled || !(data.sliding || data.slamming || data.isDashing()))
			return;

		NBTTagCompound entityData = player.getEntityData();
		if(!entityData.hasKey(PLAYER_PERSISTED_KEY, 10))
			return;
		NBTTagCompound persisted = entityData.getCompoundTag(PLAYER_PERSISTED_KEY);
		if(!persisted.hasKey(GOKI_STATS_KEY, 10))
			return;
		NBTTagCompound stats = persisted.getCompoundTag(GOKI_STATS_KEY);
		if(!stats.hasKey(SWIMMING_STAT_KEY, 99))
			return;

		UUID id = player.getUniqueID();
		// Keep the original value if another START event is unexpectedly delivered.
		if(suspendedLevels.containsKey(id))
			return;

		int originalLevel = stats.getInteger(SWIMMING_STAT_KEY);
		if(originalLevel <= 0)
			return;

		suspendedLevels.put(id, originalLevel);
		stats.setInteger(SWIMMING_STAT_KEY, 0);
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onPlayerTickEnd(TickEvent.PlayerTickEvent event)
	{
		if(event.phase != TickEvent.Phase.END || !Loader.isModLoaded("gokistats"))
			return;

		Integer originalLevel = suspendedLevels.remove(event.player.getUniqueID());
		if(originalLevel == null)
			return;

		NBTTagCompound entityData = event.player.getEntityData();
		if(!entityData.hasKey(PLAYER_PERSISTED_KEY, 10))
			return;
		NBTTagCompound persisted = entityData.getCompoundTag(PLAYER_PERSISTED_KEY);
		if(!persisted.hasKey(GOKI_STATS_KEY, 10))
			return;

		persisted.getCompoundTag(GOKI_STATS_KEY).setInteger(SWIMMING_STAT_KEY, originalLevel);
	}
}
