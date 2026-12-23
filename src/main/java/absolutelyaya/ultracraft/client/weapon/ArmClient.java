package absolutelyaya.ultracraft.client.weapon;

import absolutelyaya.ultracraft.HivelData;
import absolutelyaya.ultracraft.client.anim.PlayerAnims;
import absolutelyaya.ultracraft.net.Net;
import absolutelyaya.ultracraft.net.PunchMsg;
import absolutelyaya.ultracraft.WeaponConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.IProjectile;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Синяя рука Feedbacker: анимация удара и отрисовка от первого лица в слоте второй руки. */
public class ArmClient
{
	static final int DURATION = 8;
	static int punchTicks, prevPunchTicks;
	static boolean punching;
	
	public static boolean tryPunch()
	{
		Minecraft mc = Minecraft.getMinecraft();
		EntityPlayerSP p = mc.player;
		if(p == null || p.isSpectator() || punching)
			return false;
		start();
		boolean flip = p.getPrimaryHand() == EnumHandSide.LEFT;
		boolean sliding = HivelData.of(p).isSliding();
		PlayerAnims.play(p, sliding ? (flip ? PlayerAnims.SLIDE_PUNCH_FLIPPED : PlayerAnims.SLIDE_PUNCH) : (flip ? PlayerAnims.PUNCH_FLIPPED : PlayerAnims.PUNCH), 0);
		int id = -1;
		Entity target = rayTracePunchTarget(p, WeaponConfig.feedbackerRange);
		if(target != null)
			id = target.getEntityId();
		Net.CH.sendToServer(new PunchMsg(id, p.motionX, p.motionY, p.motionZ));
		return true;
	}
	
	/** Расширенный луч удара: выбирает ближайшую сущность перед игроком, но не бьёт сквозь блоки. */
	static Entity rayTracePunchTarget(EntityPlayerSP player, double range)
	{
		Vec3d start = player.getPositionEyes(1f);
		Vec3d look = player.getLook(1f).normalize();
		Vec3d end = start.add(look.scale(range));
		RayTraceResult blockHit = player.world.rayTraceBlocks(start, end, false, true, false);
		if(blockHit != null && blockHit.typeOfHit == RayTraceResult.Type.BLOCK)
			end = blockHit.hitVec;
		AxisAlignedBB search = new AxisAlignedBB(start, end).grow(1.0);
		Entity best = null;
		double bestDistance = range * range;
		for(Entity entity : player.world.getEntitiesWithinAABBExcludingEntity(player, search))
		{
			if(!entity.canBeCollidedWith() || entity instanceof IProjectile)
				continue;
			AxisAlignedBB bounds = entity.getEntityBoundingBox().grow(entity.getCollisionBorderSize());
			RayTraceResult hit = bounds.calculateIntercept(start, end);
			if(hit == null)
				continue;
			double distance = start.squareDistanceTo(hit.hitVec);
			if(distance < bestDistance)
			{
				bestDistance = distance;
				best = entity;
			}
		}
		return best;
	}

	/** Анимация без удара (бросок монеты). */
	public static void fakePunch()
	{
		if(!punching)
			start();
	}
	
	static void start()
	{
		punching = true;
		punchTicks = 1;
		prevPunchTicks = 0;
	}
	
	public static void tick()
	{
		prevPunchTicks = punchTicks;
		if(punching)
		{
			punchTicks++;
			if(punchTicks > DURATION)
			{
				punching = false;
				punchTicks = 0;
				prevPunchTicks = 0;
			}
		}
	}
	
	static float progress(float pt)
	{
		return Math.min(1f, (prevPunchTicks + (punchTicks - prevPunchTicks) * pt) / DURATION);
	}
	
	@SubscribeEvent
	public void onHand(RenderSpecificHandEvent e)
	{
		if(e.getHand() != EnumHand.OFF_HAND || !punching)
			return;
		Minecraft mc = Minecraft.getMinecraft();
		EntityPlayerSP p = mc.player;
		if(p == null)
			return;
		e.setCanceled(true);
		boolean right = p.getPrimaryHand().opposite() == EnumHandSide.RIGHT;
		float f = right ? 1f : -1f;
		float swing = progress(e.getPartialTicks());
		float f1 = MathHelper.sqrt(swing);
		float f2 = -0.3f * MathHelper.sin(f1 * (float)Math.PI);
		float f3 = 0.4f * MathHelper.sin(f1 * (float)Math.PI * 2f);
		float f4 = -0.4f * MathHelper.sin(swing * (float)Math.PI);
		GlStateManager.pushMatrix();
		GlStateManager.translate(f * (f2 + 0.64000005f), f3 - 0.6f, f4 - 0.71999997f);
		GlStateManager.rotate(f * 45f, 0f, 1f, 0f);
		float f5 = MathHelper.sin(swing * swing * (float)Math.PI);
		float f6 = MathHelper.sin(f1 * (float)Math.PI);
		GlStateManager.rotate(f * f6 * 70f, 0f, 1f, 0f);
		GlStateManager.rotate(f * f5 * -20f, 0f, 0f, 1f);
		boolean slim = "slim".equals(p.getSkinType());
		mc.getTextureManager().bindTexture(new ResourceLocation("ultracraft", "textures/entity/arms/feedbacker" + (slim ? "_slim" : "") + ".png"));
		GlStateManager.translate(f * -1f, 3.6f, 3.5f);
		GlStateManager.rotate(f * 120f, 0f, 0f, 1f);
		GlStateManager.rotate(200f, 1f, 0f, 0f);
		GlStateManager.rotate(f * -135f, 0f, 1f, 0f);
		GlStateManager.translate(f * 5.6f, 0f, 0f);
		Render<?> found = mc.getRenderManager().getEntityRenderObject(p);
		RenderPlayer renderer = (RenderPlayer)found;
		GlStateManager.disableCull();
		if(right)
			renderer.renderRightArm(p);
		else
			renderer.renderLeftArm(p);
		GlStateManager.enableCull();
		GlStateManager.popMatrix();
	}
}
