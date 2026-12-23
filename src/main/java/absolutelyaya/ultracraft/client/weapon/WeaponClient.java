package absolutelyaya.ultracraft.client.weapon;

import absolutelyaya.ultracraft.client.ClientInit;
import absolutelyaya.ultracraft.net.CycleMsg;
import absolutelyaya.ultracraft.net.FireMsg;
import absolutelyaya.ultracraft.net.Net;
import absolutelyaya.ultracraft.weapon.IWeapon;
import absolutelyaya.ultracraft.weapon.ItemRevolver;
import absolutelyaya.ultracraft.weapon.WeaponData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Клиентский ввод оружия: ЛКМ стреляет, R переключает вариант, F бьёт рукой. */
public class WeaponClient
{
	float recoilBack;
	Item lastHeld;
	int lastSlot = -1;
	
	@SubscribeEvent
	public void onTick(TickEvent.ClientTickEvent e)
	{
		if(e.phase != TickEvent.Phase.END)
			return;
		Minecraft mc = Minecraft.getMinecraft();
		EntityPlayerSP p = mc.player;
		if(p == null)
		{
			while(ClientInit.PUNCH.isPressed());
			while(ClientInit.CYCLE.isPressed());
			return;
		}
		Item held = p.getHeldItemMainhand().getItem();
		if(held != lastHeld || p.inventory.currentItem != lastSlot)
		{
			if(lastHeld != held && lastHeld instanceof IWeapon)
				((IWeapon)lastHeld).resetAnimation();
			AimPose.reset();
			lastHeld = held;
			lastSlot = p.inventory.currentItem;
		}
		WeaponData d = WeaponData.of(p);
		d.tickClient();
		ArmClient.tick();
		AimPose.tick();
		WeaponHand.tick(p);
		if(recoilBack > 0f) //камера возвращается после отдачи
		{
			float s = Math.min(recoilBack, 0.25f);
			p.rotationPitch = Math.min(90f, p.rotationPitch + s);
			recoilBack -= s;
		}
		ItemStack st = p.getHeldItemMainhand();
		if(st.getItem() instanceof ItemRevolver && mc.currentScreen == null && mc.gameSettings.keyBindAttack.isKeyDown())
		{
			ItemRevolver r = (ItemRevolver)st.getItem();
			if(d.cdPrimary <= 0 && !d.charging && !p.isHandActive() && (!r.alt || d.hammer == 1) && !p.isSpectator())
			{
				Net.CH.sendToServer(new FireMsg());
				d.setPrimaryCooldown(r.alt ? 18 : 9); //предсказание, сервер подтвердит
				if(r.alt)
					d.hammer = 0;
				RevolverAnim.onShot(r);
				AimPose.addRecoil(15f);
				float kick = r.alt ? 1.4f : 1f;
				p.rotationPitch = Math.max(-90f, p.rotationPitch - kick);
				recoilBack += kick;
			}
		}
		while(ClientInit.PUNCH.isPressed())
			ArmClient.tryPunch();
		while(ClientInit.CYCLE.isPressed())
			if(p.getHeldItemMainhand().getItem() instanceof ItemRevolver)
				Net.CH.sendToServer(new CycleMsg());
	}
}
