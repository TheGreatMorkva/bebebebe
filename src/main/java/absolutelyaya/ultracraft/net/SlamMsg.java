package absolutelyaya.ultracraft.net;

import absolutelyaya.ultracraft.HivelConfig;
import absolutelyaya.ultracraft.HivelData;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.WorldServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Клиент -> сервер: удар слэма о землю (урон вокруг, подброс при сильном слэме). */
public class SlamMsg implements IMessage
{
	boolean strong;
	
	public SlamMsg() {}
	
	public SlamMsg(boolean strong)
	{
		this.strong = strong;
	}
	
	@Override
	public void fromBytes(ByteBuf buf)
	{
		strong = buf.readBoolean();
	}
	
	@Override
	public void toBytes(ByteBuf buf)
	{
		buf.writeBoolean(strong);
	}
	
	public static class Handler implements IMessageHandler<SlamMsg, IMessage>
	{
		@Override
		public IMessage onMessage(SlamMsg m, MessageContext ctx)
		{
			EntityPlayerMP p = ctx.getServerHandler().player;
			p.getServerWorld().addScheduledTask(() -> {
				HivelData d = HivelData.of(p);
				if(!d.enabled || !p.onGround)
					return;
				p.world.playSound(null, p.posX, p.posY, p.posZ, SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS,
						m.strong ? 0.6f : 0.4f, m.strong ? 1.6f : 2f);
				// Взрывные частицы должны видеть все клиенты, поэтому создаём их на серверном мире.
				WorldServer world = p.getServerWorld();
				if(m.strong)
				{
					world.spawnParticle(EnumParticleTypes.EXPLOSION_HUGE, p.posX, p.posY + 0.1, p.posZ,
							1, 0.0, 0.0, 0.0, 0.0);
					world.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, p.posX, p.posY + 0.1, p.posZ,
							8, 0.65, 0.15, 0.65, 0.0);
				}
				else
					world.spawnParticle(EnumParticleTypes.EXPLOSION_LARGE, p.posX, p.posY + 0.1, p.posZ,
							1, 0.0, 0.0, 0.0, 0.0);

				AxisAlignedBB bb = p.getEntityBoundingBox();
				// Сильный слэм использует большой радиус оригинального knock-up и для урона.
				float damageRadius = m.strong ? Math.max(HivelConfig.slamDamageMargin, HivelConfig.strongSlamImpactMargin)
						: HivelConfig.slamDamageMargin;
				DamageSource src = new EntityDamageSource("ultracraft.slam", p);
				AxisAlignedBB damageArea = m.strong ? bb.grow(damageRadius, damageRadius, damageRadius)
						: bb.grow(damageRadius, 1f, damageRadius).offset(0, -0.5, 0);
				for(Entity e : p.world.getEntitiesWithinAABBExcludingEntity(p, damageArea))
				{
					if(!(e instanceof EntityItem))
						e.attackEntityFrom(src, d.slamDamageCooldown > 0 ? 1 : 6);
				}
				d.slamDamageCooldown = 30;
				if(!m.strong)
					return;

				// Вертикальная область такая же, как горизонтальная: сущности чуть выше/ниже
				// игрока больше не выпадают из-за прежнего grow(f, 0.5, f).
				AxisAlignedBB impactArea = bb.grow(HivelConfig.strongSlamImpactMargin,
						HivelConfig.strongSlamImpactMargin, HivelConfig.strongSlamImpactMargin);
				for(Entity e : p.world.getEntitiesWithinAABBExcludingEntity(p, impactArea))
				{
					if(e instanceof EntityLivingBase)
					{
						e.motionY = Math.max(e.motionY, 0.0) + HivelConfig.strongSlamImpactVelocity;
						e.velocityChanged = true;
					}
				}
			});
			return null;
		}
	}
}
