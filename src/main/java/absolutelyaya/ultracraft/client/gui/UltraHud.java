package absolutelyaya.ultracraft.client.gui;

import absolutelyaya.ultracraft.HivelData;
import absolutelyaya.ultracraft.client.ClientConfig;
import absolutelyaya.ultracraft.weapon.ItemRevolver;
import absolutelyaya.ultracraft.weapon.WeaponData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

/** UltraHUD: панель здоровья/стамины с соседними предметами хотбара и полоски у прицела (порт UltraHudRenderer). */
public class UltraHud
{
	static final ResourceLocation GUI = new ResourceLocation("ultracraft", "textures/gui/ultrahud.png");
	static final ResourceLocation CROSS = new ResourceLocation("ultracraft", "textures/gui/crosshair_stats.png");
	
	float health = 1f, stamina = 1f, absorption;
	long lastNanos = System.nanoTime();
	
	@SubscribeEvent
	public void onRender(RenderGameOverlayEvent.Post e)
	{
		if(e.getType() != RenderGameOverlayEvent.ElementType.ALL)
			return;
		Minecraft mc = Minecraft.getMinecraft();
		EntityPlayerSP p = mc.player;
		if(p == null || mc.gameSettings.hideGUI || mc.gameSettings.thirdPersonView != 0 || p.isSpectator())
			return;
		if(ClientConfig.hudVisibility == ClientConfig.Visibility.NEVER)
			return;
		HivelData d = HivelData.of(p);
		if(ClientConfig.hudVisibility == ClientConfig.Visibility.LIMITED && !d.enabled)
			return;
		
		long now = System.nanoTime();
		float k = 1f - (float)Math.exp(-(now - lastNanos) / 1e9 * 10.0); //сглаживание не зависит от FPS
		lastNanos = now;
		health += (MathHelper.clamp(p.getHealth() / p.getMaxHealth(), 0f, 1f) - health) * k;
		stamina += (MathHelper.clamp(d.stamina / 90f, 0f, 1f) - stamina) * k;
		absorption += (Math.min(p.getAbsorptionAmount() / 20f, 1f) - absorption) * k;
		
		ScaledResolution sr = new ScaledResolution(mc);
		float pt = e.getPartialTicks();
		GlStateManager.pushMatrix();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
				GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
		GlStateManager.disableDepth();
		GlStateManager.disableLighting();
		GlStateManager.color(1f, 1f, 1f, 1f);
		
		if(ClientConfig.hudCrosshair)
			renderCrosshair(mc, sr);
		renderPanel(mc, p, sr, pt);
		
		GlStateManager.enableDepth();
		GlStateManager.color(1f, 1f, 1f, 1f);
		GlStateManager.popMatrix();
	}
	
	void renderCrosshair(Minecraft mc, ScaledResolution sr)
	{
		mc.getTextureManager().bindTexture(CROSS);
		float cx = sr.getScaledWidth() / 2f, cy = sr.getScaledHeight() / 2f;
		//полоски убывают сверху вниз
		quad(cx - 6, cy - 5 + 11 * (1 - health), 5, 11 * health, 0, 11 - 11 * health, 5, 11 * health, 32, 32, 0.75f);
		quad(cx + 2, cy - 5 + 11 * (1 - stamina), 5, 11 * stamina, 8, 11 - 11 * stamina, 5, 11 * stamina, 32, 32, 0.75f);
	}
	
	void renderPanel(Minecraft mc, EntityPlayerSP p, ScaledResolution sr, float pt)
	{
		float k = ClientConfig.hudScale;
		boolean flip = ClientConfig.switchSides;
		float x = flip ? sr.getScaledWidth() - 6 - 48 * k : 6;
		float y = sr.getScaledHeight() - 6 - 48 * k;
		if(!ClientConfig.hudFixed) //лёгкий параллакс при повороте камеры
		{
			float yaw = p.prevRotationYaw + (p.rotationYaw - p.prevRotationYaw) * pt;
			float pitch = p.prevRotationPitch + (p.rotationPitch - p.prevRotationPitch) * pt;
			float aYaw = p.prevRenderArmYaw + (p.renderArmYaw - p.prevRenderArmYaw) * pt;
			float aPitch = p.prevRenderArmPitch + (p.renderArmPitch - p.prevRenderArmPitch) * pt;
			x += MathHelper.clamp((yaw - aYaw) * 0.5f, -8f, 8f);
			y += MathHelper.clamp((pitch - aPitch) * 0.5f, -8f, 8f);
		}
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, 0);
		GlStateManager.scale(k, k, 1f);
		mc.getTextureManager().bindTexture(GUI);
		quad(0, 0, 48, 48, 0, 0, 48, 48, 80, 64, 0.75f);
		//здоровье, поглощение, стамина (слоты в текстуре: y=36 и y=42)
		quad(2, 36, 44 * health, 4, 2, 48, 44 * health, 4, 80, 64, 1f);
		if(absorption > 0.001f)
			quad(2, 36, 44 * absorption, 4, 2, 56, 44 * absorption, 4, 80, 64, 1f);
		quad(2, 42, 44 * stamina, 4, 2, 52, 44 * stamina, 4, 80, 64, 1f);
		
		//хотбар: выбранный предмет по центру, соседние слева и справа
		int sel = p.inventory.currentItem;
		GlStateManager.enableRescaleNormal();
		RenderHelper.enableGUIStandardItemLighting();
		drawItem(mc, p.inventory.getStackInSlot((sel + 8) % 9), 2, 12, 0.75f);
		drawItem(mc, p.inventory.getStackInSlot((sel + 1) % 9), 34, 12, 0.75f);
		drawItem(mc, p.inventory.getStackInSlot(sel), 12, 4, 1.5f);
		RenderHelper.disableStandardItemLighting();
		GlStateManager.disableRescaleNormal();
		renderWeaponInfo(mc, p, sel);
		GlStateManager.popMatrix();
	}
	
	/** Счётчик монет/зарядов над выбранным револьвером и полоска отката выстрела. */
	void renderWeaponInfo(Minecraft mc, EntityPlayerSP p, int sel)
	{
		ItemStack st = p.inventory.getStackInSlot(sel);
		if(!(st.getItem() instanceof ItemRevolver))
			return;
		ItemRevolver r = (ItemRevolver)st.getItem();
		WeaponData wd = WeaponData.of(p);
		String text = r.kind == ItemRevolver.Kind.MARKSMAN ? "\u00a76" + wd.coins : r.kind == ItemRevolver.Kind.SHARPSHOOTER ? "\u00a7c" + wd.charges : null;
		GlStateManager.enableBlend();
		if(text != null)
			mc.fontRenderer.drawStringWithShadow(text, 24 - mc.fontRenderer.getStringWidth(text) / 2f, 31, 0xFFFFFF);
		float cd = wd.primaryProgress();
		if(cd > 0f)
		{
			GlStateManager.disableTexture2D();
			GlStateManager.color(0.16f, 0.8f, 0.87f, 0.9f);
			Tessellator t = Tessellator.getInstance();
			BufferBuilder b = t.getBuffer();
			b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION);
			float w = 44 * (1f - cd);
			b.pos(2, 29, 0).endVertex();
			b.pos(2, 31, 0).endVertex();
			b.pos(2 + w, 31, 0).endVertex();
			b.pos(2 + w, 29, 0).endVertex();
			t.draw();
			GlStateManager.enableTexture2D();
			GlStateManager.color(1f, 1f, 1f, 1f);
		}
	}
	
	void drawItem(Minecraft mc, ItemStack s, float x, float y, float scale)
	{
		if(s.isEmpty())
			return;
		GlStateManager.pushMatrix();
		GlStateManager.translate(x, y, 0);
		GlStateManager.scale(scale, scale, 1f);
		mc.getRenderItem().renderItemAndEffectIntoGUI(s, 0, 0);
		GlStateManager.popMatrix();
		GlStateManager.disableLighting();
		GlStateManager.enableBlend();
		GlStateManager.disableDepth();
	}
	
	static void quad(float x, float y, float w, float h, float u, float v, float uw, float vh, float tw, float th, float a)
	{
		if(w <= 0 || h <= 0)
			return;
		Tessellator t = Tessellator.getInstance();
		BufferBuilder b = t.getBuffer();
		b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
		b.pos(x, y + h, 0).tex(u / tw, (v + vh) / th).color(1f, 1f, 1f, a).endVertex();
		b.pos(x + w, y + h, 0).tex((u + uw) / tw, (v + vh) / th).color(1f, 1f, 1f, a).endVertex();
		b.pos(x + w, y, 0).tex((u + uw) / tw, v / th).color(1f, 1f, 1f, a).endVertex();
		b.pos(x, y, 0).tex(u / tw, v / th).color(1f, 1f, 1f, a).endVertex();
		t.draw();
	}
}
