package com.example.mountmod;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The fire or frost ball of a happy ghast. It hurts creatures and leaves blocks alone. */
public class BreathBall extends Fireball {
    public static final ResourceKey<Enchantment> FIRE_BREATH = enchantment("fire_breath");
    public static final ResourceKey<Enchantment> FROST_BREATH = enchantment("frost_breath");
    public static final int COOLDOWN = 30;
    private static final double RANGE = 64;
    private static final float DAMAGE = 5;

    public BreathBall(EntityType<? extends BreathBall> type, Level level) {
        super(type, level);
    }

    private BreathBall(Player shooter, Vec3 position, Vec3 direction, Item item) {
        super(MountMod.BREATH_BALL.get(), shooter, direction, shooter.level());
        setPos(position);
        setDeltaMovement(direction.scale(1.5));
        setItem(new ItemStack(item));
    }

    private static ResourceKey<Enchantment> enchantment(String name) {
        return ResourceKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath(MountMod.MODID, name));
    }

    /** Does nothing unless the player steers a happy ghast whose harness has a breath that is ready. */
    public static void shoot(Player player) {
        if (!(player.getVehicle() instanceof HappyGhast ghast) || ghast.getControllingPassenger() != player) {
            return;
        }
        ItemStack harness = ghast.getItemBySlot(EquipmentSlot.BODY);
        boolean frost = has(player, harness, FROST_BREATH);
        if (!frost && !has(player, harness, FIRE_BREATH) || player.getCooldowns().isOnCooldown(harness)) {
            return;
        }
        player.getCooldowns().addCooldown(harness, COOLDOWN);

        // The ball starts at the ghast but flies to where the rider, who sits above it, is looking.
        Vec3 look = player.getLookAngle();
        Vec3 start = ghast.getBoundingBox().getCenter().add(look.scale(2.5));
        HitResult aim = ProjectileUtil.getHitResultOnViewVector(player, entity -> entity.canBeHitByProjectile() && !player.isPartOfSameEntityGraph(entity), RANGE);
        Vec3 toAim = aim.getLocation().subtract(start);
        Vec3 direction = toAim.dot(look) > 0 ? toAim.normalize() : look;
        player.level().addFreshEntity(new BreathBall(player, start, direction, frost ? Items.SNOWBALL : Items.FIRE_CHARGE));
        player.level().playSound(null, ghast, frost ? SoundEvents.SNOW_GOLEM_SHOOT : SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 1, 1);
    }

    private static boolean has(Player player, ItemStack stack, ResourceKey<Enchantment> enchantment) {
        return EnchantmentHelper.getItemEnchantmentLevel(player.registryAccess().getOrThrow(enchantment), stack) > 0;
    }

    private boolean isFrost() {
        return getItem().is(Items.SNOWBALL);
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        if (level() instanceof ServerLevel level) {
            Entity target = hitResult.getEntity();
            DamageSource source = isFrost()
                    ? new DamageSource(level.registryAccess().getOrThrow(DamageTypes.FREEZE), this, getOwner())
                    : damageSources().fireball(this, getOwner());
            if (!target.hurtServer(level, source, DAMAGE)) {
                return;
            }
            if (!isFrost()) {
                target.igniteForSeconds(5);
            } else if (target instanceof LivingEntity living) {
                // Burning creatures cannot freeze.
                living.clearFire();
                if (living.canFreeze()) {
                    // The effect alone needs 7 seconds to freeze its target; this way it only has to keep it frozen.
                    living.setTicksFrozen(living.getTicksRequiredToFreeze());
                    living.addEffect(new MobEffectInstance(MobEffects.FREEZING, 100), getOwner());
                }
            }
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(isFrost() ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME, getX(), getY(), getZ(), 20, 0.3, 0.3, 0.3, 0.05);
            discard();
        }
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return isFrost() ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME;
    }

    /** A burning projectile would set off TNT and light campfires. */
    @Override
    protected boolean shouldBurn() {
        return false;
    }
}
