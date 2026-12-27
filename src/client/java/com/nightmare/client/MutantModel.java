package com.nightmare.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class MutantModel extends EntityModel<MutantState> {
	private final ModelPart root2;

	public MutantModel(ModelPart root) {
		super(root);
		this.root2 = root;
	}

	public static LayerDefinition mesh() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4F, -8F, -4F, 8F, 8F, 8F),
				PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(64, 0).addBox(-1.5F, -1F, -1.5F, 3F, 1F, 3F),
				PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 32).addBox(-4F, 0F, -2F, 8F, 12F, 4F),
				PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(40, 40).addBox(-2F, 0F, -2F, 4F, 12F, 4F),
				PartPose.offsetAndRotation(-6F, 0F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(40, 40).addBox(-2F, 0F, -2F, 4F, 12F, 4F),
				PartPose.offsetAndRotation(6F, 0F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(40, 40).addBox(-2F, 0F, -2F, 4F, 12F, 4F),
				PartPose.offsetAndRotation(-2F, 12F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(40, 40).addBox(-2F, 0F, -2F, 4F, 12F, 4F),
				PartPose.offsetAndRotation(2F, 12F, 0F, 0F, 0F, 0F));
		root.addOrReplaceChild("extra_0", CubeListBuilder.create().texOffs(64, 0).addBox(-1.5F, -16F, -1.5F, 3F, 16F, 3F).texOffs(0, 0).addBox(-4F, -24F, -4F, 8F, 8F, 8F),
				PartPose.offsetAndRotation(-3F, 1F, 1F, 0.1F, 0F, -0.9F));
		root.addOrReplaceChild("extra_1", CubeListBuilder.create().texOffs(64, 0).addBox(-1.5F, -13F, -1.5F, 3F, 13F, 3F).texOffs(0, 0).addBox(-4F, -21F, -4F, 8F, 8F, 8F),
				PartPose.offsetAndRotation(3F, 1F, 1F, 0.1F, 0F, 0.9F));
		root.addOrReplaceChild("extra_2", CubeListBuilder.create().texOffs(64, 0).addBox(-1.5F, -24F, -1.5F, 3F, 24F, 3F).texOffs(0, 0).addBox(-4F, -32F, -4F, 8F, 8F, 8F),
				PartPose.offsetAndRotation(0F, 1F, 1F, -0.25F, 0F, 0.15F));
		root.addOrReplaceChild("claw_l", CubeListBuilder.create().texOffs(80, 40).addBox(-1F, 0F, -1F, 2F, 16F, 2F).texOffs(80, 40).addBox(-1F, 15F, -10F, 2F, 2F, 10F),
				PartPose.offsetAndRotation(-3F, 3F, 2F, 0.3F, 0F, 2.1F));
		root.addOrReplaceChild("claw_r", CubeListBuilder.create().texOffs(80, 40).addBox(-1F, 0F, -1F, 2F, 16F, 2F).texOffs(80, 40).addBox(-1F, 15F, -10F, 2F, 2F, 10F),
				PartPose.offsetAndRotation(3F, 3F, 2F, 0.3F, 0F, -2.1F));
		return LayerDefinition.create(mesh, 128, 128);
	}

	@Override
	public void setupAnim(MutantState state) {
		super.setupAnim(state);
		float m = state.morph;
		float age = state.ageInTicks;
		float sit = Math.max(0.0F, 1.0F - m * 3.0F);
		float walk = state.walkAnimationPos * 0.6F;
		float power = state.walkAnimationSpeed;
		float stretch = 12.0F * 0.8F * m;
		float shift = sit * 10.0F - stretch;

		for (String name : new String[] {"head", "neck", "body", "arm_l", "arm_r", "leg_l", "leg_r",
				"extra_0", "extra_1", "extra_2", "claw_l", "claw_r"}) {
			root2.getChild(name).y += shift;
		}

		ModelPart head = root2.getChild("head");
		float neck = m * 12.0F;
		head.y -= neck;
		head.yRot += state.yRot * Mth.DEG_TO_RAD * m;
		head.xRot += sit * 0.6F;
		head.zRot += Mth.sin(age * 0.8F) * 0.35F * m;
		root2.getChild("neck").yScale = Math.max(0.01F, neck);

		for (String name : new String[] {"arm_l", "arm_r", "leg_l", "leg_r"}) {
			ModelPart limb = root2.getChild(name);
			boolean left = name.endsWith("_l");
			float swing = Mth.cos(walk + (left ? 0.0F : Mth.PI)) * power;
			if (name.startsWith("arm")) {
				limb.yScale = 1.0F + m * 1.3F;
				limb.xRot += -swing - m * 0.7F + Mth.sin(age * 0.5F + (left ? 0 : 2)) * 0.3F * m;
				limb.zRot += (left ? 0.35F : -0.35F) * m;
			} else {
				limb.yScale = 1.0F + m * 0.8F;
				limb.xRot += swing * 1.2F - sit * 1.5F;
			}
		}

		for (int i = 0; i < 3; i++) {
			ModelPart extra = root2.getChild("extra_" + i);
			extra.visible = m > 0.05F;
			extra.xScale = extra.yScale = extra.zScale = Math.max(0.05F, m);
			extra.zRot += Mth.sin(age * 0.23F + i * 2) * 0.25F;
			extra.xRot += Mth.sin(age * 0.31F + i) * 0.2F;
		}
		for (String name : new String[] {"claw_l", "claw_r"}) {
			ModelPart claw = root2.getChild(name);
			claw.visible = m > 0.05F;
			claw.xScale = claw.yScale = claw.zScale = Math.max(0.05F, m);
			claw.xRot += Mth.sin(age * 0.6F + (name.endsWith("l") ? 0 : 3)) * 0.4F;
		}
	}
}
