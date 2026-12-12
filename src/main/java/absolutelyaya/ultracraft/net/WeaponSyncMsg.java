package absolutelyaya.ultracraft.net;

import absolutelyaya.ultracraft.client.weapon.RevolverAnim;
import absolutelyaya.ultracraft.weapon.WeaponData;
import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Сервер -> клиент: состояние оружия игрока (монеты, заряды, курок, откат). */
public class WeaponSyncMsg implements IMessage
{
	int coins, charges, hammer, cd, cdMax;
	boolean charging;
	
	public WeaponSyncMsg() {}
	
	public WeaponSyncMsg(int coins, int charges, int hammer, int cd, int cdMax, boolean charging)
	{
		this.coins = coins;
		this.charges = charges;
		this.hammer = hammer;
		this.cd = cd;
		this.cdMax = cdMax;
		this.charging = charging;
	}
	
	@Override
	public void fromBytes(ByteBuf b)
	{
		coins = b.readByte();
		charges = b.readByte();
		hammer = b.readByte();
		cd = b.readShort();
		cdMax = b.readShort();
		charging = b.readBoolean();
	}
	
	@Override
	public void toBytes(ByteBuf b)
	{
		b.writeByte(coins);
		b.writeByte(charges);
		b.writeByte(hammer);
		b.writeShort(cd);
		b.writeShort(cdMax);
		b.writeBoolean(charging);
	}
	
	public static class Handler implements IMessageHandler<WeaponSyncMsg, IMessage>
	{
		@Override
		public IMessage onMessage(WeaponSyncMsg m, MessageContext ctx)
		{
			Minecraft.getMinecraft().addScheduledTask(() -> {
				if(Minecraft.getMinecraft().player == null)
					return;
				WeaponData d = WeaponData.of(Minecraft.getMinecraft().player);
				if(m.hammer == 2 && d.hammer != 2)
					RevolverAnim.onHammerPull();
				d.coins = m.coins;
				d.charges = m.charges;
				d.hammer = m.hammer;
				d.cdPrimary = m.cd;
				d.cdPrimaryMax = Math.max(m.cdMax, 1);
				d.charging = m.charging;
			});
			return null;
		}
	}
}
