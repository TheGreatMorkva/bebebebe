package absolutelyaya.ultracraft.net;

import absolutelyaya.ultracraft.client.weapon.BeamRenderer;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Сервер -> клиент: визуальный луч выстрела. */
public class BeamMsg implements IMessage
{
	double fx, fy, fz, tx, ty, tz;
	byte type;
	
	public BeamMsg() {}
	
	public BeamMsg(Vec3d from, Vec3d to, byte type)
	{
		fx = from.x;
		fy = from.y;
		fz = from.z;
		tx = to.x;
		ty = to.y;
		tz = to.z;
		this.type = type;
	}
	
	@Override
	public void fromBytes(ByteBuf b)
	{
		fx = b.readDouble();
		fy = b.readDouble();
		fz = b.readDouble();
		tx = b.readDouble();
		ty = b.readDouble();
		tz = b.readDouble();
		type = b.readByte();
	}
	
	@Override
	public void toBytes(ByteBuf b)
	{
		b.writeDouble(fx);
		b.writeDouble(fy);
		b.writeDouble(fz);
		b.writeDouble(tx);
		b.writeDouble(ty);
		b.writeDouble(tz);
		b.writeByte(type);
	}
	
	public static class Handler implements IMessageHandler<BeamMsg, IMessage>
	{
		@Override
		public IMessage onMessage(BeamMsg m, MessageContext ctx)
		{
			Minecraft.getMinecraft().addScheduledTask(() -> BeamRenderer.add(new Vec3d(m.fx, m.fy, m.fz), new Vec3d(m.tx, m.ty, m.tz), m.type));
			return null;
		}
	}
}
