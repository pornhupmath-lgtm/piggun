package com.example.pigrailgun;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** ลบบล็อกทีละส่วนในแต่ละ tick (กันเซิร์ฟเวอร์ค้างเวลาทำลายเป็นล้านบล็อก) */
final class BlockEraser {
    /** ชั้นเหนือจุดที่ยิงโดนที่จะถูกลบด้วย (ต้นไม้/ตึก/เนินเขา) */
    static final int UP = 30;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private final ServerLevel level;
    private final int cx, cy, cz;
    private final Skill skill;
    private final int layers;
    private int layer = 0, ix, iz;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    BlockEraser(ServerLevel level, BlockPos center, Skill skill) {
        this.level = level;
        this.cx = center.getX();
        this.cy = center.getY();
        this.cz = center.getZ();
        this.skill = skill;
        this.layers = UP + skill.depth;
        this.ix = -skill.radius;
        this.iz = -skill.radius;
    }

    /** @return true เมื่อทำเสร็จทั้งหมด */
    boolean step(int budget) {
        int removed = 0, scanned = 0;
        int r = skill.radius;
        while (layer < layers) {
            int y = cy + UP - layer;
            int d = Math.max(0, cy - y);
            boolean yOk = y >= level.getMinY() && y <= level.getMaxY();
            while (ix <= r) {
                while (iz <= r) {
                    if (yOk && skill.contains(ix, iz, d)) {
                        pos.set(cx + ix, y, cz + iz);
                        if (level.hasChunkAt(pos)) {
                            BlockState s = level.getBlockState(pos);
                            if (!s.isAir() && s.getDestroySpeed(level, pos) >= 0f) {
                                level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
                                removed++;
                            }
                        }
                    }
                    iz++;
                    scanned++;
                    if (removed >= budget || scanned >= budget * 4) return false;
                }
                iz = -r;
                ix++;
            }
            ix = -r;
            layer++;
        }
        return true;
    }
}
