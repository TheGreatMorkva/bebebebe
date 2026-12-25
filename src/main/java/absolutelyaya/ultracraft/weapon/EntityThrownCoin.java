package absolutelyaya.ultracraft.weapon;

import absolutelyaya.ultracraft.WeaponConfig;
import absolutelyaya.ultracraft.net.BeamMsg;
import absolutelyaya.ultracraft.net.Net;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityOwnable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.NetworkRegistry;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

/**
 * Брошенная монета Marksman (порт ThrownCoinEntity): рикошет с задержкой по монетам и целям, разделение выстрела
 * и удар рукой по монете.
 */
public class EntityThrownCoin extends Entity
{
	static final DataParameter<Boolean> STOPPED = EntityDataManager.createKey(EntityThrownCoin.class, DataSerializers.BOOLEAN);
	static final DataParameter<Float> FLASH = EntityDataManager.createKey(EntityThrownCoin.class, DataSerializers.FLOAT);
	static final double GRAVITY = 0.06, DRAG = 0.99;
	static final int TRAIL_LENGTH = 6, MAX_AGE = 600;
	
	UUID ownerId;
	/** Тики свободного полёта (во время зависания не растут). */
	int realAge;
	int hitTicks, nextHitDelay = 5, damage = 1, punchCounter, splits, stoppedTicks, regen;
	boolean punched, splitting;
	HitscanDamage lastSource;
	/** Только клиент: точки следа. */
	public final Deque<Vec3d> trail = new ArrayDeque<>();
	
	public EntityThrownCoin(World w)
	{
		super(w);
		setSize(0.5f, 0.5f);
	}
	
	public EntityThrownCoin(World w, EntityLivingBase owner)
	{
		this(w);
		this.ownerId = owner.getUniqueID();
	}
	
	@Override
	protected void entityInit()
	{
		dataManager.register(STOPPED, false);
		dataManager.register(FLASH, 0f);
	}
	
	/** Размер вспышки для отрисовки (0 - вспышки нет). */
	public float getFlash()
	{
		return dataManager.get(FLASH);
	}
	
	/** Монету можно задеть выстрелом. */
	public boolean isHittable()
	{
		return !isDead && hitTicks == 0 && realAge > 2;
	}
	
	/** Монету можно ударить рукой. */
	public boolean isParriable()
	{
		return !isDead && hitTicks == 0;
	}
	
	/** Монета может принять рикошет от другой монеты. */
	boolean isUnused()
	{
		return hitTicks == 0 || hitTicks == nextHitDelay;
	}
	
	/** 1 в верхней точке полёта, 0 и меньше вне окна разделения. */
	double apexCloseness()
	{
		//за тик вертикальная скорость меняется на GRAVITY, окно симметрично вокруг нуля
		double limit = WeaponConfig.coinSplitWindow * GRAVITY / 2;
		return 1 - Math.abs(motionY) / limit;
	}
	
	/** Окно разделения: верхняя точка полёта или долгий полёт. */
	boolean isSplittable()
	{
		return !punched && (apexCloseness() > 0 || realAge > 25);
	}
	
	@Override
	public boolean canBeCollidedWith()
	{
		return !isDead;
	}
	
	@Override
	public boolean isPushedByWater()
	{
		return false;
	}
	
	@Override
	public void onUpdate()
	{
		super.onUpdate();
		if(regen > 0)
			regen--;
		if(world.isRemote)
		{
			if(!dataManager.get(STOPPED))
				fly();
			trail.addLast(new Vec3d(posX, posY + height / 2f, posZ));
			while(trail.size() > TRAIL_LENGTH)
				trail.removeFirst();
			return;
		}
		if(ticksExisted > MAX_AGE)
		{
			setDead();
			return;
		}
		if(!dataManager.get(STOPPED) && !splitting)
		{
			RayTraceResult block = fly();
			realAge++;
			if(block != null)
			{
				land();
				return;
			}
		}
		else if(stoppedTicks < 10)
			stoppedTicks++;
		else
			dataManager.set(STOPPED, false);
		if(hitTicks > 0 && hitTicks < nextHitDelay)
			hitTicks++;
		if(hitTicks == nextHitDelay && lastSource != null && !isDead)
			hitNext(lastSource, damage, getOwner());
		if(!isDead)
		{
			//блик виден всё время, пока выстрел разделит монету, и ярче всего в верхней точке
			boolean show = isSplittable() || !isUnused();
			dataManager.set(FLASH, show ? 1f + (float)Math.max(apexCloseness(), 0.0) : 0f);
		}
	}
	
	/** Шаг полёта; возвращает блок, в который врезалась монета. */
	RayTraceResult fly()
	{
		Vec3d from = new Vec3d(posX, posY, posZ);
		Vec3d to = from.add(motionX, motionY, motionZ);
		RayTraceResult hit = world.rayTraceBlocks(from, to, false, true, false);
		if(hit != null)
			to = hit.hitVec;
		setPosition(to.x, to.y, to.z);
		motionX *= DRAG;
		motionY = motionY * DRAG - GRAVITY;
		motionZ *= DRAG;
		return hit;
	}
	
	/** Касание блока: отложенный рикошет срабатывает сразу, монета исчезает. */
	void land()
	{
		if(damage > 1 && !punched && lastSource != null)
			hitNext(lastSource, damage, getOwner());
		setDead();
	}
	
	@Override
	public boolean attackEntityFrom(DamageSource source, float amount)
	{
		if(world.isRemote || isDead || regen > 0 || !(source instanceof HitscanDamage))
			return false;
		HitscanDamage hs = (HitscanDamage)source;
		if(!(hs.getTrueSource() instanceof EntityLivingBase) || realAge <= 1)
			return false;
		regen = 5;
		lastSource = hs;
		if(isSplittable() && !splitting)
		{
			splits++;
			if(hs.alternate && hs.resetHammers && hs.getTrueSource() instanceof EntityPlayer)
			{
				WeaponData d = WeaponData.of((EntityPlayer)hs.getTrueSource());
				d.cockAll(); //откат после выстрела остаётся
			}
		}
		return hitNext(hs, amount, (EntityLivingBase)hs.getTrueSource());
	}
	
	/**
	 * Передаёт выстрел дальше: сначала по другим монетам (задержка 2 тика), с последней - по цели (5 тиков).
	 * @return false, пока рикошет только запланирован
	 */
	boolean hitNext(HitscanDamage source, float amount, EntityLivingBase attacker)
	{
		if(attacker == null)
		{
			setDead();
			return false;
		}
		Hitscan shot = source.shot;
		boolean ricoshot = source.ricoshot;
		boolean singleTarget = source.alternate || source.charged;
		byte type = source.type == Hitscan.NORMAL ? Hitscan.COIN : source.type;
		playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.1f, 1.2f + (ricoshot ? 0.05f * amount : 0f));
		List<EntityThrownCoin> coins = world.getEntitiesWithinAABB(EntityThrownCoin.class, getEntityBoundingBox().grow(16),
				c -> c != null && !c.isDead && c.isUnused() && c.ticksExisted > 2
					   && (c == this || world.rayTraceBlocks(center(), c.center(), false, true, false) == null)); //монеты за стеной не в счёт
		if(coins.size() > 1 && !splitting)
		{
			if(hitTicks == 0)
			{
				nextHitDelay = 2;
				hitTicks = 1;
				damage = Math.round(amount);
				ownerId = attacker.getUniqueID();
				return false;
			}
			EntityThrownCoin closest = null;
			double closestDistance = Double.MAX_VALUE;
			for(EntityThrownCoin c : coins)
			{
				c.stop();
				double d = getDistanceSq(c);
				if(c != this && d < closestDistance)
				{
					closestDistance = d;
					closest = c;
				}
			}
			if(closest != null && isUnused())
			{
				beam(center(), closest.center(), type);
				closest.splits = splits;
				closest.attackEntityFrom(source.asRicoshot(), ricoshot ? amount + 1 : 1);
			}
			setDead();
		}
		if((hitTicks == 0 || hitTicks == nextHitDelay) && (coins.size() <= 1 || splitting))
		{
			List<EntityLivingBase> targets = targets(attacker);
			int mult = singleTarget ? splits + 1 : 1;
			if(!targets.isEmpty())
			{
				if(hitTicks == 0)
				{
					nextHitDelay = 5;
					hitTicks = 1;
					ownerId = attacker.getUniqueID();
					return false;
				}
				EntityLivingBase target = closest(targets);
				Vec3d dir = new Vec3d(target.posX, target.posY + target.height / 2f, target.posZ).subtract(center()).normalize();
				int maxHits = shot.maxHits < Integer.MAX_VALUE ? shot.maxHits + 1 : shot.maxHits;
				ricochet(attacker, dir, type, (ricoshot ? 3 * amount : 5) * mult, maxHits, shot);
				if(splits > 0 && !singleTarget)
					return split(source, amount, attacker);
			}
			else
			{
				Vec3d dir = new Vec3d(rand.nextGaussian(), rand.nextGaussian(), rand.nextGaussian()).normalize();
				hitTicks = Math.max(hitTicks, 1); //луч из центра монеты не должен задеть её саму
				if(shot.maxBounces > 0)
					ricochet(attacker, dir, type, ricoshot ? 5 * amount : 5, shot.maxHits, shot);
				else
					beam(center(), center().add(dir.scale(64)), type);
				if(splits > 0 && !singleTarget)
					return split(source, amount, attacker);
			}
		}
		if(!splitting || splits <= 0)
			setDead();
		return true;
	}
	
	/** Дополнительный выстрел разделения: ещё один через 2 тика, пока не кончатся разделения. */
	boolean split(HitscanDamage source, float amount, EntityLivingBase attacker)
	{
		if(splitting)
			splits--;
		nextHitDelay = 2;
		hitTicks = 1;
		splitting = true;
		hitNext(source, amount, attacker);
		return true;
	}
	
	void ricochet(EntityLivingBase attacker, Vec3d dir, byte type, float dmg, int maxHits, Hitscan shot)
	{
		Vec3d from = center();
		Hitscan s = new Hitscan(attacker, from, from, from.add(dir.scale(Math.max(64, WeaponConfig.coinTargetRange * 1.75))), type, dmg) //цель может быть в углу куба поиска
							.maxHits(maxHits).bounces(shot.maxBounces).autoAim(shot.autoAim);
		s.damageName = "ultracraft.ricochet";
		Hitscan.performBouncing(s);
	}
	
	/** Видимые живые цели в радиусе coinTargetRange блоков по каждой оси. */
	List<EntityLivingBase> targets(EntityLivingBase attacker)
	{
		List<EntityLivingBase> result = new ArrayList<>();
		for(EntityLivingBase e : world.getEntitiesWithinAABB(EntityLivingBase.class, getEntityBoundingBox().grow(WeaponConfig.coinTargetRange)))
		{
			if(!canHarm(attacker, e) || (e instanceof IEntityOwnable && ((IEntityOwnable)e).getOwner() == attacker))
				continue;
			if(world.rayTraceBlocks(center(), new Vec3d(e.posX, e.posY + 0.05, e.posZ), false, true, false) == null)
				result.add(e);
		}
		return result;
	}
	
	boolean canHarm(EntityLivingBase attacker, EntityLivingBase e)
	{
		if(e == attacker || e.isDead || e.getHealth() <= 0f || attacker.isOnSameTeam(e))
			return false;
		if(!(e instanceof EntityPlayer))
			return true;
		EntityPlayer p = (EntityPlayer)e;
		return world.getMinecraftServer() != null && world.getMinecraftServer().isPVPEnabled() && !p.isCreative() && !p.isSpectator();
	}
	
	EntityLivingBase closest(List<EntityLivingBase> targets)
	{
		EntityLivingBase best = null;
		double bd = Double.MAX_VALUE;
		for(EntityLivingBase e : targets)
		{
			double d = center().squareDistanceTo(new Vec3d(e.posX, e.posY + e.height / 2f, e.posZ));
			if(d < bd)
			{
				bd = d;
				best = e;
			}
		}
		return best;
	}
	
	/** Нет блоков между монетой и целью: достаточно видеть глаза или середину тела. */
	boolean canSee(EntityLivingBase e)
	{
		return world.rayTraceBlocks(center(), new Vec3d(e.posX, e.posY + e.getEyeHeight(), e.posZ), false, true, false) == null
					   || world.rayTraceBlocks(center(), new Vec3d(e.posX, e.posY + e.height / 2f, e.posZ), false, true, false) == null;
	}
	
	/** Удар рукой: выстрел в ближайшую цель (или по взгляду в стену), и новая монета подлетает в точке попадания. */
	public void punch(EntityPlayer puncher)
	{
		if(world.isRemote || !isParriable())
			return;
		if(damage == 0)
			damage = 1;
		EntityLivingBase target = null;
		double bd = Double.MAX_VALUE;
		for(EntityLivingBase e : world.getEntitiesWithinAABB(EntityLivingBase.class, getEntityBoundingBox().grow(WeaponConfig.coinTargetRange / 2)))
		{
			double d = getDistanceSq(e);
			if(d < bd && canHarm(puncher, e) && canSee(e))
			{
				bd = d;
				target = e;
			}
		}
		if(target != null)
		{
			Vec3d eyes = new Vec3d(target.posX, target.posY + target.getEyeHeight(), target.posZ);
			AxisAlignedBB bb = target.getEntityBoundingBox();
			RayTraceResult r = bb.calculateIntercept(center(), eyes);
			Vec3d at = bb.contains(center()) ? center() : (r != null ? r.hitVec : eyes);
			beam(center(), at, Hitscan.COIN);
			spawnPunched(puncher, at, damage + 1);
			target.hurtResistantTime = 0;
			target.attackEntityFrom(new EntityDamageSource("ultracraft.coin_punch", puncher), damage);
		}
		else
		{
			Vec3d end = center().add(puncher.getLookVec().scale(64));
			RayTraceResult hit = world.rayTraceBlocks(center(), end, false, true, false);
			beam(center(), hit != null ? hit.hitVec : end, Hitscan.COIN);
			if(damage < 5)
				damage++;
			if(hit != null && hit.sideHit != null)
				spawnPunched(puncher, hit.hitVec.add(new Vec3d(hit.sideHit.getDirectionVec())), damage);
		}
		setDead();
	}
	
	void spawnPunched(EntityPlayer owner, Vec3d at, int dmg)
	{
		EntityThrownCoin coin = new EntityThrownCoin(world, owner);
		coin.setPosition(at.x, at.y, at.z);
		coin.motionY = 0.4;
		coin.damage = dmg;
		coin.punched = true;
		coin.punchCounter = punchCounter + 1;
		world.spawnEntity(coin);
	}
	
	void stop()
	{
		if(!dataManager.get(STOPPED))
		{
			stoppedTicks = 0;
			dataManager.set(STOPPED, true);
		}
	}
	
	EntityLivingBase getOwner()
	{
		return ownerId == null ? null : world.getPlayerEntityByUUID(ownerId);
	}
	
	Vec3d center()
	{
		return new Vec3d(posX, posY + height / 2f, posZ);
	}
	
	/** Расширение хитбокса по скорости, чтобы по летящей монете было легче попасть. */
	AxisAlignedBB hitBox()
	{
		return getEntityBoundingBox().grow(0.25).grow(MathHelper.abs((float)motionX), MathHelper.abs((float)motionY), MathHelper.abs((float)motionZ));
	}
	
	void beam(Vec3d a, Vec3d b, byte type)
	{
		Net.CH.sendToAllAround(new BeamMsg(a, b, type), new NetworkRegistry.TargetPoint(world.provider.getDimension(), a.x, a.y, a.z, 160));
	}
	
	@Override
	protected void readEntityFromNBT(NBTTagCompound c) {}
	
	@Override
	protected void writeEntityToNBT(NBTTagCompound c) {}
	
	/** Монеты не переживают выгрузку чанка: владелец и отложенные выстрелы не сохраняются. */
	@Override
	public boolean writeToNBTOptional(NBTTagCompound c)
	{
		return false;
	}
}
