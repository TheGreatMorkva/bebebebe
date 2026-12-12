package absolutelyaya.ultracraft.client;

import net.minecraftforge.common.config.Configuration;

import java.io.File;

/** Клиентские настройки интерфейса (ultracraft-client.cfg). */
public class ClientConfig
{
	public enum Visibility { ALWAYS, LIMITED, NEVER }
	
	public static Visibility hudVisibility = Visibility.ALWAYS;
	public static boolean hudCrosshair = true, hudFixed = false, switchSides = false;
	public static float hudScale = 1.25f;
	
	public static void load(File dir)
	{
		Configuration c = new Configuration(new File(dir, "ultracraft-client.cfg"));
		String g = "hud";
		String v = c.getString("visibility", g, "ALWAYS", "ALWAYS, LIMITED (только в High Velocity Mode) или NEVER", new String[]{"ALWAYS", "LIMITED", "NEVER"});
		try
		{
			hudVisibility = Visibility.valueOf(v);
		}
		catch(IllegalArgumentException ignored) {}
		hudCrosshair = c.getBoolean("crosshairBars", g, true, "Полоски здоровья и стамины вокруг прицела");
		hudFixed = c.getBoolean("fixed", g, false, "Не смещать панель при повороте камеры");
		switchSides = c.getBoolean("switchSides", g, false, "Панель справа вместо левой стороны");
		hudScale = c.getFloat("scale", g, 1.25f, 0.5f, 4f, "Масштаб панели (в пикселях GUI на пиксель текстуры)");
		if(c.hasChanged())
			c.save();
	}
}
