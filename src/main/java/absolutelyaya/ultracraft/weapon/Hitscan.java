package absolutelyaya.ultracraft.weapon;

import absolutelyaya.ultracraft.net.BeamMsg;
import absolutelyaya.ultracraft.net.Net;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.network.NetworkRegistry;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

/** Серверный хитскан револьверов (порт ServerHitscanHandler): пробитие, полупробитие, отскоки, авто-прицел. */
public class Hitscan
{
	public static final byte NORMAL = 0, PIERCE = 1, COIN = 6, SHARPSHOOTER = 7, SLAB = 8;
	
	public EntityLivingBase owner;
	public Vec3d from, visualFrom, dest;
	public byte type;
	public float damage, autoAim, explosionRadius;
	public int maxHits = 1, bounces, maxBounces, maxHitsPerEntity;
	public float damageIncrements;
	public boolean semiPierce, charged, alternate, resetHammers, explode;
	public String damageName = "ultracraft.gun";
	
	public Hitscan(EntityLivingBase owner, Vec3d from, Vec3d visualFrom, Vec3d dest, byte type, float damage)
	{
		this.owner = owner;
		this.from = from;
		this.visualFrom = visualFrom;
		this.dest = dest;
		this.type = type;
		this.damage = damage;
	}
	
	public static Hitscan basic(EntityLivingBase user, byte type, float damage)
	{
		Vec3d eye = new Vec3d(user.posX, user.posY + user.getEyeHeight(), user.posZ);
		Vec3d look = user.getLook(1f);
		double yaw = Math.toRadians(user.rotationYaw);
		double side = user instanceof EntityPlayer && ((EntityPlayer)user).getPrimaryHand() == EnumHandSide.LEFT ? -1 : 1;
		Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
		double pitch = Math.toRadians(user.rotationPitch);
		Vec3d up = new Vec3d(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch));
		Vec3d visual = eye.add(right.scale(0.5 * side)).add(look.scale(0.4)).subtract(up.scale(0.2));
		return new Hitscan(user, eye, visual, eye.add(look.scale(64)), type, damage);
	}
	
	public Hitscan maxHits(int i) { maxHits = i; return this; }
	public Hitscan bounces(int i) { maxBounces = i; return this; }
	public Hitscan autoAim(float a) { autoAim = a; return this; }
	public Hitscan charged() { charged = true; return this; }
	public Hitscan alternate() { alternate = true; return this; }
	public Hitscan resetHammers() { resetHammers = true; return this; }
	public Hitscan explosion(float radius) { explode = true; explosionRadius = radius; return this; }
	
	/** Полупробитие альтернативных револьверов: урон делится между целями. */
	public Hitscan semiPierce(int perEntity, float increments)
	{
		maxHitsPerEntity = perEntity;
		damageIncrements = increments;
		semiPierce = perEntity > 1;
		return this;
	}
	
	public static class Result
	{
		public boolean finalIsBlock;
		public Vec3d hitPos, dir;
		public EnumNormal normal;
		public int entitiesHit;
	}
	
	/** Нормаль грани как вектор. */
	public static class EnumNormal
	{
		public final double x, y, z;
		
		public EnumNormal(double x, double y, double z)
		{
			this.x = x;
			this.y = y;
			this.z = z;
		}
	}
	
	static boolean valid(Entity e)
	{
		if(e instanceof EntityThrownCoin)
			return ((EntityThrownCoin)e).isHittable();
		if(!(e instanceof EntityLivingBase) || e.isDead || (e instanceof EntityPlayer && ((EntityPlayer)e).isSpectator()))
			return false;
		return ((EntityLivingBase)e).getHealth() > 0f;
	}
	
	public Result perform()
	{
		World w = owner.world;
		RayTraceResult bHit = w.rayTraceBlocks(from, dest, false, true, false);
		Vec3d to = bHit != null ? bHit.hitVec : dest;
		Vec3d dir = dest.subtract(from).normalize();
		List<Entity> hits = new ArrayList<>();
		AxisAlignedBB box = new AxisAlignedBB(from.x, from.y, from.z, to.x, to.y, to.z).grow(1.5);
		List<Entity> pool = w.getEntitiesWithinAABBExcludingEntity(owner, box);
		float remaining = damage;
		Vec3d cur = from;
		boolean finalEntity = false;
		boolean search = true;
		while(search)
		{
			Entity best = null;
			Vec3d bestPos = null;
			double bd = Double.MAX_VALUE;
			for(Entity e : pool)
			{
				if(hits.contains(e) || !valid(e) || e.getRidingEntity() == owner)
					continue;
				AxisAlignedBB bb = e instanceof EntityThrownCoin ? ((EntityThrownCoin)e).hitBox() : e.getEntityBoundingBox().grow(0.25);
				RayTraceResult r = bb.calculateIntercept(cur, to);
				Vec3d p = r != null ? r.hitVec : (bb.contains(cur) ? cur : null);
				if(p == null || (!(e instanceof EntityThrownCoin) && behindWall(w, p, e)))
					continue;
				double d = cur.squareDistanceTo(p);
				if(d < bd)
				{
					bd = d;
					best = e;
					bestPos = p;
				}
			}
			if(best == null)
				break;
			search = maxHits > 0 || (semiPierce && remaining > 0);
			finalEntity = true;
			if(!search)
				break;
			maxHits--;
			cur = bestPos;
			if(maxHits == 0 && !(semiPierce && remaining > 0))
			{
				search = false;
				to = bestPos;
			}
			hits.add(best);
			if(semiPierce && best instanceof EntityLivingBase)
				remaining = Math.max(remaining - semiPierceDamage((EntityLivingBase)best, remaining), 0);
			if(best instanceof EntityThrownCoin)
				search = false;
		}
		
		HitscanDamage src = new HitscanDamage(damageName, owner, this, type, alternate, resetHammers, false, charged);
		float mult = absolutelyaya.ultracraft.WeaponConfig.revolverDamage;
		remaining = damage;
		boolean disableExplosion = false;
		for(int i = 0; i < hits.size(); i++)
		{
			Entity e = hits.get(i);
			if(e.hurtResistantTime > 0)
				e.hurtResistantTime = 0; //револьвер должен бить без кадров неуязвимости
			if(semiPierce && e instanceof EntityLivingBase)
			{
				float d = semiPierceDamage((EntityLivingBase)e, remaining);
				e.attackEntityFrom(src, d * mult);
				remaining = Math.max(remaining - d, 0);
				if(remaining <= 0)
					break;
			}
			else
				e.attackEntityFrom(src, mult * damage * Math.min(10, i == hits.size() - 1 && maxHits < 16 ? maxHits + 1 : 1));
			if(e instanceof EntityThrownCoin)
				disableExplosion = true;
		}
		if(explode && (bHit != null || finalEntity) && !disableExplosion)
			explode(w, to);
		BeamMsg beam = new BeamMsg(visualFrom, to, type);
		Net.CH.sendToAllAround(beam, new NetworkRegistry.TargetPoint(w.provider.getDimension(), to.x, to.y, to.z, 160));
		
		Result res = new Result();
		res.dir = dir;
		res.hitPos = to;
		res.entitiesHit = hits.size();
		res.finalIsBlock = !(!hits.isEmpty() && maxHits == 0) && bHit != null;
		if(res.finalIsBlock && bHit.sideHit != null)
		{
			net.minecraft.util.math.Vec3i n = bHit.sideHit.getDirectionVec();
			res.normal = new EnumNormal(n.getX(), n.getY(), n.getZ());
		}
		return res;
	}
	
	/**
	 * Хитбокс для попаданий расширен на 0.25 и может выступать перед тонкой преградой (стеклянная панель, дверь),
	 * хотя сама цель стоит за ней. Проверяем путь от точки попадания до ближайшей точки настоящего тела.
	 */
	static boolean behindWall(World w, Vec3d at, Entity e)
	{
		AxisAlignedBB bb = e.getEntityBoundingBox().grow(-0.05);
		Vec3d body = new Vec3d(Math.max(bb.minX, Math.min(at.x, bb.maxX)), Math.max(bb.minY, Math.min(at.y, bb.maxY)),
				Math.max(bb.minZ, Math.min(at.z, bb.maxZ)));
		return w.rayTraceBlocks(at, body, false, true, false) != null;
	}
	
	void explode(World w, Vec3d at)
	{
		if(w instanceof WorldServer)
			((WorldServer)w).spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0, new int[0]);
		w.playSound(null, at.x, at.y, at.z, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 0.35f, 1.6f);
	}
	
	float semiPierceDamage(EntityLivingBase victim, float remaining)
	{
		float maxDamage = Math.min(victim.getHealth(), maxHitsPerEntity * damageIncrements);
		float inc = (float)Math.ceil(maxDamage / damageIncrements) * damageIncrements;
		return Math.min(inc, remaining);
	}
	
	//отскоки и расписание
	
	static final Queue<Object[]> QUEUE = new ArrayDeque<>();
	static final List<Object[]> LIST = new ArrayList<>();
	static int time;
	
	public static void schedule(Hitscan s, int delay)
	{
		QUEUE.add(new Object[]{s, time + delay});
	}
	
	public static void tickSchedule()
	{
		time++;
		LIST.addAll(QUEUE);
		QUEUE.clear();
		List<Object[]> done = new ArrayList<>();
		for(Object[] o : LIST)
		{
			if((int)o[1] <= time)
			{
				done.add(o);
				Hitscan s = (Hitscan)o[0];
				if(s.owner == null || s.owner.isDead)
					continue;
				s.applyAutoAim();
				performBouncing(s);
			}
		}
		LIST.removeAll(done);
	}
	
	void applyAutoAim()
	{
		if(autoAim <= 0)
			return;
		Entity t = nearestTarget(owner, owner.world, from, 64);
		if(t == null)
			return;
		Vec3d aim = new Vec3d(t.posX, t.posY + t.height / 2f, t.posZ).subtract(from).normalize();
		Vec3d cur = dest.subtract(from).normalize();
		double angle = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, aim.dotProduct(cur)))));
		if(angle < autoAim)
			dest = from.add(aim.scale(64));
	}
	
	/** Ближайшая видимая цель (враждебные мобы). */
	public static Entity nearestTarget(Entity ignore, World w, Vec3d pos, double range)
	{
		Entity best = null;
		double bd = Double.MAX_VALUE;
		AxisAlignedBB bb = new AxisAlignedBB(pos.x - range, pos.y - range, pos.z - range, pos.x + range, pos.y + range, pos.z + range);
		for(EntityLivingBase e : w.getEntitiesWithinAABB(EntityLivingBase.class, bb))
		{
			if(e == ignore || e.isDead || e.getHealth() <= 0f || !(e instanceof IMob))
				continue;
			Vec3d c = new Vec3d(e.posX, e.posY + e.height / 2f, e.posZ);
			if(w.rayTraceBlocks(pos, c, false, true, false) != null)
				continue;
			double d = pos.squareDistanceTo(c);
			if(d < bd)
			{
				bd = d;
				best = e;
			}
		}
		return best;
	}
	
	public static void performBouncing(Hitscan s)
	{
		Result r = s.perform();
		if(s.bounces >= s.maxBounces || r == null || !r.finalIsBlock || r.normal == null)
			return;
		s.bounces++;
		s.maxHits -= r.entitiesHit;
		if(s.maxHits <= 0)
			return;
		if(r.entitiesHit > 0 && s.type == SHARPSHOOTER && s.maxBounces < 5)
			s.maxBounces++;
		Vec3d n = new Vec3d(r.normal.x, r.normal.y, r.normal.z);
		Vec3d refl = r.dir.subtract(n.scale(2 * r.dir.dotProduct(n))).normalize();
		s.from = r.hitPos;
		s.visualFrom = r.hitPos;
		s.dest = r.hitPos.add(refl.scale(64));
		schedule(s, 1);
	}
}
