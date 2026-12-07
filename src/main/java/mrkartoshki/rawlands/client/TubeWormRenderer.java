package mrkartoshki.rawlands.client;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import mrkartoshki.rawlands.block.TubeWormBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.resources.Identifier;

final class TubeWormRenderer extends GeoBlockRenderer<TubeWormBlockEntity, BlockEntityRenderState> {
    private static final DataTicket<Boolean> TALL = DataTicket.create("rawlands:tall_tube_worm", Boolean.class);
    private static final Identifier SHORT_MODEL = Identifier.parse("rawlands:block/tube_worm_colony");
    private static final Identifier TALL_MODEL = Identifier.parse("rawlands:block/tall_tube_worm_colony");
    private static final Identifier SHORT_TEXTURE = Identifier.parse("rawlands:textures/block/tube_worm_colony.png");
    private static final Identifier TALL_TEXTURE = Identifier.parse("rawlands:textures/block/tall_tube_worm_colony.png");

    TubeWormRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new GeoModel<TubeWormBlockEntity>() {
            @Override
            public Identifier getModelResource(GeoRenderState state) {
                return state.getOrDefaultGeckolibData(TALL, false) ? TALL_MODEL : SHORT_MODEL;
            }

            @Override
            public Identifier getTextureResource(GeoRenderState state) {
                return state.getOrDefaultGeckolibData(TALL, false) ? TALL_TEXTURE : SHORT_TEXTURE;
            }

            @Override
            public Identifier getAnimationResource(TubeWormBlockEntity colony) {
                return colony.tall() ? TALL_MODEL : SHORT_MODEL;
            }
        });
    }

    @Override
    public void addRenderData(TubeWormBlockEntity colony, Void related, BlockEntityRenderState state, float partialTick) {
        state.addGeckolibData(TALL, colony.tall());
    }
}
