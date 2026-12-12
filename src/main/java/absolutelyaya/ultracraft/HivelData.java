package absolutelyaya.ultracraft;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Состояние High Velocity Mode игрока (аналог HivelComponent + WingDataComponent). Отдельные карты для клиента и сервера. */
public final class HivelData
{
	static final Map<UUID, HivelData> CLIENT = new ConcurrentHashMap<>();
	static final Map<UUID, HivelData> SERVER = new ConcurrentHashMap<>();
	
	public static HivelData of(EntityPlayer p)
	{
		return (p.world.isRemote ? CLIENT : SERVER).computeIfAbsent(p.getUniqueID(), k -> new HivelData());
	}
	
	public static void remove(UUID id)
	{
		SERVER.remove(id);
	}
	
	public boolean enabled, sliding, slamming, ignoreSlowdown, slideSized;
	public float stamina = 90f, lastStamina, maxNoSlowdown;
	public int dashingTicks = -2, slamDamageCooldown;
	
	public boolean isSliding()
	{
		return enabled && sliding;
	}
	
	public boolean isSlamming()
	{
		return enabled && slamming;
	}
	
	public boolean isDashing()
	{
		return dashingTicks > 0;
	}
	
	public boolean wasDashing()
	{
		return dashingTicks + 1 >= 0;
	}
	
	public void onDash()
	{
		dashingTicks = HivelConfig.dashTicks;
		ignoreSlowdown = false;
	}
	
	public void onDashJump()
	{
		dashingTicks = -2;
	}
	
	public void cancelDash()
	{
		dashingTicks = -2;
	}
	
	public void setIgnoreSlowdown(EntityPlayer p, boolean b)
	{
		ignoreSlowdown = b;
		maxNoSlowdown = (float)Math.sqrt(p.motionX * p.motionX + p.motionZ * p.motionZ);
	}
	
	public boolean consumeStamina(EntityPlayer p)
	{
		if(p.isCreative())
			return true;
		if(stamina >= 30)
		{
			stamina = Math.max(stamina - 30, 0);
			return true;
		}
		p.playSound(SoundEvents.BLOCK_DISPENSER_FAIL, 0.5f, 1.8f);
		return false;
	}
	
	/** Раз в тик (клиент и сервер). */
	public void tick(EntityPlayer p)
	{
		if(dashingTicks > -60)
			dashingTicks--;
		if(slamDamageCooldown > 0)
			slamDamageCooldown--;
		if(!p.world.isRemote)
			return;
		if(stamina < 90 && !isSliding())
		{
			lastStamina = stamina;
			stamina = Math.min(90, stamina + HivelConfig.staminaRegen);
			if(lastStamina % 30f > stamina % 30f)
				p.playSound(SoundEvents.UI_BUTTON_CLICK, 0.2f, 1f + stamina / 30f * 0.1f);
		}
	}
}
