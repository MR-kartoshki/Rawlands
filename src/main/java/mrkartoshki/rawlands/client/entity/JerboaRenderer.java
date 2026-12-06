package mrkartoshki.rawlands.client.entity;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import mrkartoshki.rawlands.entity.Jerboa;
import mrkartoshki.rawlands.entity.ModEntityTypes;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class JerboaRenderer extends AnimalGeoRenderer<Jerboa> {
    private static final DataTicket<Float> PHYSICS_ARC = DataTicket.create("rawlands:jerboa_physics_arc", Float.class);

    public JerboaRenderer(EntityRendererProvider.Context context) {
        super(context, ModEntityTypes.JERBOA, 0.16F, 1);
    }

    @Override
    public void addRenderData(Jerboa jerboa, Void related, LivingEntityRenderState state, float partialTick) {
        super.addRenderData(jerboa, related, state, partialTick);
        state.addGeckolibData(PHYSICS_ARC, jerboa.physicsArc(partialTick));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots snapshots) {
        float arc = pass.renderState().getOrDefaultGeckolibData(PHYSICS_ARC, 0F);
        if (arc != 0) snapshots.ifPresent("body", body -> body.setTranslateY(body.getTranslateY() - arc));
    }
}
