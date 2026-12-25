package absolutelyaya.ultracraft.client;

import absolutelyaya.ultracraft.HivelCommon;
import absolutelyaya.ultracraft.HivelConfig;
import absolutelyaya.ultracraft.HivelData;
import absolutelyaya.ultracraft.client.anim.PlayerAnims;
import absolutelyaya.ultracraft.compat.GokiStatsCompat;
import absolutelyaya.ultracraft.net.DashMsg;
import absolutelyaya.ultracraft.net.Net;
import absolutelyaya.ultracraft.net.SlamMsg;
import absolutelyaya.ultracraft.net.StateMsg;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MovementInput;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Порт движения High Velocity Mode (рывок, слайд, слэм, прыжки от стен) из ClientPlayerEntityMixin оригинального мода.
 * Выполняется в конце тика локального игрока: скорость, заданная здесь, применяется в следующем тике.
 */
final class ClientMovement
{
	static final float BASE_JUMP = 0.42f;
	
	static double dashX, dashZ, slideX, slideZ;
	static boolean grounded, dashPressed, wasDashPressed, slidePressed, wasSlidePressed, strongSlam, slamStored, jumping, wasJumping,
			lastOnGround, wasActive, wasSlamming, sentE, sentS, sentM;
	static float inForward, inStrafe, slideVelocity;
	static int slamTicks, curSlamCooldown, slamJumpTimer, coyote, curSlidePreservationTicks, slideTicks, curWallJumps, disableJumpTicks,
			blockVanillaJump;
	static EntityPlayerSP lastPlayer;
	
	private ClientMovement() {}
	
	//ввод
	
	static void onInput(EntityPlayerSP p, MovementInput in)
	{
		HivelData d = HivelData.of(p);
		if(!HivelCommon.isActive(p, d))
		{
			inForward = in.moveForward;
			inStrafe = in.moveStrafe;
			jumping = in.jump;
			return;
		}
		if(in.sneak) //Shift - это рывок, а не приседание
		{
			in.moveStrafe /= 0.3f;
			in.moveForward /= 0.3f;
			in.sneak = false;
		}
		inForward = in.moveForward;
		inStrafe = in.moveStrafe;
		jumping = in.jump && disableJumpTicks == 0;
		if(d.sliding)
			in.moveForward = in.moveStrafe = 0f; //слайд идёт по заданному направлению
		if(d.sliding || d.wasDashing() || slamJumpTimer > 0 || d.slamming || disableJumpTicks > 0 || blockVanillaJump > 0)
			in.jump = false; //обычный прыжок заменяют прыжки из рывка/слайда/слэма
	}
	
	//тик
	
	static void tick(EntityPlayerSP p)
	{
		HivelData d = HivelData.of(p);
		if(p != lastPlayer)
		{
			lastPlayer = p;
			reset();
			sendState(d, true);
		}
		d.tick(p);
		if(disableJumpTicks > 0)
			disableJumpTicks--;
		if(blockVanillaJump > 0)
			blockVanillaJump--;
		if(curSlamCooldown > 0)
			curSlamCooldown--;
		if(slamJumpTimer > 0)
		{
			slamJumpTimer--;
			if(slamJumpTimer == 0 && slamStored)
				slamStored = false;
		}
		HivelCommon.applySpeed(p, d);
		HivelCommon.applyAirControl(p, d);
		
		if(!HivelCommon.isActive(p, d))
		{
			if(d.ignoreSlowdown)
				d.ignoreSlowdown = false;
			if(d.sliding || d.slamming)
				PlayerAnims.stop(p, 6);
			if(d.sliding)
				d.sliding = false;
			if(d.slamming)
			{
				d.slamming = false;
				slamStored = false;
			}
			wasSlamming = false;
			wasActive = false;
			HivelCommon.applySize(p, d);
			sendState(d, false);
			return;
		}
		if(!wasActive)
		{
			wasActive = true;
			curWallJumps = HivelConfig.wallJumps;
			grounded = lastOnGround = p.onGround;
		}
		
		Minecraft mc = Minecraft.getMinecraft();
		dashPressed = mc.currentScreen == null && ClientInit.DASH.isKeyDown();
		slidePressed = mc.currentScreen == null && ClientInit.SLIDE.isKeyDown();
		
		preserveVelocity(p, d);
		
		//проверка земли
		boolean newGrounded = isGrounded(p, HivelConfig.groundCheckDistance);
		if(!grounded && newGrounded) //приземление
		{
			coyote = 0;
			curWallJumps = HivelConfig.wallJumps;
			curSlidePreservationTicks = HivelConfig.slidePreservationTicks;
		}
		if(!grounded && coyote <= HivelConfig.coyoteThreshold)
			coyote++;
		
		//рывок
		if(!d.isDashing() && dashPressed && !wasDashPressed)
			tryDash(p, d);
		if(d.isDashing())
			setVel(p, dashX * HivelConfig.dashVelocity, 0, dashZ * HivelConfig.dashVelocity);
		//прыжок из рывка
		if(d.wasDashing() && canJump() && jumping && !wasJumping)
		{
			d.onDashJump();
			float leaperH = GokiStatsCompat.getHorizontalJumpMultiplier(p);
			if(!d.consumeStamina(p))
				setVel(p, dashX * 0.3 * leaperH, p.motionY, dashZ * 0.3 * leaperH);
			else
			{
				p.motionX *= leaperH;
				p.motionZ *= leaperH;
			}
			p.motionY += jumpVelocity(p) * HivelConfig.dashJumpVerticalVelocityMultiplier;
			d.setIgnoreSlowdown(p, true);
			slideVelocity = HivelConfig.dashVelocity;
			blockVanillaJump = 2;
			PlayerAnims.play(p, inForward >= 0 ? PlayerAnims.DASH_FORWARD : PlayerAnims.DASH_BACK, 5);
		}
		//конец рывка
		if(d.wasDashing() && !d.isDashing())
		{
			float slip = slipperiness(p);
			if(!grounded)
				setVel(p, dashX * HivelConfig.dashAirStopVelocityMultiplier, 0, dashZ * HivelConfig.dashAirStopVelocityMultiplier);
			else if(slip > HivelConfig.dashSlipAndSlideThreshold)
			{
				double m = Math.min(slip - HivelConfig.dashSlipAndSlideReduction, HivelConfig.dashSlipAndSlideThreshold);
				setVel(p, dashX * m, 0, dashZ * m);
			}
			else
				setVel(p, dashX * HivelConfig.dashGroundStopVelocityMultiplier, 0, dashZ * HivelConfig.dashGroundStopVelocityMultiplier);
		}
		
		//слайд / слэм
		if(slidePressed && !wasSlidePressed && !d.slamming)
		{
			if(!isGrounded(p, HivelConfig.slideStartGroundTolerance) && !p.collidedVertically && curSlamCooldown == 0) //старт слэма
			{
				d.cancelDash();
				slamTicks = 0;
				d.slamming = true;
				strongSlam = true;
				d.sliding = false;
				d.ignoreSlowdown = false;
				PlayerAnims.play(p, PlayerAnims.SLAM_LOOP, 5);
			}
			else if(!jumping && !d.isDashing() && !d.sliding) //старт слайда, если возможно
			{
				double yaw = Math.toRadians(p.rotationYaw);
				BlockPos pos = new BlockPos(MathHelper.floor(p.posX - Math.sin(yaw)), MathHelper.floor(p.posY), MathHelper.floor(p.posZ + Math.cos(yaw)));
				setSliding(p, d, (isGrounded(p, HivelConfig.slideStartGroundTolerance) || p.collidedVertically) && isUnSolid(p.world, pos), d.sliding);
			}
			else if(d.sliding)
			{
				d.sliding = false;
				PlayerAnims.play(p, PlayerAnims.STOP_SLIDE, 0);
			}
		}
		if(strongSlam && !slidePressed)
			strongSlam = false;
		//прыжок из слэма
		if(slamJumpTimer > 0 && jumping && !wasJumping)
		{
			slamJumpTimer = -1;
			if(slidePressed && !strongSlam) //Dive // Ultradive
			{
				double yaw = Math.toRadians(p.rotationYaw);
				double v = slamStored ? HivelConfig.slamStoreDiveVelocity : HivelConfig.slamDiveVelocity;
				float leaperH = GokiStatsCompat.getHorizontalJumpMultiplier(p);
				setVel(p, -Math.sin(yaw) * v * leaperH, jumpVelocity(p) * HivelConfig.slamDiveVerticalVelocityMultiplier, Math.cos(yaw) * v * leaperH);
				d.setIgnoreSlowdown(p, true);
				d.sliding = false;
				PlayerAnims.play(p, slamStored ? PlayerAnims.SLAMSTORE_DIVE : PlayerAnims.SLAM_DIVE, 0);
			}
			else
			{
				PlayerAnims.play(p, PlayerAnims.SLAM_JUMP, 0);
				setVel(p, 0, jumpVelocity(p) * (slamStored ? HivelConfig.slamStoreJumpVelocityMultiplier : HivelConfig.slamJumpVelocityMultiplier)
						+ slamTicks * HivelConfig.slamTickVelocityBonus, 0);
			}
			slamStored = false;
			slamTicks = 0;
			blockVanillaJump = 2;
		}
		// Удар слэма: motionY после vanilla collision часто уже равен 0,
		// поэтому не используем его как обязательное условие приземления.
		if(d.slamming && (p.onGround || (p.collidedVertically && newGrounded)))
		{
			// Сила слэма определяется состоянием Ctrl именно в момент удара.
			strongSlam = slidePressed;
			d.slamming = false;
			slamStored = false; //как в оригинале: setSlammingClient(false) сбрасывает хранение
			slamJumpTimer = HivelConfig.slamJumpWindow;
			curSlamCooldown = HivelConfig.slamCooldown;
			PlayerAnims.play(p, PlayerAnims.SLAM_IMPACT, 0);
			slideVelocity = slamStored ? HivelConfig.slamStoreSlideVelocity : HivelConfig.slamSlideVelocity;
		}
		//скорость слэма
		if(d.slamming)
		{
			slamTicks++;
			if(!slamStored)
				setVel(p, 0, -HivelConfig.slamVelocity, 0);
			else if(grounded)
				slamStored = false;
			if(jumping && wasJumping) //защита от спама слэмом зажатым пробелом
				disableJumpTicks = HivelConfig.slamDisableJumpTicks;
		}
		//тик слайда
		if(d.sliding)
		{
			if(jumping && !wasJumping && canJump()) //прыжок из слайда
			{
				float leaperH = GokiStatsCompat.getHorizontalJumpMultiplier(p);
				setVel(p, slideX * Math.min(slideVelocity + HivelConfig.slideJumpSpeedBonus, HivelConfig.slideSpeedSoftCap) * leaperH, p.motionY,
						slideZ * Math.min(slideVelocity + HivelConfig.slideJumpSpeedBonus, HivelConfig.slideSpeedSoftCap) * leaperH);
				p.motionY += jumpVelocity(p) * HivelConfig.slideJumpVerticalVelocityMultiplier;
				d.setIgnoreSlowdown(p, true);
				curSlidePreservationTicks = -1;
				blockVanillaJump = 2;
			}
			else //скорость слайда
				setVel(p, slideX * slideVelocity, p.motionY, slideZ * slideVelocity);
			double moved = Math.sqrt((p.posX - p.prevPosX) * (p.posX - p.prevPosX) + (p.posZ - p.prevPosZ) * (p.posZ - p.prevPosZ));
			boolean didMove = moved > slideVelocity / 2f || slideTicks < 1;
			slideTicks++;
			if(!(slidePressed && !d.slamming && didMove && !jumping))
			{
				setSliding(p, d, false, d.sliding); //конец слайда
				if(!jumping)
					curSlidePreservationTicks = HivelConfig.slidePreservationTicks;
			}
			if(!grounded)
				slideTicks = 0;
		}
		
		//скольжение по воде
		World w = p.world;
		boolean waterBelow = w.getBlockState(new BlockPos(MathHelper.floor(p.posX), MathHelper.floor(p.posY - 0.1), MathHelper.floor(p.posZ))).getMaterial() == Material.WATER;
		boolean waterAt = w.getBlockState(new BlockPos(MathHelper.floor(p.posX), MathHelper.floor(p.posY + 0.1), MathHelper.floor(p.posZ))).getMaterial() == Material.WATER;
		if(d.sliding && waterBelow && !waterAt)
			p.motionY = Math.max(BASE_JUMP / 2f, p.motionY * -HivelConfig.skimUpwardsVelocityMultiplier);
		
		//скольжение по стене
		AxisAlignedBB bb = p.getEntityBoundingBox();
		List<AxisAlignedBB> walls = new ArrayList<>(w.getCollisionBoxes(p, bb.grow(0.1, 0, 0))); //оси X и Z проверяются отдельно, чтобы не ловить диагонали
		walls.addAll(w.getCollisionBoxes(p, bb.grow(0, 0, 0.1)));
		boolean touchingWall = !walls.isEmpty();
		if(!d.slamming && !d.sliding && touchingWall && !grounded)
			p.motionY = Math.max(p.motionY, -HivelConfig.wallSlideVelocity);
		//прыжок от стены
		if(curWallJumps > 0 && !isGrounded(p, 0.5f) && jumping && !wasJumping && !lastOnGround && touchingWall &&
				   (HivelConfig.slamStorage || !d.slamming) && !d.sliding)
			wallJump(p, d, walls);
		
		//сброс «игнорирования замедления»
		if(p.collidedVertically && grounded && !d.isDashing())
			d.ignoreSlowdown = false;
		
		//слэм: смена состояния
		if(wasSlamming != d.slamming)
		{
			if(!d.slamming)
			{
				boolean strong = strongSlam && d.consumeStamina(p);
				Net.CH.sendToServer(new SlamMsg(strong));
			}
			wasSlamming = d.slamming;
		}
		if(d.sliding)
		{
			// Ванильный view bobbing зависит от пройденной дистанции, а не от обычного спринта.
			// При слайде сбрасываем его фазы, чтобы быстрое перемещение не трясло камеру.
			p.distanceWalkedModified = 0f;
			p.prevDistanceWalkedModified = 0f;
			p.cameraYaw = 0f;
			p.prevCameraYaw = 0f;
		}
		if(d.sliding && slideVelocity > HivelConfig.baseSlideVelocity && slideTicks > HivelConfig.slideSlowdownTicks)
			slideVelocity = Math.max(HivelConfig.baseSlideVelocity, slideVelocity * HivelConfig.slideSlowdownMultiplier);
		wasJumping = jumping;
		lastOnGround = p.onGround;
		wasDashPressed = dashPressed;
		wasSlidePressed = slidePressed;
		grounded = newGrounded;
		if(curSlidePreservationTicks > 0 && !d.sliding)
		{
			curSlidePreservationTicks--;
			if(curSlidePreservationTicks == 0)
				slideVelocity = HivelConfig.baseSlideVelocity;
		}
		p.setSprinting(false);
		HivelCommon.applySize(p, d);
		sendState(d, false);
	}
	
	/** Сохранение горизонтальной скорости (drag) и пониженная гравитация. Применяется к результату ванильного движения. */
	static void preserveVelocity(EntityPlayerSP p, HivelData d)
	{
		if(d.ignoreSlowdown)
		{
			double s = Math.sqrt(p.motionX * p.motionX + p.motionZ * p.motionZ);
			if(s < d.maxNoSlowdown || s < HivelConfig.dragVelocitySoftcap)
				d.maxNoSlowdown = (float)s;
			if(s > 1e-6)
			{
				p.motionX = p.motionX / s * d.maxNoSlowdown * HivelConfig.drag;
				p.motionZ = p.motionZ / s * d.maxNoSlowdown * HivelConfig.drag;
			}
		}
		if(!p.onGround && !p.isInWater() && !p.isInLava() && !p.isOnLadder() && !d.isDashing() && !d.slamming)
			p.motionY += 0.08 * (1f - HivelConfig.gravity) * 0.98;
	}
	
	static void tryDash(EntityPlayerSP p, HivelData d)
	{
		if(!HivelCommon.canStand(p) || !d.consumeStamina(p))
			return;
		if(d.slamming)
			d.slamming = false;
		slamStored = false;
		double[] dir = inputDir(p);
		if(dir[0] * dir[0] + dir[1] * dir[1] < 0.9)
		{
			double yaw = Math.toRadians(p.rotationYaw);
			dir = new double[]{-Math.sin(yaw), Math.cos(yaw)};
		}
		dashX = dir[0];
		dashZ = dir[1];
		setVel(p, dashX, 0, dashZ);
		d.onDash();
		Net.CH.sendToServer(new DashMsg());
		if(d.sliding)
			setSliding(p, d, false, true);
		PlayerAnims.play(p, inForward >= 0 ? PlayerAnims.DASH_FORWARD : PlayerAnims.DASH_BACK, 5);
	}
	
	/** Направление ввода в мировых координатах (нормализованное, либо нулевое). */
	static double[] inputDir(EntityPlayerSP p)
	{
		double t = -Math.toRadians(p.rotationYaw), c = Math.cos(t), s = Math.sin(t);
		double x = inStrafe * c + inForward * s, z = inForward * c - inStrafe * s;
		double len = Math.sqrt(x * x + z * z);
		return len == 0 ? new double[]{0, 0} : new double[]{x / len, z / len};
	}
	
	static void setSliding(EntityPlayerSP p, HivelData d, boolean sliding, boolean last)
	{
		if(sliding == last)
			return;
		d.sliding = sliding;
		if(sliding && !last)
		{
			double[] dir = inputDir(p);
			if(dir[0] == 0 && dir[1] == 0)
			{
				double yaw = Math.toRadians(p.rotationYaw);
				dir = new double[]{-Math.sin(yaw), Math.cos(yaw)};
			}
			slideX = dir[0];
			slideZ = dir[1];
			PlayerAnims.play(p, PlayerAnims.START_SLIDE, 0);
		}
		else if(!sliding && last)
		{
			slideVelocity = Math.max(HivelConfig.baseSlideVelocity, slideVelocity * 0.8f);
			if(!d.wasDashing())
				PlayerAnims.play(p, PlayerAnims.STOP_SLIDE, 0);
		}
		if(!d.wasDashing())
			slideVelocity = Math.max(HivelConfig.baseSlideVelocity, Math.max((float)Math.sqrt(p.motionX * p.motionX + p.motionZ * p.motionZ), last ? 0f : slideVelocity));
		else
			slideVelocity = HivelConfig.baseSlideVelocity;
		slideTicks = 0;
		if(sliding)
			curSlidePreservationTicks = -1;
	}
	
	static void wallJump(EntityPlayerSP p, HivelData d, List<AxisAlignedBB> walls)
	{
		double vx = 0, vz = 0;
		Integer X = null, Z = null;
		for(AxisAlignedBB b : walls)
		{
			double cx = MathHelper.clamp(p.posX, b.minX, b.maxX), cz = MathHelper.clamp(p.posZ, b.minZ, b.maxZ);
			double dx = p.posX - cx, dz = p.posZ - cz, len = Math.sqrt(dx * dx + dz * dz);
			if(len > 0)
			{
				dx /= len;
				dz /= len;
			}
			double ax, az; //направление по главной оси
			if(Math.abs(dx) > Math.abs(dz))
			{
				ax = dx > 0 ? 1 : -1;
				az = 0;
			}
			else
			{
				ax = 0;
				az = dz > 0 ? 1 : -1;
			}
			if(X != null && az != 0 && Math.abs(X - cx) < 1f)
				continue;
			if(Z != null && ax != 0 && Math.abs(Z - cz) < 1f)
				continue;
			if(ax != 0)
				Z = (int)cz;
			else
				X = (int)cx;
			vx += ax;
			vz += az;
		}
		vx = MathHelper.clamp(vx, -1, 1);
		vz = MathHelper.clamp(vz, -1, 1);
		double len = Math.sqrt(vx * vx + vz * vz);
		if(len > 0)
		{
			vx /= len;
			vz /= len;
		}
		float leaperH = GokiStatsCompat.getHorizontalJumpMultiplier(p);
		setVel(p, vx * HivelConfig.wallJumpHorizontalVelocity * leaperH, jumpVelocity(p) * HivelConfig.wallJumpVerticalVelocityMultiplier,
				vz * HivelConfig.wallJumpHorizontalVelocity * leaperH);
		if(d.slamming && HivelConfig.slamStorage)
			slamStored = true;
		if(!p.isCreative())
			curWallJumps--;
		d.setIgnoreSlowdown(p, true);
		blockVanillaJump = 2;
	}
	
	//утилиты
	
	static boolean canJump()
	{
		return disableJumpTicks == 0 && (grounded || coyote < HivelConfig.coyoteThreshold);
	}
	
	static float jumpVelocity(EntityPlayerSP p)
	{
		float v = BASE_JUMP;
		PotionEffect pe = p.getActivePotionEffect(MobEffects.JUMP_BOOST);
		if(pe != null)
			v += 0.1f * (pe.getAmplifier() + 1);
		return (v + 0.1f * Math.max(HivelConfig.jumpBoost, 0)) * GokiStatsCompat.getVerticalJumpMultiplier(p);
	}
	
	static void setVel(EntityPlayerSP p, double x, double y, double z)
	{
		double swim = GokiStatsCompat.getSwimmingMultiplier(p);
		p.motionX = x * swim;
		p.motionY = y;
		p.motionZ = z * swim;
	}
	
	static float slipperiness(EntityPlayerSP p)
	{
		BlockPos pos = new BlockPos(MathHelper.floor(p.posX), MathHelper.floor(p.getEntityBoundingBox().minY - 1.0), MathHelper.floor(p.posZ));
		IBlockState st = p.world.getBlockState(pos);
		Block b = st.getBlock();
		return b.getSlipperiness(st, p.world, pos, p);
	}
	
	static boolean isUnSolid(World w, BlockPos pos)
	{
		return !w.isSideSolid(pos, EnumFacing.UP);
	}
	
	static boolean isGrounded(EntityPlayerSP p, float dist)
	{
		AxisAlignedBB bb = p.getEntityBoundingBox();
		return !p.world.getCollisionBoxes(p, new AxisAlignedBB(bb.minX + 0.05, bb.minY - dist, bb.minZ + 0.05, bb.maxX - 0.05, bb.minY, bb.maxZ - 0.05)).isEmpty();
	}
	
	static void reset()
	{
		grounded = lastOnGround = wasActive = wasSlamming = slamStored = strongSlam = wasJumping = wasDashPressed = wasSlidePressed = false;
		slamTicks = curSlamCooldown = slamJumpTimer = coyote = curSlidePreservationTicks = slideTicks = disableJumpTicks = blockVanillaJump = 0;
		curWallJumps = HivelConfig.wallJumps;
		slideVelocity = HivelConfig.baseSlideVelocity;
	}
	
	static void sendState(HivelData d, boolean force)
	{
		if(force || d.enabled != sentE || d.sliding != sentS || d.slamming != sentM)
		{
			Net.CH.sendToServer(new StateMsg(d.enabled, d.sliding, d.slamming));
			sentE = d.enabled;
			sentS = d.sliding;
			sentM = d.slamming;
		}
	}
}
