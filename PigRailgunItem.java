package com.example.pigrailgun;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * ปืนหมู
 *  - ค้างคลิกขวา = ส่อง (ซูมบนฝั่งไคลเอนต์) ; ปล่อย = ยิง
 *  - Shift + คลิกขวา = สลับสกิล 1-8
 *  - ไม่มี cooldown ไม่มีจำกัดเวลา ยิงได้ไม่จำกัด
 */
public class PigRailgunItem extends Item {
    /** ระยะเก็บต่อรอบของการยิงเรย์ (ไม่มีเพดานระยะ หยุดเมื่อออกนอกชังค์ที่โหลด) */
    private static final double SEG = 64.0;
    private static final int MAX_SEGMENTS = 4000; // ~256,000 บล็อก

    public PigRailgunItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) {
                int n = StrikeManager.cycle(player.getUUID());
                Skill s = Skill.byIndex(n);
                player.displayClientMessage(Component.translatable("msg.pigrailgun.selected",
                        n + 1, s.title(), s.width, s.depth), true);
            }
            return InteractionResult.SUCCESS;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.SPYGLASS;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (level.isClientSide() || !(level instanceof ServerLevel sl) || !(entity instanceof ServerPlayer sp)) return false;
        int used = getUseDuration(stack, entity) - timeLeft;
        if (used < 10) return false; // ต้องเล็งอย่างน้อย 0.5 วินาที

        BlockPos target = findTarget(sl, sp);
        if (target == null) {
            sp.displayClientMessage(Component.translatable("msg.pigrailgun.no_target"), true);
            return false;
        }
        Skill skill = Skill.byIndex(StrikeManager.getSelected(sp.getUUID()));
        StrikeManager.start(sp, sl, target, skill);
        return true;
    }

    /** ยิงเรย์ตามสายตาแบบไม่จำกัดระยะ (ภายในชังค์ที่โหลดอยู่) */
    private static BlockPos findTarget(ServerLevel level, Player p) {
        Vec3 dir = p.getViewVector(1.0f);
        Vec3 cur = p.getEyePosition();
        for (int i = 0; i < MAX_SEGMENTS; i++) {
            Vec3 to = cur.add(dir.scale(SEG));
            BlockPos end = BlockPos.containing(to);
            if (!level.hasChunkAt(end) || to.y > level.getMaxY() + 64 || to.y < level.getMinY() - 64) return null;
            BlockHitResult hit = level.clip(new ClipContext(cur, to,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (hit.getType() == HitResult.Type.BLOCK) return hit.getBlockPos();
            cur = to;
        }
        return null;
    }
}
