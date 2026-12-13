package absolutelyaya.ultracraft.client.weapon;

import absolutelyaya.ultracraft.weapon.IWeapon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.client.event.RenderSpecificHandEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Убирает "дёргание" руки с оружием мода от первого лица.
 * <p>
 * Ванильный ItemRenderer опускает руку (как при смене предмета) при каждом использовании предмета (ПКМ),
 * при каждом клике в пустоту (ЛКМ сбрасывает кулдаун атаки) и при любой замене ItemStack.
 * Для предметов с {@link IWeapon} рука рисуется самим модом: прогресс экипировки считается заново и зависит
 * только от реальной смены слота или предмета, анимация взмаха не используется.
 */
public class WeaponHand
{
	static ItemStack tracked = ItemStack.EMPTY;
	static int trackedSlot = -1;
	static float equip = 1f, prevEquip = 1f;
	
	/** Раз в клиентский тик (аналог ItemRenderer.updateEquippedItem). */
	public static void tick(EntityPlayerSP p)
	{
		prevEquip = equip;
		ItemStack held = p.getHeldItemMainhand();
		boolean same = trackedSlot == p.inventory.currentItem && held.getItem() == tracked.getItem();
		equip += MathHelper.clamp((same ? 1f : 0f) - equip, -0.4f, 0.4f);
		if(equip < 0.1f)
		{
			tracked = held;
			trackedSlot = p.inventory.currentItem;
		}
	}
	
	@SubscribeEvent
	public void onHand(RenderSpecificHandEvent e)
	{
		if(e.getHand() != EnumHand.MAIN_HAND || !(e.getItemStack().getItem() instanceof IWeapon))
			return;
		Minecraft mc = Minecraft.getMinecraft();
		EntityPlayerSP p = mc.player;
		if(p == null)
			return;
		e.setCanceled(true);
		float pt = e.getPartialTicks();
		float progress = prevEquip + (equip - prevEquip) * pt;
		//в ItemRenderer значение "опущенности" руки = 1 - прогресс; взмаха (swing) нет
		mc.entityRenderer.itemRenderer.renderItemInFirstPerson(p, pt, e.getInterpolatedPitch(), EnumHand.MAIN_HAND, 0f, e.getItemStack(), 1f - progress);
	}
}
