package absolutelyaya.ultracraft.weapon;

import net.minecraft.entity.Entity;
import net.minecraft.util.EntityDamageSource;

/** Урон от хитскана (аналог HitscanDamageSource оригинала). */
public class HitscanDamage extends EntityDamageSource
{
	public final byte type;
	public final boolean alternate, resetHammers, ricoshot, charged;
	/** Выстрел-источник: монете нужны его пробития, отскоки и авто-прицел. */
	public final Hitscan shot;
	
	public HitscanDamage(String name, Entity attacker, Hitscan shot, byte type, boolean alternate, boolean resetHammers, boolean ricoshot, boolean charged)
	{
		super(name, attacker);
		this.shot = shot;
		this.type = type;
		this.alternate = alternate;
		this.resetHammers = resetHammers;
		this.ricoshot = ricoshot;
		this.charged = charged;
	}
	
	public HitscanDamage asRicoshot()
	{
		return new HitscanDamage(damageType, getTrueSource(), shot, type, alternate, resetHammers, true, charged);
	}
}
