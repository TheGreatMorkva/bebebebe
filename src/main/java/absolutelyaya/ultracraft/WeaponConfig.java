package absolutelyaya.ultracraft;

import net.minecraftforge.common.config.Configuration;

import java.io.File;

/** Серверные настройки оружия и руки (значения по умолчанию как в ServerConfig оригинала). */
public class WeaponConfig
{
	public static float feedbackerDamage = 1f, feedbackerRange = 5f, parryRange = 3f, coinPunchRange = 4f, revolverDamage = 1f;
	public static boolean parryChaining = false;
	public static int coinSplitWindow = 10;
	public static float coinTargetRange = 96f;
	
	public static void load(File dir)
	{
		Configuration c = new Configuration(new File(dir, "ultracraft-weapons.cfg"));
		String g = "weapons";
		feedbackerDamage = c.getFloat("FeedbackerDamage", g, 1f, 0f, 1000f, "Урон удара Feedbacker");
		feedbackerRange = c.getFloat("FeedbackerRange", g, 5f, 1f, 16f, "Дальность удара Feedbacker в блоках");
		parryRange = c.getFloat("ParryRange", g, 3f, 0f, 64f, "Дальность парирования");
		coinPunchRange = c.getFloat("CoinPunchRange", g, 4f, 0f, 64f, "Дальность удара по монете");
		revolverDamage = c.getFloat("RevolverDamage", g, 1f, 0f, 1000f, "Множитель урона револьверов");
		parryChaining = c.getBoolean("ParryChaining", g, false, "Можно ли парировать уже парированные снаряды");
		coinSplitWindow = c.getInt("CoinSplitWindow", g, 10, 1, 40, "Окно разделения выстрела в тиках вокруг верхней точки полёта монеты (в оригинале около 3)");
		coinTargetRange = c.getFloat("CoinTargetRange", g, 96f, 1f, 128f, "Радиус поиска целей для рикошета от монеты (в оригинале 32); удар по монете ищет в половине этого радиуса");
		if(c.hasChanged())
			c.save();
	}
}
