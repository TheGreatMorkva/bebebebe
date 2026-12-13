package absolutelyaya.ultracraft.net;

import absolutelyaya.ultracraft.client.anim.PlayerAnims;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Сервер -> клиент: проиграть анимацию на другом игроке (свою анимацию клиент уже проиграл локально). */
public class AnimPlayMsg implements IMessage
{
	int entityId, id, fade;
	
	public AnimPlayMsg() {}
	
	public AnimPlayMsg(int entityId, int id, int fade)
	{
		this.entityId = entityId;
		this.id = id;
		this.fade = fade;
	}
	
	@Override
	public void fromBytes(ByteBuf b)
	{
		entityId = b.readInt();
		id = b.readInt();
		fade = b.readInt();
	}
	
	@Override
	public void toBytes(ByteBuf b)
	{
		b.writeInt(entityId);
		b.writeInt(id);
		b.writeInt(fade);
	}
	
	public static class Handler implements IMessageHandler<AnimPlayMsg, IMessage>
	{
		@Override
		public IMessage onMessage(AnimPlayMsg m, MessageContext ctx)
		{
			Minecraft mc = Minecraft.getMinecraft();
			mc.addScheduledTask(() -> {
				if(mc.world == null)
					return;
				Entity e = mc.world.getEntityByID(m.entityId);
				if(e instanceof EntityPlayer && e != mc.player)
					PlayerAnims.playLocal((EntityPlayer)e, m.id, m.fade);
			});
			return null;
		}
	}
}
