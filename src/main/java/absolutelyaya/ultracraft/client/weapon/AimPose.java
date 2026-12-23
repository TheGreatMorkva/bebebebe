package absolutelyaya.ultracraft.client.weapon;

import absolutelyaya.ultracraft.weapon.IWeapon;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHandSide;

/**
 * Поза прицеливания (порт genericAimPose): рука с оружием вытянута по взгляду и подбрасывается отдачей,
 * вторая рука не меняется.
 */
public final class AimPose
{
	/** Отдача в градусах, только свой игрок. */
	static float recoil, prevRecoil;
	
	private AimPose() {}
	
	public static void addRecoil(float degrees)
	{
		recoil += degrees;
	}
	
	static void reset()
	{
		recoil = prevRecoil = 0f;
	}
	
	static void tick()
	{
		prevRecoil = recoil;
		recoil *= 0.7f;
	}
	
	public static void apply(ModelBiped m, EntityPlayer p, float partialTicks)
	{
		if(!(p.getHeldItemMainhand().getItem() instanceof IWeapon))
			return;
		boolean left = p.getPrimaryHand() == EnumHandSide.LEFT;
		ModelRenderer arm = left ? m.bipedLeftArm : m.bipedRightArm;
		float kick = p == net.minecraft.client.Minecraft.getMinecraft().player ? prevRecoil + (recoil - prevRecoil) * partialTicks : 0f;
		arm.rotateAngleX = (float)Math.toRadians(-90f - kick) + m.bipedHead.rotateAngleX;
		arm.rotateAngleY = m.bipedHead.rotateAngleY;
		arm.rotateAngleZ = 0f;
		if(m instanceof ModelPlayer)
			ModelBase.copyModelAngles(arm, left ? ((ModelPlayer)m).bipedLeftArmwear : ((ModelPlayer)m).bipedRightArmwear);
	}
}
