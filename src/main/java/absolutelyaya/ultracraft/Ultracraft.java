package absolutelyaya.ultracraft;

import absolutelyaya.ultracraft.client.ClientInit;
import absolutelyaya.ultracraft.net.Net;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

@Mod(modid = Ultracraft.MODID, name = "Ultracraft", version = "0.1.0", acceptedMinecraftVersions = "[1.12.2]")
public class Ultracraft
{
	public static final String MODID = "ultracraft";
	
	@Mod.EventHandler
	public void preInit(FMLPreInitializationEvent e)
	{
		HivelConfig.load(e.getSuggestedConfigurationFile());
		Net.init();
		MinecraftForge.EVENT_BUS.register(new HivelEvents());
		if(e.getSide().isClient())
			ClientInit.init(e.getModConfigurationDirectory());
	}
}
