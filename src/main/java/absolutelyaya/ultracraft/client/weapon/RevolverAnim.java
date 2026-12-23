package absolutelyaya.ultracraft.client.weapon;

import absolutelyaya.ultracraft.net.CoinThrowMsg;
import absolutelyaya.ultracraft.net.Net;
import absolutelyaya.ultracraft.weapon.ItemRevolver;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import software.bernie.geckolib3.core.builder.AnimationBuilder;
import software.bernie.geckolib3.core.controller.AnimationController;
import software.bernie.geckolib3.core.event.SoundKeyframeEvent;

import java.util.HashMap;
import java.util.Map;

/** Клиентские анимации револьвера: GeckoLib-контроллер получает запросы, а состояние берётся из WeaponData. */
public final class RevolverAnim
{
	static final Map<Item, AnimationBuilder> PENDING = new HashMap<>();
	static boolean toggle;
	
	private RevolverAnim() {}
	
	static void request(ItemRevolver item, AnimationBuilder b)
	{
		PENDING.put(item, b);
	}
	
	/** Вызывается контроллером при каждом кадре. */
	public static void apply(ItemRevolver item, AnimationController<?> c)
	{
		AnimationBuilder b = PENDING.remove(item);
		if(b != null)
		{
			c.markNeedsReload();
			c.setAnimation(b);
		}
	}
	
	/** Револьвер убрали: его анимация (выстрел, зарядка, взвод) не должна продолжиться при возврате. */
	public static void reset(ItemRevolver item)
	{
		request(item, new AnimationBuilder().addAnimation("nothing", true));
	}
	
	public static void onShot(ItemRevolver item)
	{
		request(item, new AnimationBuilder().addAnimation(item.alt ? "slabshot" : (toggle ? "shot" : "shot2"), false));
		toggle = !toggle;
	}
	
	public static void onHammerPull()
	{
		EntityPlayerSP p = Minecraft.getMinecraft().player;
		if(p != null && p.getHeldItemMainhand().getItem() instanceof ItemRevolver)
			request((ItemRevolver)p.getHeldItemMainhand().getItem(), new AnimationBuilder().addAnimation(toggle ? "hammerpull" : "hammerpull2", false));
		toggle = !toggle;
	}
	
	public static void onChargeStart(ItemRevolver item)
	{
		AnimationBuilder b = new AnimationBuilder();
		if(item.kind == ItemRevolver.Kind.PIERCER)
			b.addAnimation("charging", false).addAnimation("charged", true);
		else if(item.alt)
			b.addAnimation("spinning", true);
		else
			b.addAnimation("spinup", false).addAnimation("spinning", true);
		request(item, b);
	}
	
	public static void onRelease(ItemRevolver item, boolean fired)
	{
		if(fired)
			AimPose.addRecoil(25f);
		request(item, new AnimationBuilder().addAnimation(fired ? "discharge" : "nothing", !fired));
	}
	
	public static void onCoinToss(EntityPlayer p)
	{
		ArmClient.fakePunch();
		Net.CH.sendToServer(new CoinThrowMsg(p.motionX, p.motionY, p.motionZ));
	}
	
	public static void onSound(SoundKeyframeEvent<ItemRevolver> e)
	{
		EntityPlayerSP p = Minecraft.getMinecraft().player;
		if(p != null && "item.alt_revolver.click".equals(e.sound))
			p.playSound(SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN, 1f, 1.3f);
	}
}
