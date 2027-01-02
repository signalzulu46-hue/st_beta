package com.stbeta.jetpack;

import com.stbeta.StBetaMod;
import com.stbeta.item.JetpackItem;
import com.stbeta.item.LaserGunItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

// Jetpack'in sunucu tarafi: ucus, yakit, carpma, otomatik lazer, senkronizasyon
@Mod.EventBusSubscriber(modid = StBetaMod.MOD_ID)
public class JetpackEvents {

    // ---- Ayarlar ----
    private static final String GRANTED_TAG = "st_beta_fly_granted";
    private static final float FLY_SPEED = 0.06F;          // normal ucus hizi (vanilla 0.05)
    private static final float DRAIN = 0.035F;              // tick basina yakit (%), yaklasik 2 dk 20 sn
    private static final float DRAIN_FAST = 0.07F;          // kosarak (hizli) ucarken
    private static final double CRASH_SPEED = 0.7D;         // bu hizin (blok/tick) ustunde carpma etkisi
    private static final int LASER_INTERVAL = 5;            // lazer atis araligi (tick)
    private static final double LASER_RANGE = 24.0D;
    private static final float LASER_DAMAGE = 4.0F;
    private static final float LASER_COST = 1.0F;           // atis basina enerji (%)
    private static final int HUNT_TICKS = 200;              // vurulan/vuran hedef 10 sn hatirlanir

    private static final Map<UUID, double[]> STATE = new HashMap<>();
    private static final Map<UUID, Integer> LASER_CD = new HashMap<>();
    private static final Map<UUID, Map<UUID, Long>> HUNT = new HashMap<>();

    // ============================ Tick ============================
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) {
            return;
        }
        ItemStack jet = JetpackData.getWorn(p);
        boolean has = jet.getItem() instanceof JetpackItem;
        float fuel = has ? JetpackItem.getFuel(jet) : 0.0F;
        Abilities ab = p.getAbilities();
        boolean creative = p.isCreative() || p.isSpectator();
        CompoundTag pd = p.getPersistentData();
        boolean granted = pd.getBoolean(GRANTED_TAG);

        // ---- ucus izni ----
        if (!creative) {
            if (has && fuel > 0.0F) {
                boolean changed = false;
                if (!ab.mayfly) {
                    ab.mayfly = true;
                    pd.putBoolean(GRANTED_TAG, true);
                    changed = true;
                }
                if (Math.abs(ab.getFlyingSpeed() - FLY_SPEED) > 0.0001F && (granted || changed)) {
                    ab.setFlyingSpeed(FLY_SPEED);
                    changed = true;
                }
                if (changed) {
                    p.onUpdateAbilities();
                }
            } else if (granted) {
                ab.mayfly = false;
                ab.flying = false;
                ab.setFlyingSpeed(0.05F);
                pd.putBoolean(GRANTED_TAG, false);
                p.onUpdateAbilities();
            }
        }

        // ---- yakit harcama, carpma ----
        boolean flying = has && ab.flying && !p.onGround();
        if (flying) {
            if (!creative) {
                fuel = Math.max(0.0F, fuel - (p.isSprinting() ? DRAIN_FAST : DRAIN));
                JetpackItem.setFuel(jet, fuel);
                JetpackData.markDirty(p);
            }
            p.fallDistance = 0.0F;
            crashAndRam(p);
        } else {
            STATE.remove(p.getUUID());
        }

        // ---- otomatik lazerler ----
        if (has) {
            turret(p, jet);
        }

        // ---- senkron ----
        if (p.tickCount % 5 == 0 && JetpackData.consumeDirty(p)) {
            JetpackData.flush(p);
            JetpackData.sync(p);
        }
    }

    // ============================ Carpma ============================
    private static void crashAndRam(ServerPlayer p) {
        double[] s = STATE.computeIfAbsent(p.getUUID(), k -> new double[]{p.getX(), p.getY(), p.getZ(), 0.0, 0.0, 0.0, 0.0});
        double dx = p.getX() - s[0];
        double dy = p.getY() - s[1];
        double dz = p.getZ() - s[2];
        double spd = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double prevSpd = s[3];

        if (prevSpd >= CRASH_SPEED && spd < prevSpd * 0.35D) {
            smash(p, new Vec3(s[4], s[5], s[6]), prevSpd);
        }
        if (spd >= CRASH_SPEED) {
            ram(p, spd);
        }

        s[0] = p.getX();
        s[1] = p.getY();
        s[2] = p.getZ();
        s[3] = spd;
        if (spd > 0.05D) {
            s[4] = dx / spd;
            s[5] = dy / spd;
            s[6] = dz / spd;
        }
    }

    private static boolean isLightBlock(Level level, BlockPos pos, BlockState st) {
        if (st.hasBlockEntity()) {
            return false;
        }
        float hardness = st.getDestroySpeed(level, pos);
        if (hardness < 0.0F || hardness > 3.0F) {
            return false;
        }
        return !st.is(BlockTags.MINEABLE_WITH_PICKAXE); // tas, maden, metal agir sayilir
    }

    // Hizli giderken bir seye carpinca: odun, toprak gibi hafif bloklari kir; sert bloga carparsan hasar al
    private static void smash(ServerPlayer p, Vec3 dir, double speed) {
        Level level = p.level();
        AABB box = p.getBoundingBox().expandTowards(dir.scale(1.5D)).inflate(0.2D);
        BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
        int broken = 0;
        boolean hitHard = false;
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            BlockState st = level.getBlockState(pos);
            if (st.isAir() || st.getCollisionShape(level, pos).isEmpty()) {
                continue;
            }
            if (isLightBlock(level, pos, st)) {
                level.destroyBlock(pos.immutable(), true, p);
                broken++;
            } else {
                hitHard = true;
            }
        }
        if (hitHard && broken == 0) {
            float dmg = (float) (speed * 10.0D - 3.0D);
            if (dmg > 0.0F) {
                p.hurt(p.damageSources().flyIntoWall(), dmg);
            }
        }
    }

    // Hizli giderken zayif dusmanlara carp
    private static void ram(ServerPlayer p, double speed) {
        Level level = p.level();
        long now = level.getGameTime();
        AABB box = p.getBoundingBox().inflate(0.4D);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> isValidTarget(p, x, now))) {
            if (e.getMaxHealth() <= 20.0F) {
                e.hurt(level.damageSources().playerAttack(p), (float) Math.min(10.0D, speed * 6.0D));
            }
        }
    }

    // ============================ Otomatik lazer ============================
    private static void turret(ServerPlayer p, ItemStack jet) {
        ItemStack left = JetpackItem.getMounted(jet, false);
        ItemStack right = JetpackItem.getMounted(jet, true);
        boolean lOk = !left.isEmpty() && LaserGunItem.getEnergy(left) > 0.0F;
        boolean rOk = !right.isEmpty() && LaserGunItem.getEnergy(right) > 0.0F;
        if (!lOk && !rOk) {
            return;
        }
        int cd = LASER_CD.getOrDefault(p.getUUID(), 0);
        if (cd > 0) {
            LASER_CD.put(p.getUUID(), cd - 1);
            return;
        }
        LivingEntity target = pickTarget(p);
        if (target == null) {
            return;
        }
        LASER_CD.put(p.getUUID(), LASER_INTERVAL);
        if (lOk) {
            fireMounted(p, target, false, jet, left);
        }
        if (rOk) {
            fireMounted(p, target, true, jet, right);
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.12F, 2.0F);
        JetpackData.markDirty(p);
    }

    private static void fireMounted(ServerPlayer p, LivingEntity target, boolean right, ItemStack jet, ItemStack gun) {
        double yaw = Math.toRadians(p.getYRot());
        Vec3 rightVec = new Vec3(-Math.cos(yaw), 0.0D, -Math.sin(yaw));
        Vec3 start = p.getEyePosition().add(rightVec.scale(right ? 0.5D : -0.5D)).add(0.0D, 0.35D, 0.0D);
        Vec3 end = target.getBoundingBox().getCenter();

        target.invulnerableTime = 0;
        target.hurt(p.level().damageSources().playerAttack(p), LASER_DAMAGE);
        target.setSecondsOnFire(3);

        if (p.level() instanceof ServerLevel sl) {
            int steps = Math.max(1, (int) (start.distanceTo(end) * 2.0D));
            for (int i = 1; i <= steps; i++) {
                Vec3 pt = start.lerp(end, (double) i / steps);
                sl.sendParticles(ParticleTypes.FLAME, pt.x, pt.y, pt.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
        LaserGunItem.setEnergy(gun, LaserGunItem.getEnergy(gun) - LASER_COST);
        JetpackItem.setMounted(jet, right, gun);
    }

    private static LivingEntity pickTarget(ServerPlayer p) {
        long now = p.level().getGameTime();
        AABB box = p.getBoundingBox().inflate(LASER_RANGE);
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, box, x -> isValidTarget(p, x, now))) {
            double d = p.distanceToSqr(e);
            if (d > LASER_RANGE * LASER_RANGE || !p.hasLineOfSight(e)) {
                continue;
            }
            boolean priority = isMarked(p, e, now) || (e instanceof Mob m && m.getTarget() == p);
            double score = priority ? d - 10000.0D : d;
            if (score < bestScore) {
                best = e;
                bestScore = score;
            }
        }
        return best;
    }

    // Lazerin/carpmanin vurabilecegi hedef mi? (bize dost olanlara ve oyuncunun kendisine asla)
    private static boolean isValidTarget(ServerPlayer p, LivingEntity e, long now) {
        if (e == p || !e.isAlive() || e.isSpectator() || e.isInvulnerable()) {
            return false;
        }
        if (e instanceof ArmorStand) {
            return false;
        }
        if (e instanceof OwnableEntity oe && p.getUUID().equals(oe.getOwnerUUID())) {
            return false;
        }
        if (e.isAlliedTo(p)) {
            return false;
        }
        if (e instanceof Player other && (other.isCreative() || other.isSpectator())) {
            return false;
        }
        if (isMarked(p, e, now)) {
            return true;
        }
        if (e instanceof Mob m && m.getTarget() == p) {
            return true;
        }
        if (e instanceof Player) {
            return false; // oyunculara sadece vurdugumuz ya da bize vuranlar
        }
        // diger modlarin dusman yaratiklari da Enemy arayuzunu kullanir
        return e instanceof Enemy || e.getType().getCategory() == MobCategory.MONSTER;
    }

    private static boolean isMarked(ServerPlayer p, LivingEntity e, long now) {
        Map<UUID, Long> m = HUNT.get(p.getUUID());
        if (m == null) {
            return false;
        }
        Long until = m.get(e.getUUID());
        return until != null && until > now;
    }

    private static void mark(ServerPlayer p, LivingEntity target, long until) {
        Map<UUID, Long> m = HUNT.computeIfAbsent(p.getUUID(), k -> new HashMap<>());
        m.put(target.getUUID(), until);
        if (m.size() > 64) {
            long now = p.level().getGameTime();
            Iterator<Map.Entry<UUID, Long>> it = m.entrySet().iterator();
            while (it.hasNext()) {
                if (it.next().getValue() <= now) {
                    it.remove();
                }
            }
        }
    }

    // Oyuncunun vurdugu veya oyuncuya vuran herkes hedef olur
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) {
            return;
        }
        Entity attacker = event.getSource().getEntity();
        long until = victim.level().getGameTime() + HUNT_TICKS;
        if (attacker instanceof ServerPlayer sp && victim != sp) {
            mark(sp, victim, until);
        }
        if (victim instanceof ServerPlayer sp && attacker instanceof LivingEntity la && la != sp) {
            mark(sp, la, until);
        }
    }

    // ============================ Senkron ve kayit ============================
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            JetpackData.sync(sp);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            JetpackData.flush(sp);
            STATE.remove(sp.getUUID());
            LASER_CD.remove(sp.getUUID());
            HUNT.remove(sp.getUUID());
            JetpackData.invalidate(sp.getUUID());
        }
    }

    @SubscribeEvent
    public static void onSave(PlayerEvent.SaveToFile event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            JetpackData.flush(sp);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            JetpackData.sync(sp);
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            JetpackData.sync(sp);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer receiver && event.getTarget() instanceof ServerPlayer target) {
            JetpackData.syncTo(receiver, target);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        if (old.contains(JetpackData.KEY, 10)) {
            event.getEntity().getPersistentData().put(JetpackData.KEY, old.getCompound(JetpackData.KEY).copy());
        }
        JetpackData.invalidate(event.getEntity().getUUID());
    }

    // Oldugunde (envanteri korumuyorsa) jetpack yere duser
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        if (p.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            return;
        }
        ItemStack worn = JetpackData.getWorn(p);
        if (worn.isEmpty()) {
            return;
        }
        p.spawnAtLocation(worn.copy());
        JetpackData.setWorn(p, ItemStack.EMPTY);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        JetpackData.clearServer();
        STATE.clear();
        LASER_CD.clear();
        HUNT.clear();
    }
}
