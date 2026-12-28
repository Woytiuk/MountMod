package com.example.mountmod.client;

import com.example.mountmod.MountMod;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.animal.ghast.HappyGhastModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.MeshTransformer;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.HappyGhastRenderer;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HappyGhastRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.equipment.EquipmentAssets;

/** Elytra wings laid flat, with a tail, on a happy ghast whose harness was combined with an elytra. */
final class GhastWingsLayer extends RenderLayer<HappyGhastRenderState, HappyGhastModel> {
    static final ModelLayerLocation LOCATION = new ModelLayerLocation(Identifier.fromNamespaceAndPath(MountMod.MODID, "ghast_wings"), "main");
    private static final float QUARTER = (float) (Math.PI / 2);

    private final EquipmentLayerRenderer equipmentRenderer;
    private final WingsModel model;

    GhastWingsLayer(HappyGhastRenderer renderer, EquipmentLayerRenderer equipmentRenderer, ModelPart root) {
        super(renderer);
        this.equipmentRenderer = equipmentRenderer;
        this.model = new WingsModel(root);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // The same boxes as the vanilla elytra, so its texture fits.
        CubeListBuilder left = CubeListBuilder.create().texOffs(22, 0).addBox(-10, 0, 0, 10, 20, 2);
        CubeListBuilder right = CubeListBuilder.create().texOffs(22, 0).mirror().addBox(0, 0, 0, 10, 20, 2);
        root.addOrReplaceChild("left_wing", left, PartPose.offsetAndRotation(8, 15, -5, QUARTER, QUARTER, -0.1F));
        root.addOrReplaceChild("right_wing", right, PartPose.offsetAndRotation(-8, 15, -5, QUARTER, -QUARTER, 0.1F));
        root.addOrReplaceChild("left_tail", left, PartPose.offsetAndRotation(0, 11, 8, QUARTER, QUARTER, 0).withScale(0.45F));
        root.addOrReplaceChild("right_tail", right, PartPose.offsetAndRotation(0, 11, 8, QUARTER, -QUARTER, 0).withScale(0.45F));
        root.addOrReplaceChild("fin", left, PartPose.offsetAndRotation(0.45F, 11, 8, (float) Math.PI, QUARTER, 0).withScale(0.45F));
        return LayerDefinition.create(mesh, 64, 32).apply(MeshTransformer.scaling(4));
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, HappyGhastRenderState state, float yRot, float xRot) {
        if (!state.isBaby && state.bodyItem.has(MountMod.WINGED.get())) {
            equipmentRenderer.renderLayers(EquipmentClientInfo.LayerType.WINGS, EquipmentAssets.ELYTRA, model, state, state.bodyItem,
                    poseStack, collector, lightCoords, state.outlineColor);
        }
    }

    private static final class WingsModel extends EntityModel<HappyGhastRenderState> {
        WingsModel(ModelPart root) {
            super(root);
        }
    }
}
