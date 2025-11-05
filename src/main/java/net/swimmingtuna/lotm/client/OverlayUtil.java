package net.swimmingtuna.lotm.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class OverlayUtil {
    protected static EntityHitResult getEntityHitResult(Player player, Vec3 start, Vec3 end) {
        EntityHitResult result = null;
        double closest = Double.MAX_VALUE;
        for (Entity entity : player.level().getEntities(player, player.getBoundingBox().expandTowards(player.getLookAngle().scale(10)).inflate(1))) {
            if (entity instanceof LivingEntity && entity.isPickable()) {
                Vec3 hitPos = entity.getBoundingBox().clip(start, end).orElse(null);
                if (hitPos != null) {
                    double dist = start.distanceToSqr(hitPos);
                    if (dist < closest) {
                        closest = dist;
                        result = new EntityHitResult(entity, hitPos);
                    }
                }
            }
        }
        return result;
    }

    protected static LivingEntity getEntityLookedAt(Player player, double distance) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle();
        Vec3 reachVec = eyePos.add(lookVec.scale(distance));

        EntityHitResult hitResult = getEntityHitResult(player, eyePos, reachVec);
        if (hitResult != null && hitResult.getEntity() instanceof LivingEntity living) {
            return living;
        }
        return null;
    }

    protected static ResourceLocation getEntitySkin(LivingEntity entity) {
        Minecraft mc = Minecraft.getInstance();

        if (entity instanceof Player player) {
            return mc.getSkinManager().getInsecureSkinLocation(player.getGameProfile());
        }

        var renderer = mc.getEntityRenderDispatcher().getRenderer(entity);
        try {
            return renderer.getTextureLocation(entity);
        } catch (Exception e) {
            return new ResourceLocation("minecraft", "textures/misc/unknown_pack.png");
        }
    }
}
