package absolutelyaya.ultracraft.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Клиент -> сервер: игрок запустил анимацию (id из PlayerAnims); сервер рассылает её остальным игрокам поблизости. */
public class AnimMsg implements IMessage
{
	int id, fade;
	
	public AnimMsg() {}
	
	public AnimMsg(int id, int fade)
	{
		this.id = id;
		this.fade = fade;
	}
	
	@Override
	public void fromBytes(ByteBuf b)
	{
		id = b.readInt();
		fade = b.readInt();
	}
	
	@Override
	public void toBytes(ByteBuf b)
	{
		b.writeInt(id);
		b.writeInt(fade);
	}
	
	public static class Handler implements IMessageHandler<AnimMsg, IMessage>
	{
		@Override
		public IMessage onMessage(AnimMsg m, MessageContext ctx)
		{
			EntityPlayerMP p = ctx.getServerHandler().player;
			p.getServerWorld().addScheduledTask(() -> Net.CH.sendToAllAround(new AnimPlayMsg(p.getEntityId(), m.id, m.fade),
					new NetworkRegistry.TargetPoint(p.world.provider.getDimension(), p.posX, p.posY, p.posZ, 128)));
			return null;
		}
	}
}
