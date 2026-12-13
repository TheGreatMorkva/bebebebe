package absolutelyaya.ultracraft.client;

import absolutelyaya.ultracraft.HivelData;
import absolutelyaya.ultracraft.weapon.IWeapon;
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
		if(!(e.getEntityPlayer() instanceof EntityPlayerSP))
			return;
		EntityPlayerSP p = (EntityPlayerSP)e.getEntityPlayer();
		ClientMovement.onInput(p, e.getMovementInput());
		//ванильное замедление при использовании предмета (x0.2) применяется уже после этого события,
		//поэтому для оружия мода заранее умножаем ввод на 5 - итоговая скорость остаётся нормальной
		if(p.isHandActive() && !p.isRiding() && p.getActiveItemStack().getItem() instanceof IWeapon)
		{
			e.getMovementInput().moveStrafe *= 5f;
			e.getMovementInput().moveForward *= 5f;
		}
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
			{
				if(d.sliding || d.slamming)
					absolutelyaya.ultracraft.client.anim.PlayerAnims.stop(mc.player, 6);
				d.sliding = d.slamming = false;
			}
			ClientMovement.sendState(d, true);
			mc.player.sendStatusMessage(new TextComponentTranslation(d.enabled ? "message.ultracraft.hivel_on" : "message.ultracraft.hivel_off"), true);
		}
	}
}
