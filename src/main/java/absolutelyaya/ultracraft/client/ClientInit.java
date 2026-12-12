package absolutelyaya.ultracraft.client;

import absolutelyaya.ultracraft.client.gui.UltraHud;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;

import java.io.File;

public class ClientInit
{
	public static final String CAT = "key.categories.ultracraft";
	public static KeyBinding TOGGLE, DASH, SLIDE;
	
	public static void init(File configDir)
	{
		ClientConfig.load(configDir);
		TOGGLE = new KeyBinding("key.ultracraft.hivel_toggle", Keyboard.KEY_V, CAT);
		DASH = new KeyBinding("key.ultracraft.dash", Keyboard.KEY_LSHIFT, CAT);
		SLIDE = new KeyBinding("key.ultracraft.slide", Keyboard.KEY_LCONTROL, CAT);
		ClientRegistry.registerKeyBinding(TOGGLE);
		ClientRegistry.registerKeyBinding(DASH);
		ClientRegistry.registerKeyBinding(SLIDE);
		MinecraftForge.EVENT_BUS.register(new ClientEvents());
		MinecraftForge.EVENT_BUS.register(new UltraHud());
	}
}
