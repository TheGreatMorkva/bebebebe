package absolutelyaya.ultracraft;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;

import java.util.UUID;

/** Логика, общая для клиента и сервера: хитбокс слайда, множитель скорости, управление в воздухе. */
public final class HivelCommon
{
	static final UUID SPEED_ID = UUID.fromString("9c92fac8-0018-11ee-be56-0242ac120002");
	
	public static boolean isActive(EntityPlayer p, HivelData d)
	{
		return d.enabled && !p.capabilities.isFlying && !p.isSpectator();
	}
	
	public static void applySize(EntityPlayer p, HivelData d)
	{
		boolean slide = d.enabled && d.sliding && isActive(p, d);
		if(slide)
		{
			if(p.height != 1f)
				setSize(p, 0.6f, 1f);
			p.eyeHeight = 0.4f;
			d.slideSized = true;
		}
		else if(d.slideSized)
		{
			if(canStand(p))
			{
				setSize(p, 0.6f, 1.8f);
				p.eyeHeight = p.getDefaultEyeHeight();
				d.slideSized = false;
			}
			else
				p.eyeHeight = 0.4f;
		}
	}
	
	public static boolean canStand(EntityPlayer p)
	{
		AxisAlignedBB bb = p.getEntityBoundingBox();
		return p.world.getCollisionBoxes(p, new AxisAlignedBB(bb.minX, bb.minY, bb.minZ, bb.minX + 0.6, bb.minY + 1.8, bb.minZ + 0.6)).isEmpty();
	}
	
	static void setSize(EntityPlayer p, float w, float h)
	{
		p.width = w;
		p.height = h;
		AxisAlignedBB bb = p.getEntityBoundingBox();
		p.setEntityBoundingBox(new AxisAlignedBB(bb.minX, bb.minY, bb.minZ, bb.minX + w, bb.minY + h, bb.minZ + w));
	}
	
	/** Множитель скорости (атрибут синхронизируется сервером) и управление в воздухе. */
	public static void applySpeed(EntityPlayer p, HivelData d)
	{
		if(p.world.isRemote)
			return; //атрибут ставит сервер и синхронизирует клиенту
		IAttributeInstance attr = p.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
		if(attr == null)
			return;
		AttributeModifier mod = attr.getModifier(SPEED_ID);
		boolean want = d.enabled;
		if(mod != null && (!want || Math.abs(mod.getAmount() - (HivelConfig.speed - 1f)) > 1e-4))
		{
			attr.removeModifier(SPEED_ID);
			mod = null;
		}
		if(want && mod == null && !p.world.isRemote)
			attr.applyModifier(new AttributeModifier(SPEED_ID, "ultracraft_hivel", HivelConfig.speed - 1f, 2));
	}
	
	public static void applyAirControl(EntityPlayer p, HivelData d)
	{
		if(isActive(p, d))
			p.jumpMovementFactor = HivelConfig.offGroundSpeed;
		else if(p.jumpMovementFactor == HivelConfig.offGroundSpeed)
			p.jumpMovementFactor = 0.02f;
	}
}
