package absolutelyaya.ultracraft.client.weapon;

import absolutelyaya.ultracraft.weapon.ItemRevolver;
import software.bernie.geckolib3.renderers.geo.GeoItemRenderer;

public class RevolverRenderer extends GeoItemRenderer<ItemRevolver>
{
	public RevolverRenderer()
	{
		super(new RevolverModel());
	}
}
