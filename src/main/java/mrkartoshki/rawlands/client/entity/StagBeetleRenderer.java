package mrkartoshki.rawlands.client.entity;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import mrkartoshki.rawlands.entity.StagBeetle;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class StagBeetleRenderer extends GeoEntityRenderer<StagBeetle, LivingEntityRenderState> {
    private static final DataTicket<Boolean> FEMALE = DataTicket.create("rawlands:beetle_female", Boolean.class);
    private static final DataTicket<Boolean> ATTACHED = DataTicket.create("rawlands:beetle_attached", Boolean.class);
    private static final DataTicket<Quaternionf> FRAME = DataTicket.create("rawlands:beetle_frame", Quaternionf.class);
    private static final DataTicket<Float> CONTACT_OFFSET = DataTicket.create("rawlands:beetle_contact_offset", Float.class);
    private static final DataTicket<BeetleFeet.Contact> FOOT_CONTACT = DataTicket.create("rawlands:beetle_foot_contact", BeetleFeet.Contact.class);
    private static final Identifier MALE_MODEL = Identifier.parse("rawlands:entity/stag_beetle_male");
    private static final Identifier FEMALE_MODEL = Identifier.parse("rawlands:entity/stag_beetle_female");
    private static final Identifier MALE_TEXTURE = Identifier.parse("rawlands:textures/entity/stag_beetle_male.png");
    private static final Identifier FEMALE_TEXTURE = Identifier.parse("rawlands:textures/entity/stag_beetle_female.png");

    public StagBeetleRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoModel<>() {
            @Override
            public Identifier getModelResource(GeoRenderState state) {
                return state.getOrDefaultGeckolibData(FEMALE, false) ? FEMALE_MODEL : MALE_MODEL;
            }

            @Override
            public Identifier getTextureResource(GeoRenderState state) {
                return state.getOrDefaultGeckolibData(FEMALE, false) ? FEMALE_TEXTURE : MALE_TEXTURE;
            }

            @Override
            public Identifier getAnimationResource(StagBeetle beetle) {
                return beetle.isFemale() ? FEMALE_MODEL : MALE_MODEL;
            }
        });
    }

    private final java.util.Map<StagBeetle, BeetleFeet.Stance> stances = new java.util.WeakHashMap<>();

    @Override
    public void addRenderData(StagBeetle beetle, Void related, LivingEntityRenderState state, float partialTick) {
        super.addRenderData(beetle, related, state, partialTick);
        state.addGeckolibData(FEMALE, beetle.isFemale());
        state.addGeckolibData(ATTACHED, beetle.isAttached());
        Quaternionf frame = beetle.renderFrame(partialTick);
        state.addGeckolibData(FRAME, frame);
        state.addGeckolibData(CONTACT_OFFSET, beetle.contactOffset());
        int planted = beetle.plantedFeet(partialTick);
        if ((beetle.isAttached() || beetle.onGround()) && planted != 0) {
            Vec3 root = beetle.getPosition(partialTick);
            if (beetle.isAttached()) {
                Vector3f offset = frame.transform(new Vector3f(0, -beetle.contactOffset(), 0));
                root = root.add(offset.x, 0.079 + offset.y, offset.z);
            }
            BeetleFeet.Stance stance = stances.computeIfAbsent(beetle, ignored -> new BeetleFeet.Stance());
            state.addGeckolibData(FOOT_CONTACT, new BeetleFeet.Contact(beetle.level(), root, frame, planted,
                beetle.isFemale(), beetle.stridePhase(partialTick), beetle.stanceDuty(), stance));
        } else {
            stances.remove(beetle);
        }
    }

    @Override
    public RenderType getRenderType(LivingEntityRenderState state, Identifier texture) {
        return RenderTypes.entityTranslucent(texture);
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<LivingEntityRenderState> pass) {
        var pose = pass.poseStack();
        Quaternionf frame = pass.renderState().getGeckolibData(FRAME);
        boolean attached = pass.renderState().getOrDefaultGeckolibData(ATTACHED, false);
        if (attached) pose.translate(0, 0.079, 0);
        if (frame != null) pose.rotate(frame);
        if (attached) pose.translate(0, -pass.renderState().getOrDefaultGeckolibData(CONTACT_OFFSET, 0.091F), 0);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots snapshots) {
        BeetleFeet.Contact contact = pass.renderState().getGeckolibData(FOOT_CONTACT);
        if (contact != null) BeetleFeet.align(snapshots, contact);
    }
}
