package absolutelyaya.ultracraft;

import absolutelyaya.ultracraft.client.ClientInit;
import absolutelyaya.ultracraft.compat.GokiStatsCompat;
import absolutelyaya.ultracraft.net.Net;
import absolutelyaya.ultracraft.weapon.EntityThrownCoin;
import absolutelyaya.ultracraft.weapon.WeaponServer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import software.bernie.geckolib3.GeckoLib;

@Mod(modid = Ultracraft.MODID, name = "Ultracraft", version = "0.3.0", acceptedMinecraftVersions = "[1.12.2]", dependencies = "required-after:geckolib3")
public class Ultracraft
{
	public static final String MODID = "ultracraft";
	
	@Mod.Instance(MODID)
	public static Ultracraft instance;
	
	@Mod.EventHandler
	public void preInit(FMLPreInitializationEvent e)
	{
		GeckoLib.initialize();
		HivelConfig.load(e.getSuggestedConfigurationFile());
		WeaponConfig.load(e.getModConfigurationDirectory());
		Net.init();
		EntityRegistry.registerModEntity(new ResourceLocation(MODID, "thrown_coin"), EntityThrownCoin.class, "thrown_coin", 0, instance, 64, 1, true);
		MinecraftForge.EVENT_BUS.register(new HivelEvents());
		MinecraftForge.EVENT_BUS.register(new GokiStatsCompat());
		MinecraftForge.EVENT_BUS.register(new WeaponServer());
		if(e.getSide().isClient())
			ClientInit.init(e.getModConfigurationDirectory());
	}
	
	@Mod.EventHandler
	public void postInit(FMLPostInitializationEvent e)
	{
		if(e.getSide().isClient())
			ClientInit.postInit();
	}
}
