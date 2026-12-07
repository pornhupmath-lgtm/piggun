package com.example.pigrailgun;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;

/** 8 สกิล: width = เส้นผ่านศูนย์กลาง (50-300), depth = ความลึก (10-500). ทุกสกิลดาเมจ 5000 */
public enum Skill {
    NEEDLE (50, 500, Shape.CYLINDER, ParticleTypes.END_ROD),
    PILLAR (80, 300, Shape.CYLINDER, ParticleTypes.SOUL_FIRE_FLAME),
    CRATER (300, 10, Shape.CYLINDER, ParticleTypes.FLAME),
    BOWL   (150, 75, Shape.BOWL,     ParticleTypes.ELECTRIC_SPARK),
    CROSS  (120, 200, Shape.CROSS,   ParticleTypes.WITCH),
    SQUARE (200, 100, Shape.SQUARE,  ParticleTypes.GLOW),
    RING   (300, 40, Shape.RING,     ParticleTypes.SCULK_SOUL),
    CONE   (250, 500, Shape.CONE,    ParticleTypes.FIREWORK);

    public static final float DAMAGE = 5000f;

    public enum Shape { CYLINDER, BOWL, CROSS, SQUARE, RING, CONE }

    public final int width, depth, radius;
    public final Shape shape;
    public final ParticleOptions particle;

    Skill(int width, int depth, Shape shape, ParticleOptions particle) {
        this.width = width;
        this.depth = depth;
        this.radius = width / 2;
        this.shape = shape;
        this.particle = particle;
    }

    public Component title() {
        return Component.translatable("skill.pigrailgun." + ordinal());
    }

    public static Skill byIndex(int i) {
        Skill[] v = values();
        return v[Math.floorMod(i, v.length)];
    }

    /** dx,dz = ระยะจากจุดศูนย์กลาง, d = ความลึกจากผิวที่ยิงโดน (0 = ผิว) */
    public boolean contains(int dx, int dz, int d) {
        long r2 = (long) radius * radius;
        long dist2 = (long) dx * dx + (long) dz * dz;
        return switch (shape) {
            case CYLINDER -> dist2 <= r2;
            case BOWL -> {
                double t = (d + 0.5) / depth;
                yield (double) dist2 / r2 + t * t <= 1.0;
            }
            case CROSS -> {
                int arm = Math.max(2, radius / 5);
                yield Math.abs(dx) <= radius && Math.abs(dz) <= radius
                        && (Math.abs(dx) <= arm || Math.abs(dz) <= arm);
            }
            case SQUARE -> Math.abs(dx) <= radius && Math.abs(dz) <= radius;
            case RING -> {
                double in = radius * 0.6;
                yield dist2 <= r2 && dist2 >= in * in;
            }
            case CONE -> {
                double cr = Math.max(4.0, radius * (1.0 - (double) d / depth));
                yield dist2 <= cr * cr;
            }
        };
    }
}
