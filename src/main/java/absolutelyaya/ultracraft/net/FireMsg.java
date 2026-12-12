package absolutelyaya.ultracraft.net;

import absolutelyaya.ultracraft.weapon.ItemRevolver;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Клиент -> сервер: основной выстрел револьвера. */
public class FireMsg implements IMessage
{
	@Override
	public void fromBytes(ByteBuf buf) {}
	
	@Override
	public void toBytes(ByteBuf buf) {}
	
	public static class Handler implements IMessageHandler<FireMsg, IMessage>
	{
		@Override
		public IMessage onMessage(FireMsg m, MessageContext ctx)
		{
			EntityPlayerMP p = ctx.getServerHandler().player;
			p.getServerWorld().addScheduledTask(() -> {
				if(p.getHeldItemMainhand().getItem() instanceof ItemRevolver)
					((ItemRevolver)p.getHeldItemMainhand().getItem()).firePrimary(p);
			});
			return null;
		}
	}
}
