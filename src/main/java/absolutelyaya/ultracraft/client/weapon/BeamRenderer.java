package absolutelyaya.ultracraft.client.weapon;

import absolutelyaya.ultracraft.weapon.Hitscan;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Лучи выстрелов: плоские ленты, повёрнутые к камере, с затуханием. */
public class BeamRenderer
{
	static final int LIFE = 10;
	static final List<Beam> BEAMS = new ArrayList<>();
	
	static class Beam
	{
		Vec3d from, to;
		byte type;
		int age;
	}
	
	public static void add(Vec3d from, Vec3d to, byte type)
	{
		Beam b = new Beam();
		b.from = from;
		b.to = to;
		b.type = type;
		BEAMS.add(b);
	}
	
	@SubscribeEvent
	public void onTick(TickEvent.ClientTickEvent e)
	{
		if(e.phase != TickEvent.Phase.END)
			return;
		for(Iterator<Beam> it = BEAMS.iterator(); it.hasNext(); )
			if(++it.next().age > LIFE)
				it.remove();
	}
	
	static float[] color(byte type)
	{
		switch(type)
		{
			case Hitscan.PIERCE: return new float[]{0.3f, 0.8f, 1f};
			case Hitscan.SHARPSHOOTER: return new float[]{1f, 0.3f, 0.3f};
			case Hitscan.SLAB: return new float[]{1f, 0.6f, 0.2f};
			case Hitscan.COIN: return new float[]{1f, 0.9f, 0.4f};
			default: return new float[]{1f, 0.85f, 0.5f};
		}
	}
	
	@SubscribeEvent
	public void onRender(RenderWorldLastEvent e)
	{
		if(BEAMS.isEmpty())
			return;
		Entity view = Minecraft.getMinecraft().getRenderViewEntity();
		if(view == null)
			return;
		float pt = e.getPartialTicks();
		double cx = view.lastTickPosX + (view.posX - view.lastTickPosX) * pt;
		//начало координат рендера мира - у ног наблюдателя; высота глаз нужна только для поворота ленты к камере
		double cy = view.lastTickPosY + (view.posY - view.lastTickPosY) * pt;
		double cz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * pt;
		GlStateManager.pushMatrix();
		GlStateManager.disableTexture2D();
		GlStateManager.disableLighting();
		GlStateManager.enableBlend();
		GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
		GlStateManager.depthMask(false);
		GlStateManager.disableCull();
		Tessellator t = Tessellator.getInstance();
		BufferBuilder b = t.getBuffer();
		b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
		for(Beam beam : BEAMS)
		{
			float life = 1f - (beam.age + pt) / LIFE;
			if(life <= 0)
				continue;
			Vec3d dir = beam.to.subtract(beam.from);
			Vec3d toCam = new Vec3d(cx - beam.from.x, cy + view.getEyeHeight() - beam.from.y, cz - beam.from.z);
			Vec3d side = dir.crossProduct(toCam);
			if(side.lengthSquared() < 1e-8)
				continue;
			side = side.normalize().scale(0.03 + 0.05 * life);
			float[] c = color(beam.type);
			double ax = beam.from.x - cx, ay = beam.from.y - cy, az = beam.from.z - cz;
			double bx = beam.to.x - cx, by = beam.to.y - cy, bz = beam.to.z - cz;
			b.pos(ax + side.x, ay + side.y, az + side.z).color(c[0], c[1], c[2], life).endVertex();
			b.pos(ax - side.x, ay - side.y, az - side.z).color(c[0], c[1], c[2], life).endVertex();
			b.pos(bx - side.x, by - side.y, bz - side.z).color(c[0], c[1], c[2], life).endVertex();
			b.pos(bx + side.x, by + side.y, bz + side.z).color(c[0], c[1], c[2], life).endVertex();
		}
		t.draw();
		GlStateManager.enableCull();
		GlStateManager.depthMask(true);
		GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
		GlStateManager.enableTexture2D();
		GlStateManager.popMatrix();
	}
}
