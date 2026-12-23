package absolutelyaya.ultracraft.client;

import absolutelyaya.ultracraft.ModItems;
import absolutelyaya.ultracraft.client.gui.UltraHud;
import absolutelyaya.ultracraft.client.weapon.ArmClient;
import absolutelyaya.ultracraft.client.weapon.BeamRenderer;
import absolutelyaya.ultracraft.client.weapon.RevolverRenderer;
import absolutelyaya.ultracraft.client.weapon.WeaponClient;
import absolutelyaya.ultracraft.client.weapon.WeaponHand;
import absolutelyaya.ultracraft.client.anim.PlayerAnims;
import absolutelyaya.ultracraft.weapon.EntityThrownCoin;
import absolutelyaya.ultracraft.weapon.ItemRevolver;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;

import java.io.File;

public class ClientInit
{
	public static final String CAT = "key.categories.ultracraft";
	public static KeyBinding TOGGLE, DASH, SLIDE, PUNCH, CYCLE;
	
	/** После postInit ресурсы перезагружаются, поэтому слушатель переводов добавляется здесь (после LanguageManager). */
	public static void postInit()
	{
		((net.minecraft.client.resources.IReloadableResourceManager)Minecraft.getMinecraft().getResourceManager()).registerReloadListener(new LangFix());
	}
	
	public static void init(File configDir)
	{
		ClientConfig.load(configDir);
		TOGGLE = new KeyBinding("key.ultracraft.hivel_toggle", Keyboard.KEY_V, CAT);
		DASH = new KeyBinding("key.ultracraft.dash", Keyboard.KEY_LSHIFT, CAT);
		SLIDE = new KeyBinding("key.ultracraft.slide", Keyboard.KEY_LCONTROL, CAT);
		PUNCH = new KeyBinding("key.ultracraft.punch", Keyboard.KEY_F, CAT);
		CYCLE = new KeyBinding("key.ultracraft.weapon_cycle", Keyboard.KEY_R, CAT);
		ClientRegistry.registerKeyBinding(PUNCH);
		ClientRegistry.registerKeyBinding(CYCLE);
		ClientRegistry.registerKeyBinding(TOGGLE);
		ClientRegistry.registerKeyBinding(DASH);
		ClientRegistry.registerKeyBinding(SLIDE);
		MinecraftForge.EVENT_BUS.register(new ClientEvents());
		MinecraftForge.EVENT_BUS.register(new UltraHud());
		MinecraftForge.EVENT_BUS.register(new WeaponClient());
		MinecraftForge.EVENT_BUS.register(new ArmClient());
		MinecraftForge.EVENT_BUS.register(new WeaponHand());
		MinecraftForge.EVENT_BUS.register(new PlayerAnims());
		MinecraftForge.EVENT_BUS.register(new BeamRenderer());
		MinecraftForge.EVENT_BUS.register(new ClientInit());
		RevolverRenderer renderer = new RevolverRenderer();
		for(ItemRevolver r : ModItems.REVOLVERS)
			r.setTileEntityItemStackRenderer(renderer);
		RenderingRegistry.registerEntityRenderingHandler(EntityThrownCoin.class,
				m -> new RenderSnowball<EntityThrownCoin>(m, ModItems.COIN, Minecraft.getMinecraft().getRenderItem()));
	}
	
	@SubscribeEvent
	public void registerModels(ModelRegistryEvent e)
	{
		for(Item i : ModItems.REVOLVERS)
			ModelLoader.setCustomModelResourceLocation(i, 0, new ModelResourceLocation(i.getRegistryName(), "inventory"));
		ModelLoader.setCustomModelResourceLocation(ModItems.COIN, 0, new ModelResourceLocation(ModItems.COIN.getRegistryName(), "inventory"));
	}
}
