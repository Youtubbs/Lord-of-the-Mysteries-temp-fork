package net.swimmingtuna.lotm.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.NotNull;

public class BBCurtainParticle extends TextureSheetParticle {
    protected BBCurtainParticle(ClientLevel level, double xCoord, double yCoord, double zCoord, SpriteSet spriteSet, double xd, double yd, double zd) {
        super(level, xCoord, yCoord, zCoord, xd, yd, zd);

        this.lifetime = 100;
        this.gravity = 0f;
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.quadSize *= 12;
        this.pickSprite(spriteSet);
    }

    @Override
    public void tick() {
        super.tick();
        fadeOut();
    }

    private void fadeOut() {
        this.alpha = (-(1 / (float) lifetime) * age + 1);
    }

    @NotNull
    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public Provider(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        public Particle createParticle(@NotNull SimpleParticleType particleType, @NotNull ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            BBCurtainParticle bbCurtainParticle = new BBCurtainParticle(level, x, y, z, this.spriteSet, dx, dy, dz);
            bbCurtainParticle.setColor(1F, 1F, 1F);
            return bbCurtainParticle;
        }
    }
}