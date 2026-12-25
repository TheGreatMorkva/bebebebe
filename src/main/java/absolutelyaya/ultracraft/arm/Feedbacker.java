package absolutelyaya.ultracraft.arm;

import absolutelyaya.ultracraft.WeaponConfig;
import absolutelyaya.ultracraft.weapon.EntityThrownCoin;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Рука Feedbacker (синяя): удар по сущностям, отбивание (парирование) снарядов с полным лечением и
 * удар по брошенной монете. Порт серверной части PUNCH_PACKET оригинала.
 */
public final class Feedbacker
{
	static final Map<UUID, Integer> LAST_PUNCH = new ConcurrentHashMap<>();
	static final Map<Entity, Boolean> PARRIED = new WeakHashMap<>();
	
	private Feedbacker() {}
	
	public static void punch(EntityPlayerMP p, int targetId, double vx, double vy, double vz)
	{
		Integer last = LAST_PUNCH.get(p.getUniqueID());
		if(last != null && p.ticksExisted - last < 7 && p.ticksExisted >= last)
			return; //тот же откат, что и на клиенте (8 тиков)
		LAST_PUNCH.put(p.getUniqueID(), p.ticksExisted);
		Vec3d forward = p.getLookVec().normalize();
		p.swingArm(EnumHand.OFF_HAND);
		Entity target = targetId >= 0 ? p.world.getEntityByID(targetId) : null;
		if(target != null && (target == p || target.getDistance(p) > WeaponConfig.feedbackerRange + 0.75f || target instanceof IProjectile || target instanceof EntityFireball ||
									  target instanceof EntityThrownCoin || target instanceof EntityItem))
			target = null;
		
		//удар по сущности имеет приоритет над парированием
		if(target != null)
		{
			p.world.playSound(null, p.posX, p.posY, p.posZ, SoundEvents.ENTITY_PLAYER_ATTACK_NODAMAGE, SoundCategory.PLAYERS, 0.75f, 0.5f);
			if(target.hurtResistantTime > 0)
				target.hurtResistantTime = 0;
			target.attackEntityFrom(new EntityDamageSource("ultracraft.punch", p), WeaponConfig.feedbackerDamage);
			boolean fatal = target.isDead || (target instanceof EntityLivingBase && ((EntityLivingBase)target).getHealth() <= 0f);
			if(target instanceof EntityLivingBase)
			{
				Vec3d v = forward.scale(fatal ? 1.5 : 0.75);
				target.motionX = v.x;
				target.motionY = v.y;
				target.motionZ = v.z;
				target.velocityChanged = true;
			}
			return;
		}
		
		//парирование: ближайший подходящий снаряд перед игроком
		Vec3d eye = new Vec3d(p.posX, p.posY + p.getEyeHeight(), p.posZ);
		double range = Math.max(WeaponConfig.parryRange, WeaponConfig.coinPunchRange);
		Vec3d end = eye.add(forward.scale(range));
		AxisAlignedBB check = new AxisAlignedBB(Math.min(eye.x, end.x), Math.min(eye.y, end.y), Math.min(eye.z, end.z),
				Math.max(eye.x, end.x), Math.max(eye.y, end.y), Math.max(eye.z, end.z)).grow(0.5).offset(vx * 0.25, vy * 0.25, vz * 0.25);
		Entity best = null;
		double bd = Double.MAX_VALUE;
		for(Entity e : p.world.getEntitiesWithinAABBExcludingEntity(p, check))
		{
			boolean coin = e instanceof EntityThrownCoin;
			if(!(coin || e instanceof IProjectile || e instanceof EntityFireball) || (!coin && PARRIED.containsKey(e) && !WeaponConfig.parryChaining)
					   || (coin && !((EntityThrownCoin)e).isParriable()))
				continue;
			if(!p.canEntityBeSeen(e))
				continue; //за стеной ни монету, ни снаряд не достать
			double d = e.getDistance(p);
			if(d > (coin ? WeaponConfig.coinPunchRange : WeaponConfig.parryRange) + 1)
				continue;
			if(d < bd)
			{
				bd = d;
				best = e;
			}
		}
		if(best == null)
			return;
		boolean coin = best instanceof EntityThrownCoin;
		boolean heal = !coin && getOwner(best) != p;
		if(heal && best.ticksExisted < 4)
			return; //свежий снаряд парировать нельзя
		p.world.playSound(null, p.posX, p.posY, p.posZ, SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.PLAYERS, 0.75f, 2f);
		if(coin)
		{
			((EntityThrownCoin)best).punch(p);
			return;
		}
		double speed = 2.5;
		best.motionX = forward.x * speed;
		best.motionY = forward.y * speed;
		best.motionZ = forward.z * speed;
		best.velocityChanged = true;
		if(best instanceof EntityFireball)
		{
			EntityFireball f = (EntityFireball)best;
			f.shootingEntity = p;
			f.accelerationX = forward.x * 0.1;
			f.accelerationY = forward.y * 0.1;
			f.accelerationZ = forward.z * 0.1;
		}
		else if(best instanceof EntityArrow)
			((EntityArrow)best).shootingEntity = p;
		PARRIED.put(best, true);
		if(heal)
			p.heal(p.getMaxHealth() - p.getHealth()); //полное лечение
	}
	
	static Entity getOwner(Entity proj)
	{
		if(proj instanceof EntityArrow)
			return ((EntityArrow)proj).shootingEntity;
		if(proj instanceof EntityFireball)
			return ((EntityFireball)proj).shootingEntity;
		if(proj instanceof EntityThrowable)
			return ((EntityThrowable)proj).getThrower();
		return null;
	}
}
