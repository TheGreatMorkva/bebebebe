package absolutelyaya.ultracraft.net;

import absolutelyaya.ultracraft.arm.Feedbacker;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Клиент -> сервер: удар рукой Feedbacker (id цели под прицелом или -1, скорость игрока). */
public class PunchMsg implements IMessage
{
	int target;
	float vx, vy, vz;
	
	public PunchMsg() {}
	
	public PunchMsg(int target, double vx, double vy, double vz)
	{
		this.target = target;
		this.vx = (float)vx;
		this.vy = (float)vy;
		this.vz = (float)vz;
	}
	
	@Override
	public void fromBytes(ByteBuf b)
	{
		target = b.readInt();
		vx = b.readFloat();
		vy = b.readFloat();
		vz = b.readFloat();
	}
	
	@Override
	public void toBytes(ByteBuf b)
	{
		b.writeInt(target);
		b.writeFloat(vx);
		b.writeFloat(vy);
		b.writeFloat(vz);
	}
	
	public static class Handler implements IMessageHandler<PunchMsg, IMessage>
	{
		@Override
		public IMessage onMessage(PunchMsg m, MessageContext ctx)
		{
			EntityPlayerMP p = ctx.getServerHandler().player;
			p.getServerWorld().addScheduledTask(() -> Feedbacker.punch(p, m.target, m.vx, m.vy, m.vz));
			return null;
		}
	}
}
