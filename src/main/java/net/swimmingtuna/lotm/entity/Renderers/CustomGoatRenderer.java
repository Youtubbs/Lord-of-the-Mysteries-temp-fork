package net.swimmingtuna.lotm.entity.Renderers;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.GoatRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.goat.Goat;
import net.swimmingtuna.lotm.LOTM;

public class CustomGoatRenderer extends GoatRenderer {
    private static final ResourceLocation NORMAL_GOAT = new ResourceLocation("minecraft", "textures/entity/goat/goat.png");
    private static final ResourceLocation SHEARED_GOAT = new ResourceLocation(LOTM.MOD_ID, "textures/entity/goat.png");

    public CustomGoatRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Goat goat) {
        if (goat.getPersistentData().getBoolean("hasBeenSheared")) {
            return SHEARED_GOAT;
        }
        return NORMAL_GOAT;
    }
}
