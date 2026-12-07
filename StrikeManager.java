package com.example.pigrailgun;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class StrikeManager {
    /** จำนวนบล็อกที่ลบต่อ tick ต่อการยิง 1 ครั้ง (ปรับได้ ถ้าเซิร์ฟเวอร์แรงให้เพิ่ม) */
    public static final int BLOCKS_PER_TICK = 25000;

    private static final List<Strike> STRIKES = new ArrayList<>();
    private static final List<BlockEraser> ERASERS = new ArrayList<>();
    private static final Map<UUID, Integer> SELECTED = new HashMap<>();

    private StrikeManager() {}

    public static int getSelected(UUID id) { return SELECTED.getOrDefault(id, 0); }

    public static int cycle(UUID id) {
        int n = (getSelected(id) + 1) % Skill.values().length;
        SELECTED.put(id, n);
        return n;
    }

    public static void start(ServerPlayer p, ServerLevel level, BlockPos target, Skill skill) {
        STRIKES.add(new Strike(level, p, skill, target));
    }

    static void addEraser(BlockEraser e) { ERASERS.add(e); }

    public static void clear() {
        STRIKES.clear();
        ERASERS.clear();
    }

    public static void tick(MinecraftServer server) {
        for (Iterator<Strike> it = STRIKES.iterator(); it.hasNext(); ) {
            if (it.next().tick()) it.remove();
        }
        for (Iterator<BlockEraser> it = ERASERS.iterator(); it.hasNext(); ) {
            if (it.next().step(BLOCKS_PER_TICK)) it.remove();
        }
    }
}
