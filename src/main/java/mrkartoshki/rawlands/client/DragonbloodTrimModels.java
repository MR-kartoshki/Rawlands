package mrkartoshki.rawlands.client;

import java.util.ArrayList;
import java.util.List;

import mrkartoshki.rawlands.Rawlands;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.SelectItemModel;
import net.minecraft.client.renderer.item.properties.select.TrimMaterialProperty;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.trim.TrimMaterial;

final class DragonbloodTrimModels {
    private static final ResourceKey<TrimMaterial> MATERIAL = ResourceKey.create(Registries.TRIM_MATERIAL,
        Identifier.fromNamespaceAndPath(Rawlands.MOD_ID, "dragonblood_resin"));
    private static final ResourceKey<TrimMaterial> VANILLA_RESIN = ResourceKey.create(Registries.TRIM_MATERIAL,
        Identifier.withDefaultNamespace("resin"));

    private DragonbloodTrimModels() {}

    static void register() {
        ModelLoadingPlugin.register(context -> context.modifyItemModelOnLoad().register(
            (item, modelContext) -> addTrim(item)));
    }

    @SuppressWarnings("unchecked")
    private static ClientItem addTrim(ClientItem item) {
        if (!(item.model() instanceof SelectItemModel.Unbaked select)
            || !(select.unbakedSwitch().property() instanceof TrimMaterialProperty property)) return item;

        var cases = (List<SelectItemModel.SwitchCase<ResourceKey<TrimMaterial>>>) (List<?>) select.unbakedSwitch().cases();
        if (cases.stream().anyMatch(entry -> entry.values().contains(MATERIAL))) return item;
        for (var entry : cases) {
            if (entry.values().contains(VANILLA_RESIN) && entry.model() instanceof CuboidItemModelWrapper.Unbaked model
                && model.model().getNamespace().equals("minecraft") && model.model().getPath().endsWith("_resin_trim")) {
                var replacement = Identifier.fromNamespaceAndPath(Rawlands.MOD_ID,
                    model.model().getPath().replace("_resin_trim", "_dragonblood_resin_trim"));
                var newModel = new CuboidItemModelWrapper.Unbaked(replacement, model.transformation(), model.tints());
                var extended = new ArrayList<>(cases);
                extended.add(new SelectItemModel.SwitchCase<>(List.of(MATERIAL), newModel));
                return new ClientItem(new SelectItemModel.Unbaked(select.transformation(),
                    new SelectItemModel.UnbakedSwitch<>(property, extended), select.fallback()),
                    item.properties(), item.registrySwapper());
            }
        }
        return item;
    }
}
