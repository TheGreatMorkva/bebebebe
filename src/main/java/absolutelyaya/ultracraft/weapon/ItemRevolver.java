package absolutelyaya.ultracraft.weapon;

import absolutelyaya.ultracraft.Ultracraft;
import absolutelyaya.ultracraft.client.weapon.RevolverAnim;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.PlayState;
import software.bernie.geckolib3.core.controller.AnimationController;
import software.bernie.geckolib3.core.event.predicate.AnimationEvent;
import software.bernie.geckolib3.core.manager.AnimationData;
import software.bernie.geckolib3.core.manager.AnimationFactory;

/** Револьвер: Piercer / Marksman / Sharpshooter и их альтернативные (slab) варианты. */
public class ItemRevolver extends Item implements IAnimatable, IWeapon
{
	public enum Kind { PIERCER, MARKSMAN, SHARPSHOOTER }
	
	public static final int MAX_USE = 72000;
	public static final String CONTROLLER = "revolver";
	
	public final Kind kind;
	public final boolean alt;
	final AnimationFactory factory = new AnimationFactory(this);
	
	public ItemRevolver(String name, Kind kind, boolean alt)
	{
		this.kind = kind;
		this.alt = alt;
		setRegistryName(Ultracraft.MODID, name);
		setTranslationKey(Ultracraft.MODID + "." + name);
		setMaxStackSize(1);
	}
	
	@Override
	public void resetAnimation()
	{
		RevolverAnim.reset(this);
	}
	
	//GeckoLib
	
	@Override
	public void registerControllers(AnimationData data)
	{
		AnimationController<ItemRevolver> c = new AnimationController<>(this, CONTROLLER, 0, this::predicate);
		c.registerSoundListener(RevolverAnim::onSound);
		data.addAnimationController(c);
	}
	
	private PlayState predicate(AnimationEvent<ItemRevolver> e)
	{
		RevolverAnim.apply(this, e.getController());
		return PlayState.CONTINUE;
	}
	
	@Override
	public AnimationFactory getFactory()
	{
		return factory;
	}
	
	//ввод
	
	@Override
	public ActionResult<ItemStack> onItemRightClick(World w, EntityPlayer p, EnumHand hand)
	{
		ItemStack st = p.getHeldItem(hand);
		if(hand != EnumHand.MAIN_HAND)
			return new ActionResult<>(EnumActionResult.FAIL, st);
		WeaponData d = WeaponData.of(p);
		if(kind == Kind.MARKSMAN)
		{
			if(d.coins <= 0)
				return new ActionResult<>(EnumActionResult.PASS, st);
			if(w.isRemote)
				RevolverAnim.onCoinToss(p); //бросает сервер по пакету со скоростью игрока
			return new ActionResult<>(EnumActionResult.SUCCESS, st);
		}
		if(kind == Kind.SHARPSHOOTER && d.charges <= 0)
			return new ActionResult<>(EnumActionResult.FAIL, st);
		p.setActiveHand(hand);
		if(w.isRemote)
			RevolverAnim.onChargeStart(this);
		else
			d.charging = true;
		return new ActionResult<>(EnumActionResult.SUCCESS, st);
	}
	
	/** Бросок монеты Marksman; вызывается сервером по пакету. */
	public static void tossCoin(EntityPlayerMP p, double vx, double vy, double vz)
	{
		Item held = p.getHeldItemMainhand().getItem();
		WeaponData d = WeaponData.of(p);
		if(!(held instanceof ItemRevolver) || ((ItemRevolver)held).kind != Kind.MARKSMAN || d.coins <= 0 || p.isSpectator() || p.getHealth() <= 0f)
			return;
		if(d.coins == 4)
			d.cdCoin = 100;
		d.coins--;
		World w = p.world;
		w.playSound(null, p.posX, p.posY, p.posZ, SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.PLAYERS, 0.3f, 1.75f);
		Vec3d vel = new Vec3d(vx, vy, vz);
		if(!(vel.lengthSquared() < 100)) //слишком большая скорость или NaN
			vel = Vec3d.ZERO;
		Vec3d look = p.getLookVec().normalize();
		double f = p.onGround ? 1.75 : 1.275;
		Vec3d pos = new Vec3d(p.posX, p.posY + p.getEyeHeight(), p.posZ).add(look).add(vel.x * f, vel.y * 0.25, vel.z * f);
		//у самой стены точка броска оказывалась бы за ней
		Vec3d eye = new Vec3d(p.posX, p.posY + p.getEyeHeight(), p.posZ);
		RayTraceResult wall = w.rayTraceBlocks(eye, pos, false, true, false);
		if(wall != null)
			pos = eye.add(wall.hitVec.subtract(eye).scale(0.8));
		EntityThrownCoin coin = new EntityThrownCoin(w, p);
		coin.setPosition(pos.x, pos.y, pos.z);
		coin.motionX = look.x * 0.6 + vel.x * f;
		coin.motionY = look.y * 0.6 + vel.y + 0.55;
		coin.motionZ = look.z * 0.6 + vel.z * f;
		w.spawnEntity(coin);
	}
	
	@Override
	public void onPlayerStoppedUsing(ItemStack st, World w, EntityLivingBase e, int timeLeft)
	{
		if(!(e instanceof EntityPlayer) || kind == Kind.MARKSMAN)
			return;
		EntityPlayer p = (EntityPlayer)e;
		int used = MAX_USE - timeLeft;
		boolean fire = kind == Kind.PIERCER ? used >= 15 : (alt || used >= 20);
		WeaponData d = WeaponData.of(p);
		d.charging = false;
		if(w.isRemote)
		{
			RevolverAnim.onRelease(this, fire);
			return;
		}
		if(!fire)
			return;
		float pitch = 0.85f + (p.getRNG().nextFloat() - 0.5f) * 0.2f;
		if(kind == Kind.PIERCER)
		{
			w.playSound(null, p.posX, p.posY, p.posZ, SoundEvents.ENTITY_FIREWORK_LARGE_BLAST, SoundCategory.PLAYERS, 1f, pitch);
			p.getCooldownTracker().setCooldown(this, alt ? 100 : 50);
			Hitscan s = Hitscan.basic(p, Hitscan.PIERCE, alt ? 6 * 2.5f : 2f).charged();
			if(alt)
			{
				s.semiPierce(4, 2.5f);
				d.hammer = 0;
				d.setPrimaryCooldown(20);
			}
			else
				s.maxHits(3);
			s.perform();
		}
		else
		{
			if(d.charges == (alt ? 1 : 3))
				d.cdCharge = alt ? 170 : 120;
			d.charges--;
			w.playSound(null, p.posX, p.posY, p.posZ, SoundEvents.ENTITY_FIREWORK_LARGE_BLAST_FAR, SoundCategory.PLAYERS, 1f, pitch);
			p.getCooldownTracker().setCooldown(this, 10);
			if(alt)
			{
				d.hammer = 0;
				d.setPrimaryCooldown(20);
			}
			int bounces = alt ? 3 : (int)Math.ceil(Math.min((used - 20) / 20f, 1f) * 3);
			Hitscan.performBouncing(Hitscan.basic(p, Hitscan.SHARPSHOOTER, alt ? 5f : 2f).maxHits(Integer.MAX_VALUE)
											.bounces(bounces).autoAim(45f).charged());
		}
	}
	
	/** Основной выстрел (ЛКМ); вызывается сервером по пакету. */
	public void firePrimary(EntityPlayerMP p)
	{
		WeaponData d = WeaponData.of(p);
		d.checkSwap(p); //выстрел может прийти раньше тика, заметившего смену слота
		if(d.cdPrimary > 0 || d.charging || (alt && d.hammer != 1) || p.isSpectator() || p.getHealth() <= 0f)
			return;
		World w = p.world;
		float pitch = 0.9f + (p.getRNG().nextFloat() - 0.5f) * 0.2f;
		if(alt)
		{
			w.playSound(null, p.posX, p.posY, p.posZ, SoundEvents.ENTITY_FIREWORK_LARGE_BLAST_FAR, SoundCategory.PLAYERS, 0.9f, pitch);
			w.playSound(null, p.posX, p.posY, p.posZ, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.8f, 0.85f);
			Hitscan s = Hitscan.basic(p, Hitscan.SLAB, 5f).semiPierce(2, 2.5f).alternate();
			if(kind == Kind.MARKSMAN)
				s.resetHammers();
			d.hammer = 0; //до выстрела: разделение монетой во время выстрела взводит курок обратно
			s.perform();
			d.setPrimaryCooldown(18);
		}
		else
		{
			w.playSound(null, p.posX, p.posY, p.posZ, SoundEvents.ENTITY_FIREWORK_BLAST, SoundCategory.PLAYERS, 0.75f, pitch);
			Hitscan.basic(p, Hitscan.NORMAL, 2f).perform();
			d.setPrimaryCooldown(9);
		}
	}
	
	//ЛКМ не должна ломать блоки и бить врукопашную
	
	@Override
	public boolean onLeftClickEntity(ItemStack stack, EntityPlayer player, Entity entity)
	{
		return true;
	}
	
	@Override
	public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, EntityPlayer player)
	{
		return true;
	}
	
	@Override
	public boolean canDestroyBlockInCreative(World w, BlockPos pos, ItemStack stack, EntityPlayer player)
	{
		return false;
	}
	
	@Override
	public float getDestroySpeed(ItemStack stack, IBlockState state)
	{
		return 0f;
	}
	
	@Override
	public boolean onEntitySwing(EntityLivingBase e, ItemStack stack)
	{
		return true;
	}
	
	@Override
	public int getMaxItemUseDuration(ItemStack stack)
	{
		return MAX_USE;
	}
	
	@Override
	public EnumAction getItemUseAction(ItemStack stack)
	{
		return EnumAction.NONE;
	}
}
