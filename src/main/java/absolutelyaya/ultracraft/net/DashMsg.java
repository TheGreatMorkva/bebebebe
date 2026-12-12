package absolutelyaya.ultracraft.net;

import absolutelyaya.ultracraft.HivelConfig;
import absolutelyaya.ultracraft.HivelData;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Клиент -> сервер: рывок (неуязвимость на время рывка, звук). */
public class DashMsg implements IMessage
{
	@Override
	public void fromBytes(ByteBuf buf) {}
	
	@Override
	public void toBytes(ByteBuf buf) {}
	
	public static class Handler implements IMessageHandler<DashMsg, IMessage>
	{
		@Override
		public IMessage onMessage(DashMsg m, MessageContext ctx)
		{
			EntityPlayerMP p = ctx.getServerHandler().player;
			p.getServerWorld().addScheduledTask(() -> {
				HivelData d = HivelData.of(p);
				if(!d.enabled)
					return;
				d.onDash();
				d.dashingTicks = HivelConfig.dashTicks + 1; //запас на задержку
				p.world.playSound(null, p.posX, p.posY, p.posZ, SoundEvents.ENTITY_BAT_TAKEOFF, SoundCategory.PLAYERS, 0.75f, 1.6f);
			});
			return null;
		}
	}
}
