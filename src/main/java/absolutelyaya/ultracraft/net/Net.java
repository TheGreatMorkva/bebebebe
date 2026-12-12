package absolutelyaya.ultracraft.net;

import absolutelyaya.ultracraft.Ultracraft;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public class Net
{
	public static SimpleNetworkWrapper CH;
	
	public static void init()
	{
		CH = NetworkRegistry.INSTANCE.newSimpleChannel(Ultracraft.MODID);
		CH.registerMessage(StateMsg.Handler.class, StateMsg.class, 0, Side.SERVER);
		CH.registerMessage(DashMsg.Handler.class, DashMsg.class, 1, Side.SERVER);
		CH.registerMessage(SlamMsg.Handler.class, SlamMsg.class, 2, Side.SERVER);
	}
}
