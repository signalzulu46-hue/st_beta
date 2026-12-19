package com.stbeta.item;
import net.minecraft.world.entity.projectile.ProjectileUtil;

import com.stbeta.client.ClientArmEvents;
import com.stbeta.client.LaserIdleSound;
import com.stbeta.client.LaserShootSound;
import com.stbeta.init.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

public class LaserGunItem extends Item implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    // ---- Patlama ayarlari (1 TNT = guc 4.0) ----
    private static final float TNT_POWER = 4.0F;
    // Tek silah: 1 TNT buyuklugunde patlama (yikim + hasar alani), 15 TNT hasari
    private static final float SINGLE_POWER = 4.0F;
    private static final float SINGLE_DAMAGE_MULT = 15.0F;
    // Iki silah: 4 TNT alaninda patlama (alan 4 kat = yaricap 2 kat), 30 TNT hasari
    private static final float DUAL_POWER = 8.0F;
    private static final float DUAL_DAMAGE_MULT = 30.0F;
    private BlockEntityWithoutLevelRenderer renderer;
    @OnlyIn(Dist.CLIENT)
    private static LaserShootSound shootSnd;
    @OnlyIn(Dist.CLIENT)
    private static LaserIdleSound idleSnd;

    public LaserGunItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return false;
    }

    @Override
    public int getUseDuration(ItemStack s) { return 72000; }

    @Override
    public UseAnim getUseAnimation(ItemStack s) { return UseAnim.NONE; }

    @Override
    public void inventoryTick(ItemStack s, Level l, Entity e, int slot, boolean sel) {
        if (l.isClientSide && e instanceof Player p) syncSounds(p);
    }

    @OnlyIn(Dist.CLIENT)
    private static void syncSounds(Player p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != p) return;
        boolean h = p.getMainHandItem().getItem() instanceof LaserGunItem || p.getOffhandItem().getItem() instanceof LaserGunItem;
        boolean s = p.isUsingItem() && p.getUseItem().getItem() instanceof LaserGunItem;
        if (s) {
            if (shootSnd == null || shootSnd.isStopped()) {
                shootSnd = new LaserShootSound(p);
                mc.getSoundManager().play(shootSnd);
            }
        } else if (shootSnd != null) {
            shootSnd.stopSound();
            shootSnd = null;
        }
        if (h && !s) {
            if (idleSnd == null || idleSnd.isStopped()) {
                idleSnd = new LaserIdleSound(p);
                mc.getSoundManager().play(idleSnd);
            }
        } else if (idleSnd != null) {
            idleSnd.stopSound();
            idleSnd = null;
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
        // Zaten kullaniliyorsa (iki silahta ikinci el) tekrar baslatma
        if (!p.isUsingItem()) {
            if (l.isClientSide) {
                p.playSound(ModSounds.LAZER_DOLDURMA.get(), 1.0F, 1.0F);
            }
            p.startUsingItem(h);
        }
        if (l.isClientSide) {
            syncSounds(p);
        }
        // consume yerine pass: consume, 1. bakista elin asagi inip cikmasina (itemUsed) sebep oluyordu
        return InteractionResultHolder.pass(p.getItemInHand(h));
    }

    @Override
    public void onUseTick(Level l, LivingEntity e, ItemStack s, int rem) {
        if (l.isClientSide) {
            if (e instanceof Player p) syncSounds(p);
            return;
        }
        if (!(e instanceof Player p)) return;
        long now = l.getGameTime();
        long lastExp = p.getPersistentData().getLong("st_beta_last_exp");
        boolean canExplode = (now - lastExp >= 100L);
        boolean m = p.getMainHandItem().getItem() instanceof LaserGunItem;
        boolean o = p.getOffhandItem().getItem() instanceof LaserGunItem;
        double mainOff = p.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? 0.35 : -0.35;
        if (m && o) {
            boolean exploded = fire(l, p, mainOff, canExplode, true);
            fire(l, p, -mainOff, canExplode && !exploded, true);
        } else {
            fire(l, p, o ? -mainOff : mainOff, canExplode, false);
        }
    }

    private boolean fire(Level l, Player p, double off, boolean canExplode, boolean dual) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        double yawRad = Math.toRadians(p.getYRot());
        Vec3 right = new Vec3(-Math.cos(yawRad), 0.0, -Math.sin(yawRad));
        Vec3 start = eye.add(right.scale(off)).add(look.scale(0.6)).add(0, -0.25, 0);
        Vec3 end = eye.add(look.scale(35.0));
        BlockHitResult bh = l.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        Vec3 hit = bh.getType() != HitResult.Type.MISS ? bh.getLocation() : end;
        EntityHitResult eh = ProjectileUtil.getEntityHitResult(
            l, p, eye, hit,
            p.getBoundingBox().expandTowards(look.scale(35.0)).inflate(1.0),
            x -> !x.isSpectator() && x.isPickable() && x != p,
            0.35F
        );
        boolean ok = bh.getType() != HitResult.Type.MISS;
        boolean exploded = false;
        if (eh != null && eye.distanceToSqr(eh.getLocation()) < eye.distanceToSqr(hit)) {
            hit = eh.getLocation();
            ok = true;
            Entity t = eh.getEntity();
            t.invulnerableTime = 0;
            t.setSecondsOnFire(8);
            t.hurt(l.damageSources().playerAttack(p), 6.0F);
        }
        if (l instanceof ServerLevel sl) {
            int st = (int)(start.distanceTo(hit) * 2.0);
            if (st < 1) st = 1;
            for (int i = 1; i <= st; i++) {
                Vec3 pt = start.lerp(hit, (double)i / st);
                sl.sendParticles(ParticleTypes.FLAME, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
            }
        }
        if (ok && l instanceof ServerLevel sl) {
            net.minecraft.core.BlockPos fp = net.minecraft.core.BlockPos.containing(hit);
            if (l.isEmptyBlock(fp) && BaseFireBlock.canBePlacedAt(l, fp, p.getDirection())) {
                l.setBlockAndUpdate(fp, BaseFireBlock.getState(l, fp));
            }
            if (canExplode) {
                exploded = true;
                p.getPersistentData().putLong("st_beta_last_exp", l.getGameTime());
                float power = dual ? DUAL_POWER : SINGLE_POWER;
                float dmgMult = dual ? DUAL_DAMAGE_MULT : SINGLE_DAMAGE_MULT;
                double reach = power * 2.0;
                double tntScale = TNT_POWER * 2.0; // hasar 1 TNT'nin hasarina gore hesaplanir

                // Hasari patlamadan ONCE hesapla (blok yikilinca gorus alani degisir).
                // Atesi eden oyuncu patlamadan etkilenmez. Hasar merkezde en yuksek, kenarda 0.
                java.util.Map<LivingEntity, Float> extra = new java.util.LinkedHashMap<>();
                for (LivingEntity near : l.getEntitiesOfClass(LivingEntity.class, new AABB(hit, hit).inflate(reach))) {
                    if (near == p) continue;
                    double d = Math.sqrt(near.distanceToSqr(hit)) / reach;
                    if (d > 1.0) continue;
                    double k = (1.0 - d) * Explosion.getSeenPercent(hit, near);
                    k = (k * k + k) / 2.0;
                    float total = (float) (k * 7.0 * tntScale * dmgMult);          // hedef toplam hasar
                    float vanilla = (float) ((int) (k * 7.0 * reach + 1.0));      // patlamanin kendi hasari
                    if (total > vanilla) extra.put(near, total - vanilla);
                }

                // Gercek patlama: bloklari yikar, ses ve efekt cikarir
                l.explode(p, hit.x, hit.y, hit.z, power, false, Level.ExplosionInteraction.TNT);

                for (java.util.Map.Entry<LivingEntity, Float> en : extra.entrySet()) {
                    en.getKey().invulnerableTime = 0;
                    en.getKey().hurt(l.damageSources().explosion(p, p), en.getValue());
                }
            }
        }
        return exploded;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return ClientArmEvents.ZOMBIE_GUN_POSE;
            }

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new LaserGunRenderer();
                return renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 2, state -> {
            net.minecraft.world.item.ItemDisplayContext ctx =
                    state.getData(software.bernie.geckolib.constant.DataTickets.ITEM_RENDER_PERSPECTIVE);
            ItemStack rendered = state.getData(software.bernie.geckolib.constant.DataTickets.ITEMSTACK);
            Player p = net.minecraft.client.Minecraft.getInstance().player;
            // Sadece oyuncunun elindeki silah (1. ve 3. bakis). Envanter, bar ve yerdeki silahta lazer cizgisi cikmasin.
            boolean inHand = ctx == net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                    || ctx == net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                    || ctx == net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                    || ctx == net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
            boolean shooting = inHand && p != null && rendered != null
                    && p.isUsingItem() && p.getUseItem().getItem() instanceof LaserGunItem
                    && (rendered == p.getMainHandItem() || rendered == p.getOffhandItem());
            return state.setAndContinue(software.bernie.geckolib.core.animation.RawAnimation.begin().thenLoop(shooting ? "shoot" : "idle"));
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}

