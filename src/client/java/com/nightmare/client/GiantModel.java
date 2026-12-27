package com.nightmare.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class GiantModel extends EntityModel<GiantState> {
	private final ModelPart head;
	private final ModelPart body;
	private final ModelPart armLeft;
	private final ModelPart armRight;
	private final ModelPart legLeft;
	private final ModelPart legRight;

	public GiantModel(ModelPart root) {
		super(root);
		head = root.getChild("head");
		body = root.getChild("body");
		armLeft = root.getChild("arm_l");
		armRight = root.getChild("arm_r");
		legLeft = root.getChild("leg_l");
		legRight = root.getChild("leg_r");
	}

	public static LayerDefinition mesh() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-5F, -10F, -5F, 10F, 10F, 10F),
				PartPose.offsetAndRotation(0F, -18F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 40).addBox(-6F, 0F, -3F, 12F, 18F, 6F),
				PartPose.offsetAndRotation(0F, -18F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(60, 40).addBox(-2F, 0F, -2F, 4F, 32F, 4F).texOffs(90, 40).addBox(-3F, 32F, -1F, 1F, 6F, 1F).texOffs(96, 40).addBox(2F, 32F, -1F, 1F, 6F, 1F),
				PartPose.offsetAndRotation(-8F, -17F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(60, 40).addBox(-2F, 0F, -2F, 4F, 32F, 4F).texOffs(90, 40).addBox(-3F, 32F, -1F, 1F, 6F, 1F).texOffs(96, 40).addBox(2F, 32F, -1F, 1F, 6F, 1F),
				PartPose.offsetAndRotation(8F, -17F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(0, 80).addBox(-2.5F, 0F, -2.5F, 5F, 24F, 5F),
				PartPose.offsetAndRotation(-3F, 0F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(30, 80).addBox(-2.5F, 0F, -2.5F, 5F, 24F, 5F),
				PartPose.offsetAndRotation(3F, 0F, 0F, 0F, 0F, 0F));
		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(GiantState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		if (!state.chasing) {
			// Standing far off, waving slowly, head tilted.
			armRight.zRot -= 2.6F + Mth.sin(age * 0.18F) * 0.5F;
			head.zRot += 0.35F;
			return;
		}
		// A broken, loping run: uneven legs, flailing arms, rolling head.
		float walk = age * 0.9F;
		legLeft.xRot += Mth.sin(walk) * 1.4F;
		legRight.xRot += Mth.sin(walk * 1.0F + 2.2F) * 0.9F;
		armLeft.xRot += -1.6F + Mth.sin(walk * 1.7F) * 1.5F;
		armRight.xRot += Mth.sin(walk * 1.3F + 1.0F) * 2.2F;
		armLeft.zRot += 0.5F + Mth.sin(walk * 0.7F) * 0.4F;
		armRight.zRot -= 0.5F;
		body.xRot += 0.35F;
		head.z -= 6.0F;
		head.y += 2.0F;
		head.zRot += Mth.sin(age * 1.9F) * 0.7F;
	}
}
