package absolutelyaya.ultracraft.client;

import absolutelyaya.ultracraft.HivelData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;

public class ClientEvents
{
	@SubscribeEvent
	public void onInput(InputUpdateEvent e)
	{
		if(e.getEntityPlayer() instanceof EntityPlayerSP)
			ClientMovement.onInput((EntityPlayerSP)e.getEntityPlayer(), e.getMovementInput());
	}
	
	@SubscribeEvent
	public void onPlayerTick(TickEvent.PlayerTickEvent e)
	{
		if(e.phase != TickEvent.Phase.END || e.side != Side.CLIENT || e.player != Minecraft.getMinecraft().player)
			return;
		ClientMovement.tick((EntityPlayerSP)e.player);
	}
	
	@SubscribeEvent
	public void onClientTick(TickEvent.ClientTickEvent e)
	{
		Minecraft mc = Minecraft.getMinecraft();
		if(e.phase != TickEvent.Phase.END)
			return;
		if(mc.player == null)
		{
			while(ClientInit.TOGGLE.isPressed()); //сброс накопленных нажатий
			return;
		}
		while(ClientInit.TOGGLE.isPressed())
		{
			HivelData d = HivelData.of(mc.player);
			d.enabled = !d.enabled;
			if(!d.enabled)
				d.sliding = d.slamming = false;
			ClientMovement.sendState(d, true);
			mc.player.sendStatusMessage(new TextComponentTranslation(d.enabled ? "message.ultracraft.hivel_on" : "message.ultracraft.hivel_off"), true);
		}
	}
}
