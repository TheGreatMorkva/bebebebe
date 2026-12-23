package absolutelyaya.ultracraft.client.anim;

import net.minecraft.client.model.ModelBiped;
import absolutelyaya.ultracraft.client.weapon.AimPose;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

/** Модель брони игрока (ванильная ModelBiped), повторяющая анимации мода, чтобы броня не отставала от тела. */
public class AnimatedBiped extends ModelBiped
{
	public AnimatedBiped(float size)
	{
		super(size);
	}
	
	@Override
	public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entity)
	{
		PlayerAnims.resetPose(this, false);
		super.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
		if(entity instanceof EntityPlayer)
		{
			PlayerAnims.apply(this, (EntityPlayer)entity, false);
			//после анимаций: оружие остаётся наведённым и в слайде, и в рывке
			AimPose.apply(this, (EntityPlayer)entity, Minecraft.getMinecraft().getRenderPartialTicks());
		}
	}
}
