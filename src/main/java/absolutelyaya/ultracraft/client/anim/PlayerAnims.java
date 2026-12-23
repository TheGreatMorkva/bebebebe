package absolutelyaya.ultracraft.client.anim;

import absolutelyaya.ultracraft.HivelData;
import absolutelyaya.ultracraft.Ultracraft;
import absolutelyaya.ultracraft.net.AnimMsg;
import absolutelyaya.ultracraft.net.Net;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerArmorBase;
import net.minecraft.client.renderer.entity.layers.LayerCustomHead;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Анимации тела игрока (рывок, слайд, слэм, удар) вместо PlayerAnimator из оригинала.
 * Читает тот же player.animation.json. Видны от третьего лица и другим игрокам (как и в оригинале, FirstPersonMode.NONE).
 * <p>
 * Как это работает: модель игрока в RenderPlayer подменяется на {@link AnimatedModelPlayer}, которая после ванильной позы
 * переопределяет положение/поворот частей тела по ключевым кадрам, а "body" (смещение и поворот всего тела) накладывается
 * через матрицу в RenderPlayerEvent.
 */
public class PlayerAnims
{
	public static final int DASH_FORWARD = 0, DASH_JUMP = 1, DASH_BACK = 2, DASH_LEFT = 3, DASH_RIGHT = 4, START_SLIDE = 5, STOP_SLIDE = 6,
			SLAM_LOOP = 7, SLAM_IMPACT = 8, SLAM_JUMP = 9, SLAM_DIVE = 10, SLAMSTORE_DIVE = 11, PUNCH = 12, KNUCKLE_BLAST = 13,
			PUNCH_FLIPPED = 14, KNUCKLE_BLAST_FLIPPED = 15, SLIDE_PUNCH = 16, SLIDE_PUNCH_FLIPPED = 17, SLIDE_KNUCKLE_BLAST = 18,
			SLIDE_KNUCKLE_BLAST_FLIPPED = 19;
	
	static final Logger LOG = LogManager.getLogger("ultracraft");
	static List<AnimData> ANIMS = new ArrayList<>();
	static boolean loaded, installFailed;
	static final Map<UUID, Active> ACTIVE = new HashMap<>();
	static int clock;
	static EntityPlayer pushedFor;
	/** Сколько тиков анимация плавно возвращает тело в обычную позу после окончания или остановки. */
	static final int FADE_OUT = 6;
	
	static final class Active
	{
		final int id;
		final AnimData anim;
		final int start, fade;
		final Active prev;
		int idle;
		int endAt = -1, fadeOut = FADE_OUT; //endAt: тик (от старта), с которого идёт плавное завершение
		
		Active(int id, AnimData anim, int start, int fade, Active prev)
		{
			this.id = id;
			this.anim = anim;
			this.start = start;
			this.fade = fade;
			this.prev = prev;
		}
		
		boolean isSlideAnim()
		{
			return id == START_SLIDE || (id >= SLIDE_PUNCH && id <= SLIDE_KNUCKLE_BLAST_FLIPPED);
		}
	}
	
	//загрузка и запуск
	
	static void ensureLoaded()
	{
		if(loaded)
			return;
		loaded = true;
		try(InputStreamReader r = new InputStreamReader(Minecraft.getMinecraft().getResourceManager()
				.getResource(new ResourceLocation(Ultracraft.MODID, "player_animation/player.animation.json")).getInputStream(), StandardCharsets.UTF_8))
		{
			JsonObject root = new JsonParser().parse(r).getAsJsonObject();
			ANIMS = AnimData.parse(root.getAsJsonObject("animations"));
		}
		catch(Exception e)
		{
			LOG.error("Error while loading Player Animations", e);
			ANIMS = new ArrayList<>();
		}
	}
	
	/** Запуск анимации на локальном игроке: проигрывается сразу и рассылается остальным. */
	public static void play(EntityPlayer p, int id, int fade)
	{
		if(p == null)
			return;
		playLocal(p, id, fade);
		Net.CH.sendToServer(new AnimMsg(id, fade));
	}
	
	/** Плавно завершает текущую анимацию (и у остальных игроков). */
	public static void stop(EntityPlayer p, int fade)
	{
		if(p == null || !ACTIVE.containsKey(p.getUniqueID()))
			return;
		play(p, -1, fade);
	}
	
	static void beginFadeOut(Active a, int fade)
	{
		if(a.endAt >= 0)
			return;
		a.endAt = Math.max(clock - a.start, 0);
		a.fadeOut = Math.max(fade, FADE_OUT);
	}
	
	/** Запуск только на этом клиенте (для чужих игроков по пакету). id &lt; 0 плавно останавливает анимацию. */
	public static void playLocal(EntityPlayer p, int id, int fade)
	{
		ensureLoaded();
		if(id < 0 || id >= ANIMS.size())
		{
			Active cur = ACTIVE.get(p.getUniqueID());
			if(cur != null)
				beginFadeOut(cur, fade);
			return;
		}
		Active old = ACTIVE.get(p.getUniqueID());
		ACTIVE.put(p.getUniqueID(), new Active(id, ANIMS.get(id), clock, fade, old == null ? null : copyOf(old)));
	}
	
	static Active copyOf(Active o)
	{
		Active c = new Active(o.id, o.anim, o.start, 0, null);
		c.endAt = o.endAt;
		c.fadeOut = o.fadeOut;
		return c;
	}
	
	//события
	
	@SubscribeEvent
	public void onClientTick(TickEvent.ClientTickEvent e)
	{
		Minecraft mc = Minecraft.getMinecraft();
		if(e.phase != TickEvent.Phase.END || mc.isGamePaused())
			return;
		clock++;
		if(mc.world == null)
		{
			ACTIVE.clear();
			return;
		}
		for(Iterator<Map.Entry<UUID, Active>> it = ACTIVE.entrySet().iterator(); it.hasNext(); )
		{
			Map.Entry<UUID, Active> en = it.next();
			Active a = en.getValue();
			EntityPlayer p = mc.world.getPlayerEntityByUUID(en.getKey());
			if(p == null || p.isDead || p.getHealth() <= 0f)
			{
				it.remove();
				continue;
			}
			int age = clock - a.start;
			if(a.endAt >= 0 ? age > a.endAt + a.fadeOut + 1 : (!a.anim.loop && age > a.anim.length * 20f + FADE_OUT + 1))
			{
				it.remove();
				continue;
			}
			if(a.endAt < 0 && a.anim.loop)
				checkStale(a, p);
		}
	}
	
	/** Страховка: зацикленная анимация (слайд, слэм) не должна держать позу, когда само действие уже закончилось. */
	static void checkStale(Active a, EntityPlayer p)
	{
		boolean stale;
		int limit;
		if(p instanceof EntityPlayerSP)
		{
			HivelData d = HivelData.of(p);
			stale = !d.enabled || (a.isSlideAnim() && !d.sliding) || (a.id == SLAM_LOOP && !d.slamming);
			limit = 3;
		}
		else if(a.isSlideAnim()) //у чужих игроков состояния нет: слайд без движения - значит закончился
		{
			double dx = p.posX - p.prevPosX, dz = p.posZ - p.prevPosZ;
			stale = dx * dx + dz * dz < 0.0004;
			limit = 10;
		}
		else if(a.id == SLAM_LOOP)
		{
			stale = p.onGround;
			limit = 3;
		}
		else
			return;
		if(!stale)
			a.idle = 0;
		else if(++a.idle > limit)
			beginFadeOut(a, FADE_OUT);
	}
	
	@SubscribeEvent
	public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent e)
	{
		ACTIVE.clear();
	}
	
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public void onRenderPre(RenderPlayerEvent.Pre e)
	{
		if(e.isCanceled())
			return;
		install(e.getRenderer());
		EntityPlayer p = e.getEntityPlayer();
		float[] b = body(p, e.getPartialRenderTick());
		if(b == null)
			return;
		//"body" - смещение/поворот всего тела в системе координат после поворота по рысканью (как applyRotations).
		//Матрица оборачивается так (T R B R^-1 T^-1), чтобы ванильные T и R, применяемые дальше, дали T R B.
		double y = e.getY() - (p.isSneaking() ? 0.125 : 0.0);
		float yaw = 180f - interpolate(p.prevRenderYawOffset, p.renderYawOffset, e.getPartialRenderTick());
		GlStateManager.pushMatrix();
		pushedFor = p;
		GlStateManager.translate((float)e.getX(), (float)y, (float)e.getZ());
		GlStateManager.rotate(yaw, 0f, 1f, 0f);
		GlStateManager.translate(b[0], b[1] + 0.7f, b[2]);
		GlStateManager.rotate((float)Math.toDegrees(b[5]), 0f, 0f, 1f);
		GlStateManager.rotate((float)Math.toDegrees(b[4]), 0f, 1f, 0f);
		GlStateManager.rotate((float)Math.toDegrees(b[3]), 1f, 0f, 0f);
		GlStateManager.translate(0f, -0.7f, 0f);
		GlStateManager.rotate(-yaw, 0f, 1f, 0f);
		GlStateManager.translate((float)-e.getX(), (float)-y, (float)-e.getZ());
	}
	
	@SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
	public void onRenderPost(RenderPlayerEvent.Post e)
	{
		if(pushedFor == e.getEntityPlayer())
		{
			pushedFor = null;
			GlStateManager.popMatrix();
		}
	}
	
	static float interpolate(float prev, float cur, float pt)
	{
		float f = cur - prev;
		while(f < -180f)
			f += 360f;
		while(f >= 180f)
			f -= 360f;
		return prev + pt * f;
	}
	
	//подмена моделей
	
	@SuppressWarnings({"unchecked", "rawtypes"})
	static void install(RenderPlayer r)
	{
		if(installFailed || r.getMainModel() instanceof AnimatedModelPlayer)
			return;
		AnimatedModelPlayer model = new AnimatedModelPlayer(0f, Minecraft.getMinecraft().getRenderManager().getSkinMap().get("slim") == r);
		try
		{
			ObfuscationReflectionHelper.setPrivateValue(RenderLivingBase.class, r, model, "mainModel", "field_77045_g");
		}
		catch(Exception ex)
		{
			installFailed = true;
			LOG.error("Could not install animated player model, player animations are disabled", ex);
			return;
		}
		try
		{
			List<LayerRenderer> layers = ObfuscationReflectionHelper.getPrivateValue(RenderLivingBase.class, r, "layerRenderers", "field_177097_h");
			for(LayerRenderer l : layers)
			{
				if(l instanceof LayerCustomHead) //хранит ссылку на голову старой модели
					ObfuscationReflectionHelper.setPrivateValue(LayerCustomHead.class, (LayerCustomHead)l, model.bipedHead, "modelRenderer", "field_177209_a");
				else if(l instanceof LayerArmorBase)
				{
					ObfuscationReflectionHelper.setPrivateValue(LayerArmorBase.class, (LayerArmorBase)l, new AnimatedBiped(0.5f), "modelLeggings", "field_177189_c");
					ObfuscationReflectionHelper.setPrivateValue(LayerArmorBase.class, (LayerArmorBase)l, new AnimatedBiped(1f), "modelArmor", "field_177186_d");
				}
			}
		}
		catch(Exception ex)
		{
			LOG.warn("Could not patch player render layers (armor/head items won't follow animations)", ex);
		}
	}
	
	//применение анимации
	
	static float[] lerp(float[] a, float[] b, float f)
	{
		return new float[]{a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f};
	}
	
	static float[] sample(Active a, String bone, boolean rot, float t)
	{
		AnimData.Bone b = a.anim.bones.get(bone);
		if(b == null)
			return null;
		AnimData.Track tr = rot ? b.rot : b.pos;
		if(tr == null)
			return null;
		float sec = t / 20f;
		if(a.anim.loop)
			sec = a.anim.length > 0f ? sec % a.anim.length : 0f;
		return tr.sample(sec);
	}
	
	/** Множитель затухания в конце неповторяющейся анимации. */
	static float outWeight(Active a, float t)
	{
		float k = 1f;
		if(!a.anim.loop) //после последнего кадра поза плавно возвращается к обычной
			k = MathHelper.clamp(1f - (t - a.anim.length * 20f) / FADE_OUT, 0f, 1f);
		if(a.endAt >= 0)
			k = Math.min(k, MathHelper.clamp(1f - (t - a.endAt) / a.fadeOut, 0f, 1f));
		return k;
	}
	
	static float inWeight(Active a, float t)
	{
		return a.fade > 0 ? MathHelper.clamp(t / a.fade, 0f, 1f) : 1f;
	}
	
	/** Смешивание: из (прошлая анимация или ваниль) в (эта анимация или ваниль) по весу w, затем с ванилью по k. */
	static float[] mix(float[] base, float[] cur, float[] prev, float w, float k, float pk)
	{
		float[] from = prev != null ? lerp(base, prev, pk) : base;
		float[] to = cur != null ? cur : base;
		return lerp(base, lerp(from, to, w), k);
	}
	
	static float[] toPos(float[] v, float dx, float dy, float dz)
	{
		return v == null ? null : new float[]{dx + v[0], dy - v[1], dz + v[2]};
	}
	
	static float[] toRot(float[] v)
	{
		return v == null ? null : new float[]{(float)Math.toRadians(v[0]), (float)Math.toRadians(v[1]), (float)Math.toRadians(v[2])};
	}
	
	/** @return {x, y, z (в блоках), pitch, yaw, roll (в радианах)} или null, если анимации нет. */
	static float[] body(EntityPlayer p, float pt)
	{
		Active a = ACTIVE.get(p.getUniqueID());
		if(a == null)
			return null;
		float t = clock - a.start + pt;
		float k = outWeight(a, t), w = inWeight(a, t);
		Active pr = w < 1f ? a.prev : null;
		float pk = pr == null ? 1f : outWeight(pr, clock - pr.start + pt);
		float[] cp = sample(a, "body", false, t), cr = sample(a, "body", true, t);
		float[] pp = pr == null ? null : sample(pr, "body", false, clock - pr.start + pt);
		float[] prr = pr == null ? null : sample(pr, "body", true, clock - pr.start + pt);
		if(cp == null && cr == null && pp == null && prr == null)
			return null;
		float[] zero = {0f, 0f, 0f};
		//как в оригинальной библиотеке: позиция в пикселях /16 с обратным X, поворот - обратные pitch и yaw
		float[] pos = mix(zero, cp == null ? null : new float[]{-cp[0] / 16f, cp[1] / 16f, cp[2] / 16f}, pp == null ? null : new float[]{-pp[0] / 16f, pp[1] / 16f, pp[2] / 16f}, w, k, pk);
		float[] c = toRot(cr), pv = toRot(prr);
		float[] rot = mix(zero, c == null ? null : new float[]{-c[0], -c[1], c[2]}, pv == null ? null : new float[]{-pv[0], -pv[1], pv[2]}, w, k, pk);
		return new float[]{pos[0], pos[1], pos[2], rot[0], rot[1], rot[2]};
	}
	
	/**
	 * Возвращает все части модели в исходное положение перед ванильным расчётом позы.
	 * Ванильный setRotationAngles не перезаписывает часть значений (X ног, X/Z головы и тела, поворот Z головы и тела),
	 * поэтому после анимации они оставались смещёнными и поза "залипала".
	 */
	public static void resetPose(ModelBiped m, boolean slim)
	{
		float armY = slim ? 2.5f : 2f;
		resetPart(m.bipedHead, 0f, 0f, 0f);
		resetPart(m.bipedBody, 0f, 0f, 0f);
		resetPart(m.bipedRightArm, -5f, armY, 0f);
		resetPart(m.bipedLeftArm, 5f, armY, 0f);
		resetPart(m.bipedRightLeg, -1.9f, 12f, 0.1f);
		resetPart(m.bipedLeftLeg, 1.9f, 12f, 0.1f);
	}
	
	static void resetPart(ModelRenderer r, float x, float y, float z)
	{
		r.rotationPointX = x;
		r.rotationPointY = y;
		r.rotationPointZ = z;
		r.rotateAngleX = r.rotateAngleY = r.rotateAngleZ = 0f;
	}
	
	/** Накладывает анимацию на части модели (вызывается после ванильного setRotationAngles). */
	public static void apply(ModelBiped m, EntityPlayer p, boolean slim)
	{
		Active a = ACTIVE.get(p.getUniqueID());
		if(a == null)
			return;
		float pt = Minecraft.getMinecraft().getRenderPartialTicks();
		float t = clock - a.start + pt;
		float k = outWeight(a, t), w = inWeight(a, t);
		if(k <= 0f)
			return;
		Active pr = w < 1f ? a.prev : null;
		float tp = pr == null ? 0f : clock - pr.start + pt;
		float pk = pr == null ? 1f : outWeight(pr, tp);
		float armY = slim ? 2.5f : 2f;
		part(a, pr, t, tp, w, k, pk, "head", m.bipedHead, 0f, 0f, 0f);
		part(a, pr, t, tp, w, k, pk, "torso", m.bipedBody, 0f, 0f, 0f);
		part(a, pr, t, tp, w, k, pk, "right_arm", m.bipedRightArm, -5f, armY, 0f);
		part(a, pr, t, tp, w, k, pk, "left_arm", m.bipedLeftArm, 5f, armY, 0f);
		part(a, pr, t, tp, w, k, pk, "right_leg", m.bipedRightLeg, -1.9f, 12f, 0.1f);
		part(a, pr, t, tp, w, k, pk, "left_leg", m.bipedLeftLeg, 1.9f, 12f, 0.1f);
		//второй слой одежды копирует позу основных частей
		ModelBase.copyModelAngles(m.bipedHead, m.bipedHeadwear);
		if(m instanceof ModelPlayer)
		{
			ModelPlayer mp = (ModelPlayer)m;
			ModelBase.copyModelAngles(m.bipedBody, mp.bipedBodyWear);
			ModelBase.copyModelAngles(m.bipedLeftArm, mp.bipedLeftArmwear);
			ModelBase.copyModelAngles(m.bipedRightArm, mp.bipedRightArmwear);
			ModelBase.copyModelAngles(m.bipedLeftLeg, mp.bipedLeftLegwear);
			ModelBase.copyModelAngles(m.bipedRightLeg, mp.bipedRightLegwear);
		}
	}
	
	static void part(Active a, Active pr, float t, float tp, float w, float k, float pk, String bone, ModelRenderer r, float dx, float dy, float dz)
	{
		float[] cp = toPos(sample(a, bone, false, t), dx, dy, dz), cr = toRot(sample(a, bone, true, t));
		float[] pp = pr == null ? null : toPos(sample(pr, bone, false, tp), dx, dy, dz), prr = pr == null ? null : toRot(sample(pr, bone, true, tp));
		if(cp != null || pp != null)
		{
			float[] v = mix(new float[]{r.rotationPointX, r.rotationPointY, r.rotationPointZ}, cp, pp, w, k, pk);
			r.rotationPointX = v[0];
			r.rotationPointY = v[1];
			r.rotationPointZ = v[2];
		}
		if(cr != null || prr != null)
		{
			float[] v = mix(new float[]{r.rotateAngleX, r.rotateAngleY, r.rotateAngleZ}, cr, prr, w, k, pk);
			r.rotateAngleX = v[0];
			r.rotateAngleY = v[1];
			r.rotateAngleZ = v[2];
		}
	}
}
