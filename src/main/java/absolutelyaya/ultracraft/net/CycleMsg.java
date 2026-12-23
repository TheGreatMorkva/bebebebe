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

import java.util.ArrayList;
import java.util.List;

/** Клиент -> сервер: переключить вариант револьвера в руке (в пределах обычных или альтернативных). Состояние (монеты, заряды) хранится у игрока и не теряется. */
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
				ItemRevolver cur = (ItemRevolver)p.getHeldItemMainhand().getItem();
				//обычные и альтернативные револьверы - два разных оружия: переключаемся только внутри своей группы
				List<ItemRevolver> group = new ArrayList<>();
				for(ItemRevolver r : ModItems.REVOLVERS)
					if(r.alt == cur.alt)
						group.add(r);
				ItemRevolver next = group.get((Math.max(0, group.indexOf(cur)) + 1) % group.size());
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
