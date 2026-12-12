package absolutelyaya.ultracraft;

import net.minecraftforge.common.config.Configuration;

import java.io.File;

/** Настройки High Velocity Mode. Ключи и значения по умолчанию взяты из оригинального hivel.properties. */
public class HivelConfig
{
	public static int jumpBoost = 2;
	public static int iFrames = 2;
	public static int slamCooldown = 5;
	public static int slamJumpWindow = 4;
	public static int coyoteThreshold = 4;
	public static int slidePreservationTicks = 5;
	public static int slideSlowdownTicks = 20;
	public static int wallJumps = 3;
	public static int slamDisableJumpTicks = 8;
	public static int dashTicks = 4;
	public static boolean fallDamage = false;
	public static boolean drowning = false;
	public static boolean slamStorage = true;
	public static float speed = 1.4f;
	public static float gravity = 0.5f;
	public static float drag = 1.0f;
	public static float dragVelocitySoftcap = 0.4f;
	public static float slamDamageMargin = 0.25f;
	public static float strongSlamImpactMargin = 3.0f;
	public static float strongSlamImpactVelocity = 1.0f;
	public static float slamVelocity = 2.0f;
	public static float baseSlideVelocity = 0.4f;
	public static float dashVelocity = 1.0f;
	public static float dashSlipAndSlideThreshold = 0.6f;
	public static float dashSlipAndSlideReduction = 0.5f;
	public static float dashAirStopVelocityMultiplier = 0.3f;
	public static float slideJumpSpeedBonus = 0.025f;
	public static float slideSpeedSoftCap = 0.99f;
	public static float slideSlowdownMultiplier = 0.95f;
	public static float slamJumpVelocityMultiplier = 1.5f;
	public static float slamDiveVelocity = 1.5f;
	public static float slamStoreJumpVelocityMultiplier = 4.5f;
	public static float slamStoreDiveVelocity = 2.5f;
	public static float slamTickVelocityBonus = 0.05f;
	public static float slamSlideVelocity = 0.66f;
	public static float slamStoreSlideVelocity = 1.0f;
	public static float skimUpwardsVelocityMultiplier = 0.75f;
	public static float wallSlideVelocity = 0.2f;
	public static float wallJumpHorizontalVelocity = 0.25f;
	public static float wallJumpVerticalVelocityMultiplier = 0.8f;
	public static float groundCheckDistance = 0.1f;
	public static float dashGroundStopVelocityMultiplier = 0.05f;
	public static float slideStartGroundTolerance = 0.4f;
	public static float slamDiveVerticalVelocityMultiplier = 0.6f;
	public static float dashJumpVerticalVelocityMultiplier = 0.5f;
	public static float slideJumpVerticalVelocityMultiplier = 0.55f;
	public static float offGroundSpeed = 0.035f;
	public static float staminaRegen = 1.5f;
	
	public static void load(File file)
	{
		Configuration c = new Configuration(file);
		String g = "hivel";
		jumpBoost = c.getInt("jumpBoost", g, 2, -1000, 1000, "");
		iFrames = c.getInt("iFrames", g, 2, -1000, 1000, "");
		slamCooldown = c.getInt("slamCooldown", g, 5, -1000, 1000, "");
		slamJumpWindow = c.getInt("slamJumpWindow", g, 4, -1000, 1000, "");
		coyoteThreshold = c.getInt("coyoteThreshold", g, 4, -1000, 1000, "");
		slidePreservationTicks = c.getInt("slidePreservationTicks", g, 5, -1000, 1000, "");
		slideSlowdownTicks = c.getInt("slideSlowdownTicks", g, 20, -1000, 1000, "");
		wallJumps = c.getInt("wallJumps", g, 3, -1000, 1000, "");
		slamDisableJumpTicks = c.getInt("slamDisableJumpTicks", g, 8, -1000, 1000, "");
		dashTicks = c.getInt("dashTicks", g, 4, -1000, 1000, "");
		fallDamage = c.getBoolean("fallDamage", g, false, "");
		drowning = c.getBoolean("drowning", g, false, "");
		slamStorage = c.getBoolean("slamStorage", g, true, "");
		speed = c.getFloat("speed", g, 1.4f, -1000f, 1000f, "");
		gravity = c.getFloat("gravity", g, 0.5f, -1000f, 1000f, "");
		drag = c.getFloat("drag", g, 1.0f, -1000f, 1000f, "");
		dragVelocitySoftcap = c.getFloat("dragVelocitySoftcap", g, 0.4f, -1000f, 1000f, "");
		slamDamageMargin = c.getFloat("slamDamageMargin", g, 0.25f, -1000f, 1000f, "");
		strongSlamImpactMargin = c.getFloat("strongSlamImpactMargin", g, 3.0f, -1000f, 1000f, "");
		strongSlamImpactVelocity = c.getFloat("strongSlamImpactVelocity", g, 1.0f, -1000f, 1000f, "");
		slamVelocity = c.getFloat("slamVelocity", g, 2.0f, -1000f, 1000f, "");
		baseSlideVelocity = c.getFloat("baseSlideVelocity", g, 0.4f, -1000f, 1000f, "");
		dashVelocity = c.getFloat("dashVelocity", g, 1.0f, -1000f, 1000f, "");
		dashSlipAndSlideThreshold = c.getFloat("dashSlipAndSlideThreshold", g, 0.6f, -1000f, 1000f, "");
		dashSlipAndSlideReduction = c.getFloat("dashSlipAndSlideReduction", g, 0.5f, -1000f, 1000f, "");
		dashAirStopVelocityMultiplier = c.getFloat("dashAirStopVelocityMultiplier", g, 0.3f, -1000f, 1000f, "");
		slideJumpSpeedBonus = c.getFloat("slideJumpSpeedBonus", g, 0.025f, -1000f, 1000f, "");
		slideSpeedSoftCap = c.getFloat("slideSpeedSoftCap", g, 0.99f, -1000f, 1000f, "");
		slideSlowdownMultiplier = c.getFloat("slideSlowdownMultiplier", g, 0.95f, -1000f, 1000f, "");
		slamJumpVelocityMultiplier = c.getFloat("slamJumpVelocityMultiplier", g, 1.5f, -1000f, 1000f, "");
		slamDiveVelocity = c.getFloat("slamDiveVelocity", g, 1.5f, -1000f, 1000f, "");
		slamStoreJumpVelocityMultiplier = c.getFloat("slamStoreJumpVelocityMultiplier", g, 4.5f, -1000f, 1000f, "");
		slamStoreDiveVelocity = c.getFloat("slamStoreDiveVelocity", g, 2.5f, -1000f, 1000f, "");
		slamTickVelocityBonus = c.getFloat("slamTickVelocityBonus", g, 0.05f, -1000f, 1000f, "");
		slamSlideVelocity = c.getFloat("slamSlideVelocity", g, 0.66f, -1000f, 1000f, "");
		slamStoreSlideVelocity = c.getFloat("slamStoreSlideVelocity", g, 1.0f, -1000f, 1000f, "");
		skimUpwardsVelocityMultiplier = c.getFloat("skimUpwardsVelocityMultiplier", g, 0.75f, -1000f, 1000f, "");
		wallSlideVelocity = c.getFloat("wallSlideVelocity", g, 0.2f, -1000f, 1000f, "");
		wallJumpHorizontalVelocity = c.getFloat("wallJumpHorizontalVelocity", g, 0.25f, -1000f, 1000f, "");
		wallJumpVerticalVelocityMultiplier = c.getFloat("wallJumpVerticalVelocityMultiplier", g, 0.8f, -1000f, 1000f, "");
		groundCheckDistance = c.getFloat("groundCheckDistance", g, 0.1f, -1000f, 1000f, "");
		dashGroundStopVelocityMultiplier = c.getFloat("dashGroundStopVelocityMultiplier", g, 0.05f, -1000f, 1000f, "");
		slideStartGroundTolerance = c.getFloat("slideStartGroundTolerance", g, 0.4f, -1000f, 1000f, "");
		slamDiveVerticalVelocityMultiplier = c.getFloat("slamDiveVerticalVelocityMultiplier", g, 0.6f, -1000f, 1000f, "");
		dashJumpVerticalVelocityMultiplier = c.getFloat("dashJumpVerticalVelocityMultiplier", g, 0.5f, -1000f, 1000f, "");
		slideJumpVerticalVelocityMultiplier = c.getFloat("slideJumpVerticalVelocityMultiplier", g, 0.55f, -1000f, 1000f, "");
		offGroundSpeed = c.getFloat("offGroundSpeed", g, 0.035f, -1000f, 1000f, "");
		staminaRegen = c.getFloat("staminaRegen", g, 1.5f, -1000f, 1000f, "");
		if(c.hasChanged())
			c.save();
	}
}
