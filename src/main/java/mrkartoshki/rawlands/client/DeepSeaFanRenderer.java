package mrkartoshki.rawlands.client;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import mrkartoshki.rawlands.block.DeepSeaFanBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.resources.Identifier;

final class DeepSeaFanRenderer extends GeoBlockRenderer<DeepSeaFanBlockEntity, BlockEntityRenderState> {
    private static final Identifier MODEL = Identifier.parse("rawlands:block/deep_sea_fan");
    private static final Identifier TEXTURE = Identifier.parse("rawlands:textures/block/deep_sea_fan.png");

    DeepSeaFanRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new GeoModel<DeepSeaFanBlockEntity>() {
            @Override
            public Identifier getModelResource(GeoRenderState state) {
                return MODEL;
            }

            @Override
            public Identifier getTextureResource(GeoRenderState state) {
                return TEXTURE;
            }

            @Override
            public Identifier getAnimationResource(DeepSeaFanBlockEntity fan) {
                return MODEL;
            }
        });
    }
}
