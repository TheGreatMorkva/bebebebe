package absolutelyaya.ultracraft.net;

import absolutelyaya.ultracraft.ModItems;
import absolutelyaya.ultracraft.weapon.ItemRevolver;
import absolutelyaya.ultracraft.weapon.WeaponData;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Клиент -> сервер: переключить вариант револьвера в руке. Состояние (монеты, заряды) хранится у игрока и не теряется. */
public class CycleMsg implements IMessage
{
	@Override
	public void fromBytes(ByteBuf buf) {}
	
	@Override
	public void toBytes(ByteBuf buf) {}
	
	public static class Handler implements IMessageHandler<CycleMsg, IMessage>
	{
		@Override
		public IMessage onMessage(CycleMsg m, MessageContext ctx)
		{
			EntityPlayerMP p = ctx.getServerHandler().player;
			p.getServerWorld().addScheduledTask(() -> {
				if(!(p.getHeldItemMainhand().getItem() instanceof ItemRevolver))
					return;
				ItemRevolver[] all = ModItems.REVOLVERS;
				int i = 0;
				for(int j = 0; j < all.length; j++)
					if(all[j] == p.getHeldItemMainhand().getItem())
						i = j;
				ItemRevolver next = all[(i + 1) % all.length];
				p.stopActiveHand();
				p.inventory.setInventorySlotContents(p.inventory.currentItem, new ItemStack(next));
				WeaponData d = WeaponData.of(p);
				d.charging = false;
				d.setPrimaryCooldown(4);
			});
			return null;
		}
	}
}
