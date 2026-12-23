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
		CH.registerMessage(FireMsg.Handler.class, FireMsg.class, 3, Side.SERVER);
		CH.registerMessage(CycleMsg.Handler.class, CycleMsg.class, 4, Side.SERVER);
		CH.registerMessage(PunchMsg.Handler.class, PunchMsg.class, 5, Side.SERVER);
		CH.registerMessage(BeamMsg.Handler.class, BeamMsg.class, 6, Side.CLIENT);
		CH.registerMessage(WeaponSyncMsg.Handler.class, WeaponSyncMsg.class, 7, Side.CLIENT);
		CH.registerMessage(AnimMsg.Handler.class, AnimMsg.class, 8, Side.SERVER);
		CH.registerMessage(AnimPlayMsg.Handler.class, AnimPlayMsg.class, 9, Side.CLIENT);
		CH.registerMessage(CoinThrowMsg.Handler.class, CoinThrowMsg.class, 10, Side.SERVER);
	}
}
