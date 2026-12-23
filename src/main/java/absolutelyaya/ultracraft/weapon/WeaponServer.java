package absolutelyaya.ultracraft.weapon;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Серверные тики оружия. */
public class WeaponServer
{
	@SubscribeEvent
	public void onPlayerTick(TickEvent.PlayerTickEvent e)
	{
		if(e.phase != TickEvent.Phase.END || e.player.world.isRemote || !(e.player instanceof EntityPlayerMP))
			return;
		EntityPlayerMP p = (EntityPlayerMP)e.player;
		ItemStack st = p.getHeldItemMainhand();
		ItemRevolver held = st.getItem() instanceof ItemRevolver ? (ItemRevolver)st.getItem() : null;
		WeaponData d = WeaponData.of(p);
		d.checkSwap(p);
		if(d.charging && (held == null || !p.isHandActive()))
			d.charging = false;
		d.tickServer(p, held);
	}
	
	@SubscribeEvent
	public void onServerTick(TickEvent.ServerTickEvent e)
	{
		if(e.phase == TickEvent.Phase.END)
			Hitscan.tickSchedule();
	}
	
	@SubscribeEvent
	public void onLogout(PlayerEvent.PlayerLoggedOutEvent e)
	{
		WeaponData.remove(e.player.getUniqueID());
	}
}
