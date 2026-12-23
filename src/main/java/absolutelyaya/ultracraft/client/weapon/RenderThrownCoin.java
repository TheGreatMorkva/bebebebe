package absolutelyaya.ultracraft.client.weapon;

import absolutelyaya.ultracraft.weapon.EntityThrownCoin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

/** Монета: светящийся спрайт, жёлтый след и блик в окне разделения. */
public class RenderThrownCoin extends Render<EntityThrownCoin>
{
	static final ResourceLocation TEXTURE = new ResourceLocation("ultracraft", "textures/items/coin.png");
	
	public RenderThrownCoin(RenderManager m)
	{
		super(m);
	}
	
	@Override
	public void doRender(EntityThrownCoin e, double x, double y, double z, float yaw, float pt)
	{
		float lastX = OpenGlHelper.lastBrightnessX, lastY = OpenGlHelper.lastBrightnessY;
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240f, 240f);
		GlStateManager.disableLighting();
		GlStateManager.disableCull();
		GlStateManager.enableBlend();
		drawTrail(e, x, y, z, pt);
		
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y + e.height / 2f, z);
		GlStateManager.rotate(-renderManager.playerViewY, 0f, 1f, 0f);
		GlStateManager.rotate((renderManager.options.thirdPersonView == 2 ? -1 : 1) * renderManager.playerViewX, 1f, 0f, 0f);
		bindTexture(TEXTURE);
		GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
		Tessellator t = Tessellator.getInstance();
		BufferBuilder b = t.getBuffer();
		b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
		b.pos(-0.15, -0.15, 0).tex(0, 1).endVertex();
		b.pos(0.15, -0.15, 0).tex(1, 1).endVertex();
		b.pos(0.15, 0.15, 0).tex(1, 0).endVertex();
		b.pos(-0.15, 0.15, 0).tex(0, 0).endVertex();
		t.draw();
		float flash = e.getFlash();
		if(flash > 0.01f)
			drawGlint(flash, (e.ticksExisted + pt) * 9f);
		GlStateManager.popMatrix();
		
		GlStateManager.disableBlend();
		GlStateManager.enableCull();
		GlStateManager.enableLighting();
		OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lastX, lastY);
		super.doRender(e, x, y, z, yaw, pt);
	}
	
	/** Четырёхлучевой блик из треугольников. */
	void drawGlint(float size, float angle)
	{
		GlStateManager.disableTexture2D();
		GlStateManager.depthMask(false);
		GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
		GlStateManager.rotate(angle, 0f, 0f, 1f);
		Tessellator t = Tessellator.getInstance();
		BufferBuilder b = t.getBuffer();
		b.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
		double len = 0.4 * size, w = 0.07 * size;
		for(int i = 0; i < 4; i++)
		{
			double a = i * Math.PI / 2, dx = Math.cos(a), dy = Math.sin(a);
			//z < 0 - перед монетой (ближе к камере), иначе спрайт закрывает центр блика
			b.pos(-dy * w, dx * w, -0.03).color(1f, 1f, 0.9f, 1f).endVertex();
			b.pos(dy * w, -dx * w, -0.03).color(1f, 1f, 0.9f, 1f).endVertex();
			b.pos(dx * len, dy * len, -0.03).color(1f, 0.85f, 0.2f, 0.35f).endVertex();
		}
		t.draw();
		GlStateManager.depthMask(true);
		GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
		GlStateManager.enableTexture2D();
	}
	
	void drawTrail(EntityThrownCoin e, double x, double y, double z, float pt)
	{
		if(e.trail.size() < 2)
			return;
		//мировые точки следа -> координаты отрисовки (смещение от интерполированной позиции монеты)
		double ox = x - (e.lastTickPosX + (e.posX - e.lastTickPosX) * pt);
		double oy = y - (e.lastTickPosY + (e.posY - e.lastTickPosY) * pt);
		double oz = z - (e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * pt);
		List<Vec3d> points = new ArrayList<>();
		for(Vec3d p : e.trail)
			points.add(p.add(ox, oy, oz));
		points.set(points.size() - 1, new Vec3d(x, y + e.height / 2f, z));
		float eye = Minecraft.getMinecraft().getRenderViewEntity() == null ? 0f : Minecraft.getMinecraft().getRenderViewEntity().getEyeHeight();
		GlStateManager.disableTexture2D();
		GlStateManager.depthMask(false);
		GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
		Tessellator t = Tessellator.getInstance();
		BufferBuilder b = t.getBuffer();
		b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
		for(int i = 1; i < points.size(); i++)
		{
			Vec3d a = points.get(i - 1), c = points.get(i);
			Vec3d side = c.subtract(a).crossProduct(new Vec3d(0, eye, 0).subtract(a));
			if(side.lengthSquared() < 1e-8)
				continue;
			side = side.normalize().scale(0.05);
			float fa = 0.4f * (i - 1) / (points.size() - 1), fc = 0.4f * i / (points.size() - 1);
			b.pos(a.x + side.x, a.y + side.y, a.z + side.z).color(1f, 1f, 0f, fa).endVertex();
			b.pos(a.x - side.x, a.y - side.y, a.z - side.z).color(1f, 1f, 0f, fa).endVertex();
			b.pos(c.x - side.x, c.y - side.y, c.z - side.z).color(1f, 1f, 0f, fc).endVertex();
			b.pos(c.x + side.x, c.y + side.y, c.z + side.z).color(1f, 1f, 0f, fc).endVertex();
		}
		t.draw();
		GlStateManager.depthMask(true);
		GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
		GlStateManager.enableTexture2D();
	}
	
	@Override
	protected ResourceLocation getEntityTexture(EntityThrownCoin e)
	{
		return TEXTURE;
	}
}
