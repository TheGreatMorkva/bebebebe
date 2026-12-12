package absolutelyaya.ultracraft.client.weapon;

import absolutelyaya.ultracraft.Ultracraft;
import absolutelyaya.ultracraft.weapon.ItemRevolver;
import absolutelyaya.ultracraft.weapon.WeaponData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.util.ResourceLocation;
import software.bernie.geckolib3.model.AnimatedGeoModel;

/** Модель револьвера: геометрия и анимации оригинала, текстура зависит от состояния (монеты, заряды, откат, зарядка). */
public class RevolverModel extends AnimatedGeoModel<ItemRevolver>
{
	@Override
	public ResourceLocation getModelLocation(ItemRevolver r)
	{
		return new ResourceLocation(Ultracraft.MODID, r.alt ? "geo/item/alternate_revolver.geo.json" : "geo/item/revolver.geo.json");
	}
	
	@Override
	public ResourceLocation getAnimationFileLocation(ItemRevolver r)
	{
		return new ResourceLocation(Ultracraft.MODID, "animations/item/revolver.animation.json");
	}
	
	@Override
	public ResourceLocation getTextureLocation(ItemRevolver r)
	{
		String base = "textures/item/";
		if(r.alt)
			return tex(base + (r.kind == ItemRevolver.Kind.PIERCER ? "alternate_piercer" : r.kind == ItemRevolver.Kind.MARKSMAN ? "alternate_marksman" : "alternate_sharpshooter"));
		EntityPlayerSP p = Minecraft.getMinecraft().player;
		if(p == null)
			return tex(base + name(r));
		WeaponData d = WeaponData.of(p);
		switch(r.kind)
		{
			case PIERCER:
				float cd = p.getCooldownTracker().getCooldown(r, 0f);
				if(cd > 0.5f)
					return tex(base + "pierce_revolver0");
				if(cd > 0f)
					return tex(base + "pierce_revolver1");
				if(p.isHandActive() && p.getActiveItemStack().getItem() == r)
				{
					float f = (ItemRevolver.MAX_USE - p.getItemInUseCount()) / 15f;
					if(f > 0.99f)
						return tex(base + "pierce_revolver4");
					if(f > 0.5f)
						return tex(base + "pierce_revolver3");
					if(f > 0f)
						return tex(base + "pierce_revolver2");
				}
				return tex(base + "pierce_revolver");
			case MARKSMAN:
				if(d.coins >= 0 && d.coins < 4)
					return tex(base + "marksman_revolver" + d.coins);
				return tex(base + "marksman_revolver");
			default:
				switch(d.charges)
				{
					case 0: return tex(base + "sharpshooter_revolver2");
					case 1: return tex(base + "sharpshooter_revolver1");
					case 2: return tex(base + "sharpshooter_revolver0");
					default: return tex(base + "sharpshooter_revolver");
				}
		}
	}
	
	static String name(ItemRevolver r)
	{
		return r.kind == ItemRevolver.Kind.PIERCER ? "pierce_revolver" : r.kind == ItemRevolver.Kind.MARKSMAN ? "marksman_revolver" : "sharpshooter_revolver";
	}
	
	static ResourceLocation tex(String path)
	{
		return new ResourceLocation(Ultracraft.MODID, path + ".png");
	}
}
