package mrkartoshki.rawlands.mixin;

import java.util.List;
import java.util.Set;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import mrkartoshki.rawlands.world.feature.HollowFallenLogs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.FallenTreeFeature;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FallenTreeFeature.class)
abstract class FallenTreeFeatureMixin {
    @WrapOperation(method = "placeFallenLog", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/feature/FallenTreeFeature;decorateLogs(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/util/RandomSource;Ljava/util/Set;Ljava/util/List;)V"))
    private void rawlands$hollowFallenTrunk(FallenTreeFeature feature, WorldGenLevel level, RandomSource random,
                                           Set<BlockPos> logs, List<TreeDecorator> decorators, Operation<Void> original,
                                           @Local(argsOnly = true) Direction direction) {
        original.call(feature, level, random, logs, decorators);
        HollowFallenLogs.convert(level, random, logs, direction);
    }
}
