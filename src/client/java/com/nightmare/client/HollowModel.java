package com.nightmare.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class HollowModel extends EntityModel<HollowState> {
	private final ModelPart head;
	private final ModelPart armLeft;
	private final ModelPart armRight;
	private final ModelPart legLeft;
	private final ModelPart legRight;

	public HollowModel(ModelPart root) {
		super(root);
		head = root.getChild("head");
		armLeft = root.getChild("arm_l");
		armRight = root.getChild("arm_r");
		legLeft = root.getChild("leg_l");
		legRight = root.getChild("leg_r");
	}

	public static LayerDefinition mesh() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -10F, -4F, 8F, 10F, 8F).texOffs(40, 40).addBox(-9F, -14F, 0F, 6F, 1F, 1F).texOffs(60, 40).addBox(-9F, -19F, 0F, 1F, 6F, 1F).texOffs(70, 40).addBox(3F, -13F, 0F, 7F, 1F, 1F).texOffs(90, 40).addBox(9F, -20F, 0F, 1F, 8F, 1F).texOffs(100, 40).addBox(6F, -17F, 0F, 1F, 4F, 1F),
				PartPose.offsetAndRotation(0F, -16F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 50).addBox(-5F, 0F, -3F, 10F, 18F, 6F).texOffs(40, 60).addBox(-6F, 18F, -4F, 12F, 6F, 8F),
				PartPose.offsetAndRotation(0F, -16F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(90, 60).addBox(-1.5F, 0F, -1.5F, 3F, 29F, 3F).texOffs(104, 60).addBox(-2F, 29F, -1F, 1F, 6F, 1F).texOffs(110, 60).addBox(1F, 29F, -1F, 1F, 8F, 1F),
				PartPose.offsetAndRotation(-6.5F, -15F, 0F, 0F, 0F, 0.08F));
		root.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(90, 60).addBox(-1.5F, 0F, -1.5F, 3F, 29F, 3F).texOffs(110, 60).addBox(-2F, 29F, -1F, 1F, 8F, 1F).texOffs(104, 60).addBox(1F, 29F, -1F, 1F, 6F, 1F),
				PartPose.offsetAndRotation(6.5F, -15F, 0F, 0F, 0F, -0.08F));
		root.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(0, 90).addBox(-1.5F, 0F, -1.5F, 3F, 17F, 3F),
				PartPose.offsetAndRotation(-2.5F, 7F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(16, 90).addBox(-1.5F, 0F, -1.5F, 3F, 17F, 3F),
				PartPose.offsetAndRotation(2.5F, 7F, 0F, 0F, 0F, 0F));
		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(HollowState state) {
		super.setupAnim(state);
		float walk = state.walkAnimationPos * 0.6F;
		float power = state.walkAnimationSpeed;
		head.yRot += state.yRot * Mth.DEG_TO_RAD;
		head.zRot += Mth.sin(state.ageInTicks * 0.09F) > 0.9F ? Mth.sin(state.ageInTicks * 2.8F) * 0.7F : 0.25F;
		armLeft.xRot += Mth.cos(walk) * power - power * 1.2F;
		armRight.xRot += -Mth.cos(walk) * power - power * 1.2F;
		legLeft.xRot += Mth.cos(walk) * power;
		legRight.xRot -= Mth.cos(walk) * power;
	}
}
