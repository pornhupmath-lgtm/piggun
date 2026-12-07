package com.example.pigrailgun;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/** ฝั่งผู้เล่น: (1) ซูมเมื่อส่อง  (2) คัทซีนกล้องที่เห็นเฉพาะคนยิง */
public class PigRailgunClient implements ClientModInitializer {
    private static final int SCOPE_FOV = 30; // ค่าต่ำสุดของสไลเดอร์ FOV = ซูมสุด
    private static final int CUTSCENE_TICKS = Strike.END_TICK;

    private Integer savedFov;

    private boolean cutscene;
    private int ct;
    private ArmorStand cam;
    private Entity savedCamera;
    private boolean savedHideGui;
    private CameraType savedType;
    private Vec3 targetPos;
    private double hx, hz, baseHeight;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(CutscenePayload.TYPE,
                (payload, context) -> startCutscene(Minecraft.getInstance(), payload));
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            endCutscene(mc);
            restoreFov(mc);
        });
    }

    // ---------------- ส่อง ----------------
    private void onTick(Minecraft mc) {
        if (cutscene) {
            tickCutscene(mc);
            return;
        }
        boolean scoping = mc.player != null && mc.player.isUsingItem()
                && mc.player.getUseItem().getItem() instanceof PigRailgunItem
                && mc.options.getCameraType().isFirstPerson();
        if (scoping) {
            if (savedFov == null) savedFov = mc.options.fov().get();
            mc.options.fov().set(SCOPE_FOV);
        } else {
            restoreFov(mc);
        }
    }

    private void restoreFov(Minecraft mc) {
        if (savedFov != null) {
            mc.options.fov().set(savedFov);
            savedFov = null;
        }
    }

    // ---------------- คัทซีน ----------------
    private void startCutscene(Minecraft mc, CutscenePayload p) {
        if (mc.level == null || mc.player == null) return;
        restoreFov(mc);
        endCutscene(mc);

        targetPos = new Vec3(p.x() + 0.5, p.y(), p.z() + 0.5);
        hx = p.hx();
        hz = p.hz();
        baseHeight = 60;
        for (int i = 0; i < 40; i++) { // ยกกล้องขึ้นให้พ้นภูเขา
            var bp = net.minecraft.core.BlockPos.containing(targetPos.x + hx * 120, targetPos.y + baseHeight, targetPos.z + hz * 120);
            if (!mc.level.hasChunkAt(bp) || mc.level.getBlockState(bp).isAir()) break;
            baseHeight += 4;
        }

        cam = new ArmorStand(mc.level, targetPos.x, targetPos.y + baseHeight, targetPos.z);
        cam.setInvisible(true);
        savedCamera = mc.getCameraEntity();
        savedHideGui = mc.options.hideGui;
        savedType = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.options.hideGui = true;
        mc.setCameraEntity(cam);
        cutscene = true;
        ct = 0;
        placeCamera(true);
    }

    private void tickCutscene(Minecraft mc) {
        if (mc.level == null || mc.player == null || ct >= CUTSCENE_TICKS) {
            endCutscene(mc);
            return;
        }
        ct++;
        placeCamera(false);
    }

    private void placeCamera(boolean snap) {
        double k = Mth.clamp((ct - Strike.FIRE_TICK) / 60.0, 0, 1);
        k = k * k * (3 - 2 * k); // ease in-out
        double dist = Mth.lerp(k, 120, 75);
        double height = Mth.lerp(k, baseHeight, baseHeight * 0.6);
        double ang = Math.toRadians(ct * 0.5); // หมุนรอบเป้าหมายช้าๆ
        double ox = hx * Math.cos(ang) - hz * Math.sin(ang);
        double oz = hx * Math.sin(ang) + hz * Math.cos(ang);

        double x = targetPos.x + ox * dist;
        double y = targetPos.y + height;
        double z = targetPos.z + oz * dist;

        // จอสั่นตอนลำแสงกระแทก
        int since = ct - Strike.FIRE_TICK;
        if (since >= 0 && since < 35) {
            double amp = (1.0 - since / 35.0) * 0.8;
            x += (Math.random() - 0.5) * amp;
            y += (Math.random() - 0.5) * amp;
            z += (Math.random() - 0.5) * amp;
        }

        double dx = targetPos.x - x, dy = (targetPos.y + 10) - y, dz = targetPos.z - z;
        float yaw = (float) (Mth.atan2(-dx, dz) * 57.29577951308232);
        float pitch = (float) (-(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 57.29577951308232));

        if (!snap) { // เก็บค่าเก่าไว้ให้กล้องเนียน (interpolate)
            cam.xo = cam.getX();
            cam.yo = cam.getY();
            cam.zo = cam.getZ();
            cam.yRotO = cam.getYRot();
            cam.xRotO = cam.getXRot();
            cam.yHeadRotO = cam.yHeadRot;
        }
        cam.setPos(x, y, z);
        cam.setYRot(yaw);
        cam.setXRot(pitch);
        cam.setYHeadRot(yaw);
        if (snap) {
            cam.xo = x; cam.yo = y; cam.zo = z;
            cam.yRotO = yaw; cam.xRotO = pitch; cam.yHeadRotO = yaw;
        }
    }

    private void endCutscene(Minecraft mc) {
        if (!cutscene) return;
        cutscene = false;
        mc.setCameraEntity(savedCamera != null ? savedCamera : mc.player);
        mc.options.hideGui = savedHideGui;
        if (savedType != null) mc.options.setCameraType(savedType);
        cam = null;
        savedCamera = null;
    }
}
