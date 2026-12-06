package mrkartoshki.rawlands.client.entity;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.layer.builtin.BlockAndItemGeoLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import mrkartoshki.rawlands.entity.ModEntityTypes;
import mrkartoshki.rawlands.entity.Raven;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;

import java.util.List;

public final class RavenRenderer extends AnimalGeoRenderer<Raven> {
    public RavenRenderer(EntityRendererProvider.Context context) {
        super(context, ModEntityTypes.RAVEN, 0.24F, 1);
        withRenderLayer(new BeakLayer(context));
    }

    private final class BeakLayer extends BlockAndItemGeoLayer<Raven, Void, LivingEntityRenderState> {
        private BeakLayer(EntityRendererProvider.Context context) {
            super(context, RavenRenderer.this);
        }

        @Override
        public void addRenderData(Raven raven, Void related, LivingEntityRenderState state, float partialTick) {
            state.addGeckolibData(CONTENTS, getRelevantBones(raven, related, state, partialTick));
        }

        @Override
        protected List<RenderData> getRelevantBones(Raven raven, Void related, LivingEntityRenderState state, float partialTick) {
            if (raven.beakFood().isEmpty()) return List.of();

            ItemStackRenderState model = new ItemStackRenderState();
            itemModelResolver.updateForLiving(model, raven.beakFood(), ItemDisplayContext.FIXED, raven);
            return List.of(RenderData.item("upper_beak", ItemDisplayContext.FIXED, model));
        }

        @Override
        protected void submitItemStackRender(PoseStack pose, GeoBone bone, ItemStackRenderState model,
                                              ItemDisplayContext context, LivingEntityRenderState state,
                                              SubmitNodeCollector collector, int light) {
            pose.pushPose();
            pose.translate(0, -0.36F / 16, -2.10F / 16);
            pose.scale(0.125F, 0.125F, 0.125F);
            super.submitItemStackRender(pose, bone, model, context, state, collector, light);
            pose.popPose();
        }
    }
}
