package mrkartoshki.rawlands.client.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

public class AnimalGeoRenderer<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T, LivingEntityRenderState> {
    public AnimalGeoRenderer(EntityRendererProvider.Context context, EntityType<T> type, float shadow, float scale) {
        super(context, type);
        shadowRadius = shadow;
        withScale(scale);
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<LivingEntityRenderState> pass) {
        super.adjustRenderPose(pass);
        // Keep the authored ground plane at entity Y.
        pass.poseStack().translate(0, -0.01F, 0);
    }
}
