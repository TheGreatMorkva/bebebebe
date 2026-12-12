package absolutelyaya.ultracraft;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Общие события (обе стороны) и серверный тик игрока. */
public class HivelEvents
{
	@SubscribeEvent
	public void onPlayerTick(TickEvent.PlayerTickEvent e)
	{
		if(e.phase != TickEvent.Phase.END || e.player.world.isRemote)
			return;
		EntityPlayer p = e.player;
		HivelData d = HivelData.of(p);
		d.tick(p);
		HivelCommon.applySpeed(p, d);
		HivelCommon.applySize(p, d);
		HivelCommon.applyAirControl(p, d);
		if(HivelCommon.isActive(p, d) && !HivelConfig.drowning && p.getAir() < 300)
			p.setAir(300);
	}
	
	@SubscribeEvent
	public void onLogout(PlayerEvent.PlayerLoggedOutEvent e)
	{
		HivelData.remove(e.player.getUniqueID());
	}
	
	@SubscribeEvent
	public void onFall(LivingFallEvent e)
	{
		if(!(e.getEntityLiving() instanceof EntityPlayer))
			return;
		EntityPlayer p = (EntityPlayer)e.getEntityLiving();
		if(HivelCommon.isActive(p, HivelData.of(p)) && !HivelConfig.fallDamage)
			e.setCanceled(true);
	}
	
	@SubscribeEvent
	public void onAttack(LivingAttackEvent e)
	{
		if(!(e.getEntityLiving() instanceof EntityPlayer) || e.getEntityLiving().world.isRemote)
			return;
		EntityPlayer p = (EntityPlayer)e.getEntityLiving();
		if(HivelData.of(p).isDashing() && !e.getSource().canHarmInCreative())
			e.setCanceled(true); //неуязвимость во время рывка
	}
	
	@SubscribeEvent
	public void onDamage(LivingDamageEvent e)
	{
		if(!(e.getEntityLiving() instanceof EntityPlayer) || e.getEntityLiving().world.isRemote)
			return;
		EntityPlayer p = (EntityPlayer)e.getEntityLiving();
		DamageSource s = e.getSource();
		if(HivelCommon.isActive(p, HivelData.of(p)) && !s.isFireDamage() && s != DamageSource.DROWN && s != DamageSource.STARVE)
			p.hurtResistantTime = 11 + HivelConfig.iFrames; //короткие кадры неуязвимости
	}
	
	@SubscribeEvent
	public void onJump(LivingEvent.LivingJumpEvent e)
	{
		if(!(e.getEntityLiving() instanceof EntityPlayer))
			return;
		EntityPlayer p = (EntityPlayer)e.getEntityLiving();
		if(HivelCommon.isActive(p, HivelData.of(p)))
			p.motionY += 0.1f * Math.max(HivelConfig.jumpBoost + (p.isInWater() ? 0.5f : 0f), 0);
	}
}
