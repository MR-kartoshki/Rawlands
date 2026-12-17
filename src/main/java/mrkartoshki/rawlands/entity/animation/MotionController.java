package mrkartoshki.rawlands.entity.animation;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.loading.math.MolangQueries;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

import java.util.function.BiFunction;

public final class MotionController<T extends GeoEntity> extends AnimationController<T> {
    private final BiFunction<T, GeoRenderState, Sample> sampleMotion;

    public MotionController(BiFunction<T, GeoRenderState, Sample> sampleMotion) {
        super("motion", 3, test -> test.setAndContinue(sampleMotion.apply(test.animatable(), test.renderState()).animation()));
        this.sampleMotion = sampleMotion;
    }

    @Override
    public ControllerState extractControllerState(T entity, GeoRenderState state, AnimatableManager<T> manager,
                                                  MolangQueries.Actor<T> actor, GeoModel<T> model) {
        ControllerState frame = super.extractControllerState(entity, state, manager, actor, model);
        if (frame == null) return null;

        var point = frame.animationPoint();
        double seconds = sampleMotion.apply(entity, state).seconds();
        if (point.loopType() == LoopType.LOOP) seconds %= point.animation().length();

        // GeckoLib blends the poses while the entity supplies the animation clock.
        animationPoint = point.createNext(seconds, frame.easingOverride());
        return new ControllerState(animationPoint, frame.prevAnimationPoint(), frame.transitionTime(),
            frame.transitionTicks(), frame.stage(), frame.additive(), frame.easingOverride(), state, frame.queryValues());
    }

    public record Sample(RawAnimation animation, double seconds) {}
}
