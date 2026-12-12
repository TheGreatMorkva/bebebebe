package absolutelyaya.ultracraft.weapon;

import absolutelyaya.ultracraft.net.Net;
import absolutelyaya.ultracraft.net.WeaponSyncMsg;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Состояние оружия игрока (монеты, заряды, курок, откат). Хранится в памяти по игроку, а НЕ в NBT предмета,
 * поэтому на предметах нет лишних тегов, а смена варианта револьвера ничего не теряет.
 */
public final class WeaponData
{
	static final Map<UUID, WeaponData> CLIENT = new ConcurrentHashMap<>();
	static final Map<UUID, WeaponData> SERVER = new ConcurrentHashMap<>();
	
	public static WeaponData of(EntityPlayer p)
	{
		return (p.world.isRemote ? CLIENT : SERVER).computeIfAbsent(p.getUniqueID(), k -> new WeaponData());
	}
	
	public static void remove(UUID id)
	{
		SERVER.remove(id);
	}
	
	public int coins = 4, charges = 3, hammer = 1; //hammer: 0 - спущен, 1 - взведён, 2 - взводится
	public int cdPrimary, cdPrimaryMax = 1, cdCoin, cdCharge;
	public boolean charging;
	int sCoins = -1, sCharges = -1, sHammer = -1, sCd = -1;
	boolean sCharging;
	
	public void setPrimaryCooldown(int ticks)
	{
		cdPrimary = ticks;
		cdPrimaryMax = Math.max(ticks, 1);
	}
	
	public float primaryProgress()
	{
		return cdPrimary <= 0 ? 0f : cdPrimary / (float)cdPrimaryMax;
	}
	
	/** Тик на клиенте: только отсчёт отката, остальное приходит с сервера. */
	public void tickClient()
	{
		if(cdPrimary > 0)
			cdPrimary--;
	}
	
	/** Тик на сервере. */
	public void tickServer(EntityPlayerMP p, ItemRevolver held)
	{
		if(cdPrimary > 0)
			cdPrimary--;
		boolean alt = held != null && held.alt;
		if(coins < 4)
		{
			if(cdCoin > 0)
				cdCoin--;
			if(cdCoin <= 0)
			{
				coins++;
				if(coins < 4)
					cdCoin = 100;
				p.playSound(SoundEvents.BLOCK_NOTE_PLING, 0.1f, 1.75f);
			}
		}
		int maxCharges = alt ? 1 : 3;
		if(held != null && charges > maxCharges)
			charges = maxCharges;
		if(charges < maxCharges)
		{
			if(cdCharge > 0)
				cdCharge--;
			if(cdCharge <= 0)
			{
				charges++;
				if(charges < maxCharges)
					cdCharge = alt ? 170 : 120;
				p.playSound(SoundEvents.BLOCK_NOTE_PLING, 0.1f, 1.5f);
			}
		}
		if(alt)
		{
			if(hammer == 0 && cdPrimary <= 0 && !charging)
			{
				hammer = 2;
				setPrimaryCooldown(14); //взвод курка
			}
			else if(hammer == 2 && cdPrimary <= 0)
				hammer = 1;
		}
		else if(hammer != 1)
			hammer = 1;
		if(coins != sCoins || charges != sCharges || hammer != sHammer || charging != sCharging || cdPrimary > sCd + 1 || (sCd > 0 && cdPrimary == 0))
		{
			Net.CH.sendTo(new WeaponSyncMsg(coins, charges, hammer, cdPrimary, cdPrimaryMax, charging), p);
			sCoins = coins;
			sCharges = charges;
			sHammer = hammer;
			sCharging = charging;
			sCd = cdPrimary;
		}
		else
			sCd = cdPrimary;
	}
}
