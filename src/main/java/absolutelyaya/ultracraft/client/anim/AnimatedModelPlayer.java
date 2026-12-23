package absolutelyaya.ultracraft.client.anim;

import net.minecraft.client.model.ModelPlayer;
import absolutelyaya.ultracraft.client.weapon.AimPose;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

/** Модель игрока, на которую после ванильной позы накладываются анимации мода. */
public class AnimatedModelPlayer extends ModelPlayer
{
	final boolean slim;
	
	public AnimatedModelPlayer(float size, boolean slim)
	{
		super(size, slim);
		this.slim = slim;
	}
	
	@Override
	public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, float scale, Entity entity)
	{
		PlayerAnims.resetPose(this, slim);
		super.setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale, entity);
		if(entity instanceof EntityPlayer)
		{
			PlayerAnims.apply(this, (EntityPlayer)entity, slim);
			//после анимаций: оружие остаётся наведённым и в слайде, и в рывке
			AimPose.apply(this, (EntityPlayer)entity, Minecraft.getMinecraft().getRenderPartialTicks());
		}
	}
}
