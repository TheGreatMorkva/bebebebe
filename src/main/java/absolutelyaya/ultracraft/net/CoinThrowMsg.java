package absolutelyaya.ultracraft.net;

import absolutelyaya.ultracraft.weapon.ItemRevolver;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Клиент -> сервер: бросок монеты со скоростью игрока (сервер её не знает). */
public class CoinThrowMsg implements IMessage
{
	float vx, vy, vz;
	
	public CoinThrowMsg() {}
	
	public CoinThrowMsg(double vx, double vy, double vz)
	{
		this.vx = (float)vx;
		this.vy = (float)vy;
		this.vz = (float)vz;
	}
	
	@Override
	public void fromBytes(ByteBuf b)
	{
		vx = b.readFloat();
		vy = b.readFloat();
		vz = b.readFloat();
	}
	
	@Override
	public void toBytes(ByteBuf b)
	{
		b.writeFloat(vx);
		b.writeFloat(vy);
		b.writeFloat(vz);
	}
	
	public static class Handler implements IMessageHandler<CoinThrowMsg, IMessage>
	{
		@Override
		public IMessage onMessage(CoinThrowMsg m, MessageContext ctx)
		{
			EntityPlayerMP p = ctx.getServerHandler().player;
			p.getServerWorld().addScheduledTask(() -> ItemRevolver.tossCoin(p, m.vx, m.vy, m.vz));
			return null;
		}
	}
}
