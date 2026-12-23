package absolutelyaya.ultracraft.weapon;

import absolutelyaya.ultracraft.net.Net;
import absolutelyaya.ultracraft.net.WeaponSyncMsg;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;

import java.util.Arrays;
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
	
	static final int SWITCH_COOLDOWN = 4;
	
	public int coins = 4, charges = 3, hammer = 1; //hammer: 0 - спущен, 1 - взведён, 2 - взводится
	public int cdPrimary, cdPrimaryMax = 1, cdCoin, cdCharge;
	public boolean charging;
	/**
	 * Курок у каждой альтернативной вариации свой (по Kind). {@link #hammer} - курок вариации, которую доставали
	 * последней; остальные лежат здесь (только сервер, клиент получает hammer по сети).
	 */
	final int[] hammers = {1, 1, 1};
	int activeHammer;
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
	
	/** Взводит курки всех вариаций: после завершённого взвода и при разделении выстрела монетой. */
	public void cockAll()
	{
		hammer = 1;
		Arrays.fill(hammers, 1);
	}
	
	/** Подставляет в hammer курок взятой в руку вариации. */
	void selectHammer(int kind)
	{
		if(kind == activeHammer)
			return;
		hammers[activeHammer] = hammer;
		activeHammer = kind;
		hammer = hammers[kind];
	}
	
	/** Тик на клиенте: только отсчёт отката, остальное приходит с сервера. */
	public void tickClient()
	{
		if(cdPrimary > 0)
			cdPrimary--;
	}
	
	/** Что было в руке на прошлом тике (только сервер). */
	ItemStack lastHeld = ItemStack.EMPTY;
	int lastSlot = -1;
	
	/**
	 * Смена оружия или вариации (колесо, клавиши слотов, R): перезарядка начинается заново.
	 * Зарядка выстрела и незаконченный взвод курка отменяются, откат после выстрела заменяется коротким откатом доставания.
	 * Заряды, монеты и их восстановление не меняются.
	 */
	void checkSwap(EntityPlayerMP p)
	{
		ItemStack held = p.getHeldItemMainhand();
		if(p.inventory.currentItem == lastSlot && held.getItem() == lastHeld.getItem())
			return;
		lastSlot = p.inventory.currentItem;
		lastHeld = held;
		charging = false;
		if(hammer == 2)
			hammer = 0;
		if(!(held.getItem() instanceof IWeapon))
			return;
		boolean alt = held.getItem() instanceof ItemRevolver && ((ItemRevolver)held.getItem()).alt;
		if(alt)
			selectHammer(((ItemRevolver)held.getItem()).kind.ordinal());
		boolean uncocked = alt && hammer == 0;
		setPrimaryCooldown(uncocked ? 0 : SWITCH_COOLDOWN); //невзведённый курок начинает взводиться сразу
		sync(p); //отдельным пакетом до взвода, чтобы клиент увидел начало новой анимации
	}
	
	void sync(EntityPlayerMP p)
	{
		Net.CH.sendTo(new WeaponSyncMsg(coins, charges, hammer, cdPrimary, cdPrimaryMax, charging), p);
		sCoins = coins;
		sCharges = charges;
		sHammer = hammer;
		sCharging = charging;
		sCd = cdPrimary;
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
				cockAll(); //как в оригинале: законченный взвод взводит все три
		}
		else if(hammer == 2)
			hammer = 0; //курок убранного револьвера не довзводится сам
		if(coins != sCoins || charges != sCharges || hammer != sHammer || charging != sCharging || cdPrimary > sCd + 1 || (sCd > 0 && cdPrimary == 0))
			sync(p);
		else
			sCd = cdPrimary;
	}
}
