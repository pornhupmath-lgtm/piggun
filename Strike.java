package com.example.pigrailgun;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** ไทม์ไลน์การยิง 1 ครั้ง: ชาร์จ -> ยิงลำแสง -> คลื่นกระแทก -> จบคัทซีน */
final class Strike {
    static final int FIRE_TICK = 40;   // เริ่มยิง/ทำลาย
    static final int BEAM_END = 100;   // ลำแสงหายไป
    static final int END_TICK = 160;   // จบคัทซีน

    private final ServerLevel level;
    private final ServerPlayer shooter;
    private final Skill skill;
    private final BlockPos target;
    private int t = 0;

    Strike(ServerLevel level, ServerPlayer shooter, Skill skill, BlockPos target) {
        this.level = level;
        this.shooter = shooter;
        this.skill = skill;
        this.target = target;
    }

    /** @return true เมื่อจบ */
    boolean tick() {
        Vec3 tc = Vec3.atBottomCenterOf(target);
        if (t == 0) begin(tc);
        if (t < FIRE_TICK) charge(tc);
        if (t == FIRE_TICK) fire(tc);
        if (t >= FIRE_TICK && t < BEAM_END) beam(tc);
        if (t >= FIRE_TICK && t < FIRE_TICK + 40) shockwave(tc, t - FIRE_TICK);
        t++;
        return t >= END_TICK;
    }

    private void begin(Vec3 tc) {
        // หมูร้อง
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(),
                SoundEvents.PIG_AMBIENT, SoundSource.PLAYERS, 3f, 0.5f);
        sound(tc, SoundEvents.BEACON_ACTIVATE, 60f, 0.6f);

        // คัทซีน: ส่งให้คนยิงคนเดียว
        Vec3 h = new Vec3(shooter.getX() - tc.x, 0, shooter.getZ() - tc.z);
        h = h.lengthSqr() < 4 ? new Vec3(1, 0, 0) : h.normalize();
        ServerPlayNetworking.send(shooter, new CutscenePayload(
                skill.ordinal(), target.getX(), target.getY(), target.getZ(), (float) h.x, (float) h.z));

        // ล็อกตัวคนยิงระหว่างคัทซีน
        shooter.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, END_TICK, 255, false, false, false));
    }

    private void charge(Vec3 tc) {
        if (t == 20) sound(tc, SoundEvents.END_PORTAL_SPAWN, 80f, 0.7f);
        if (t % 2 != 0) return;
        // วงแหวนจากอวกาศหดเข้าหาแกนลำแสง
        double ringY = target.getY() + 200;
        double rr = 3 + 30 * (1.0 - (double) t / FIRE_TICK);
        for (int i = 0; i < 32; i++) {
            double a = i * Math.PI * 2 / 32 + t * 0.15;
            particle(skill.particle, tc.x + Math.cos(a) * rr, ringY, tc.z + Math.sin(a) * rr, 1, 0, 0, 0, 0);
            particle(ParticleTypes.END_ROD, tc.x + Math.cos(a) * rr * 0.5, ringY - 40, tc.z + Math.sin(a) * rr * 0.5, 1, 0, 0, 0, 0);
        }
    }

    private void fire(Vec3 tc) {
        sound(tc, SoundEvents.WARDEN_SONIC_BOOM, 120f, 0.5f);
        sound(tc, SoundEvents.LIGHTNING_BOLT_THUNDER, 150f, 0.6f);
        sound(tc, SoundEvents.ENDER_DRAGON_GROWL, 100f, 0.5f);
        particle(ParticleTypes.EXPLOSION_EMITTER, tc.x, tc.y + 1, tc.z, 8, skill.radius / 6.0, 1, skill.radius / 6.0, 0);

        damageEntities();
        StrikeManager.addEraser(new BlockEraser(level, target, skill));
    }

    private void damageEntities() {
        int cx = target.getX(), cy = target.getY(), cz = target.getZ();
        int r = skill.radius;
        AABB box = new AABB(cx - r, cy - skill.depth, cz - r, cx + r + 1, cy + BlockEraser.UP + 1, cz + r + 1);
        DamageSource src = level.damageSources().playerAttack(shooter);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> true)) {
            if (e == shooter) continue; // คนยิงไม่ตายจากลำแสงตัวเอง
            int dx = Mth.floor(e.getX()) - cx;
            int dz = Mth.floor(e.getZ()) - cz;
            int d = Math.max(0, cy - Mth.floor(e.getY()));
            if (skill.contains(dx, dz, d)) {
                e.hurtServer(level, src, Skill.DAMAGE);
            }
        }
    }

    private void beam(Vec3 tc) {
        double br = Mth.clamp(skill.radius / 8.0, 1.5, 14.0);
        double top = target.getY() + 500;
        for (double y = top; y >= target.getY(); y -= 5) {
            particle(skill.particle, tc.x, y, tc.z, 6, br, 0, br, 0.02);
            particle(ParticleTypes.END_ROD, tc.x, y, tc.z, 2, 0.3, 0, 0.3, 0);
        }
    }

    private void shockwave(Vec3 tc, int k) {
        double rad = skill.radius * (k / 40.0);
        int n = (int) Mth.clamp(24 + rad, 24, 160);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            particle(ParticleTypes.CLOUD, tc.x + Math.cos(a) * rad, tc.y + 1, tc.z + Math.sin(a) * rad, 1, 0, 0.5, 0, 0.05);
        }
    }

    /** ทุกคนที่อยู่ในรัศมี 700 บล็อกเห็นอนิเมชัน */
    private void particle(ParticleOptions p, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        for (ServerPlayer pl : level.players()) {
            if (pl.distanceToSqr(x, pl.getY(), z) < 700.0 * 700.0) {
                level.sendParticles(pl, p, true, true, x, y, z, count, dx, dy, dz, speed);
            }
        }
    }

    private void sound(Vec3 at, SoundEvent s, float vol, float pitch) {
        level.playSound(null, at.x, at.y, at.z, s, SoundSource.HOSTILE, vol, pitch);
    }
}
