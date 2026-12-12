package absolutelyaya.ultracraft.weapon;

import absolutelyaya.ultracraft.net.BeamMsg;
import absolutelyaya.ultracraft.net.Net;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.NetworkRegistry;

import java.util.UUID;

/** Брошенная монета Marksman: попадание хитскана вызывает рикошет к ближайшей монете или цели. */
public class EntityThrownCoin extends Entity
{
	UUID ownerId;
	boolean used;
	int realAge;
	
	public EntityThrownCoin(World w)
	{
		super(w);
		setSize(0.25f, 0.25f);
	}
	
	public EntityThrownCoin(World w, EntityLivingBase owner)
	{
		this(w);
		this.ownerId = owner.getUniqueID();
	}
	
	public boolean isUsed()
	{
		return used || isDead;
	}
	
	EntityLivingBase getOwner()
	{
		return ownerId == null ? null : world.getPlayerEntityByUUID(ownerId);
	}
	
	@Override
	protected void entityInit() {}
	
	@Override
	public boolean canBeCollidedWith()
	{
		return !isDead;
	}
	
	@Override
	public void onUpdate()
	{
		super.onUpdate();
		realAge++;
		motionY -= 0.03;
		move(net.minecraft.entity.MoverType.SELF, motionX, motionY, motionZ);
		motionX *= 0.99;
		motionZ *= 0.99;
		if(!world.isRemote && (onGround || collidedHorizontally || realAge > 100))
			setDead();
	}
	
	@Override
	public boolean attackEntityFrom(DamageSource source, float amount)
	{
		if(world.isRemote || isUsed() || !(source instanceof HitscanDamage) || realAge <= 1)
			return false;
		HitscanDamage hs = (HitscanDamage)source;
		if(!(hs.getTrueSource() instanceof EntityLivingBase))
			return false;
		return ricochet(hs, amount, (EntityLivingBase)hs.getTrueSource());
	}
	
	boolean ricochet(HitscanDamage src, float amount, EntityLivingBase attacker)
	{
		used = true;
		if(src.alternate && src.resetHammers && attacker instanceof net.minecraft.entity.player.EntityPlayer)
		{
			WeaponData d = WeaponData.of((net.minecraft.entity.player.EntityPlayer)attacker);
			d.hammer = 1;
			d.cdPrimary = 0;
		}
		Vec3d here = new Vec3d(posX, posY + height / 2f, posZ);
		playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.1f, 1.2f + (src.ricoshot ? 0.05f * amount : 0f));
		EntityThrownCoin next = null;
		double nd = Double.MAX_VALUE;
		AxisAlignedBB bb = getEntityBoundingBox().grow(16);
		for(EntityThrownCoin c : world.getEntitiesWithinAABB(EntityThrownCoin.class, bb))
		{
			if(c == this || c.isUsed() || c.realAge <= 2)
				continue;
			double d = c.getDistanceSq(this);
			if(d < nd)
			{
				nd = d;
				next = c;
			}
		}
		if(next != null)
		{
			beam(here, new Vec3d(next.posX, next.posY + next.height / 2f, next.posZ));
			setDead();
			next.attackEntityFrom(src.asRicoshot(), src.ricoshot ? amount + 1 : 1);
			return true;
		}
		Entity target = Hitscan.nearestTarget(attacker, world, here, 24);
		if(target == null)
		{
			Vec3d rand = here.add(new Vec3d(rand().nextDouble() - 0.5, rand().nextDouble() - 0.5, rand().nextDouble() - 0.5).normalize().scale(32));
			beam(here, rand);
		}
		else
		{
			Vec3d tp = new Vec3d(target.posX, target.posY + target.height / 2f, target.posZ);
			beam(here, tp);
			if(target.hurtResistantTime > 0)
				target.hurtResistantTime = 0;
			target.attackEntityFrom(new HitscanDamage("ultracraft.ricochet", attacker, Hitscan.COIN, src.alternate, false, true, src.charged),
					src.ricoshot ? 3 * amount : 5);
		}
		setDead();
		return true;
	}
	
	java.util.Random rand()
	{
		return rand;
	}
	
	void beam(Vec3d a, Vec3d b)
	{
		Net.CH.sendToAllAround(new BeamMsg(a, b, Hitscan.COIN), new NetworkRegistry.TargetPoint(world.provider.getDimension(), a.x, a.y, a.z, 160));
	}
	
	@Override
	protected void readEntityFromNBT(NBTTagCompound c) {}
	
	@Override
	protected void writeEntityToNBT(NBTTagCompound c) {}
}
