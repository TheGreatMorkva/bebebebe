package absolutelyaya.ultracraft.net;

import absolutelyaya.ultracraft.HivelCommon;
import absolutelyaya.ultracraft.HivelData;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Клиент -> сервер: режим включён / слайд / слэм. */
public class StateMsg implements IMessage
{
	boolean enabled, sliding, slamming;
	
	public StateMsg() {}
	
	public StateMsg(boolean enabled, boolean sliding, boolean slamming)
	{
		this.enabled = enabled;
		this.sliding = sliding;
		this.slamming = slamming;
	}
	
	@Override
	public void fromBytes(ByteBuf buf)
	{
		enabled = buf.readBoolean();
		sliding = buf.readBoolean();
		slamming = buf.readBoolean();
	}
	
	@Override
	public void toBytes(ByteBuf buf)
	{
		buf.writeBoolean(enabled);
		buf.writeBoolean(sliding);
		buf.writeBoolean(slamming);
	}
	
	public static class Handler implements IMessageHandler<StateMsg, IMessage>
	{
		@Override
		public IMessage onMessage(StateMsg m, MessageContext ctx)
		{
			EntityPlayerMP p = ctx.getServerHandler().player;
			p.getServerWorld().addScheduledTask(() -> {
				HivelData d = HivelData.of(p);
				d.enabled = m.enabled;
				d.sliding = m.sliding;
				d.slamming = m.slamming;
				HivelCommon.applySpeed(p, d);
				HivelCommon.applySize(p, d); //сразу, до обработки пакета позиции
			});
			return null;
		}
	}
}
