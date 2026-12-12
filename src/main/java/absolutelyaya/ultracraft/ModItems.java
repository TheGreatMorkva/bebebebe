package absolutelyaya.ultracraft;

import absolutelyaya.ultracraft.weapon.ItemRevolver;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = Ultracraft.MODID)
public class ModItems
{
	public static final ItemRevolver PIERCER = new ItemRevolver("pierce_revolver", ItemRevolver.Kind.PIERCER, false);
	public static final ItemRevolver MARKSMAN = new ItemRevolver("marksman_revolver", ItemRevolver.Kind.MARKSMAN, false);
	public static final ItemRevolver SHARPSHOOTER = new ItemRevolver("sharpshooter_revolver", ItemRevolver.Kind.SHARPSHOOTER, false);
	public static final ItemRevolver ALT_PIERCER = new ItemRevolver("alternate_piercer", ItemRevolver.Kind.PIERCER, true);
	public static final ItemRevolver ALT_MARKSMAN = new ItemRevolver("alternate_marksman", ItemRevolver.Kind.MARKSMAN, true);
	public static final ItemRevolver ALT_SHARPSHOOTER = new ItemRevolver("alternate_sharpshooter", ItemRevolver.Kind.SHARPSHOOTER, true);
	/** Порядок переключения вариантов (клавиша R). */
	public static final ItemRevolver[] REVOLVERS = {PIERCER, MARKSMAN, SHARPSHOOTER, ALT_PIERCER, ALT_MARKSMAN, ALT_SHARPSHOOTER};
	public static final Item COIN = new Item();
	
	public static final CreativeTabs TAB = new CreativeTabs("ultracraft")
	{
		@Override
		public ItemStack getTabIconItem()
		{
			return new ItemStack(PIERCER);
		}
	};
	
	static
	{
		COIN.setRegistryName(Ultracraft.MODID, "coin");
		COIN.setUnlocalizedName(Ultracraft.MODID + ".coin");
		COIN.setCreativeTab(TAB);
		for(ItemRevolver r : REVOLVERS)
			r.setCreativeTab(TAB);
	}
	
	@SubscribeEvent
	public static void register(RegistryEvent.Register<Item> e)
	{
		e.getRegistry().registerAll(REVOLVERS);
		e.getRegistry().register(COIN);
	}
}
