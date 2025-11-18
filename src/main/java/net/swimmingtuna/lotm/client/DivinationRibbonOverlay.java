package net.swimmingtuna.lotm.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraft.world.phys.Vec3;
import net.swimmingtuna.lotm.item.divination.DivinationItemBase;
import net.swimmingtuna.lotm.client.DivinationResultClient;

import java.util.Map;

/** Lightweight overlay that draws divination polylines when Spirit Vision is active. */
public class DivinationRibbonOverlay implements IGuiOverlay {

	public static final DivinationRibbonOverlay INSTANCE = new DivinationRibbonOverlay();

	private static final float DEFAULT_FOV_DEG = 70.0f;
	private static final int[][] CUBE_EDGES = {
		{0, 1}, {1, 2}, {2, 3}, {3, 0},
		{4, 5}, {5, 6}, {6, 7}, {7, 4},
		{0, 4}, {1, 5}, {2, 6}, {3, 7}
	};

	@Override
	public void render(ForgeGui gui, GuiGraphics guiGraphics, float partialTick, int screenWidth, int screenHeight) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;

		// Only draw when spirit vision is active and the client config allows it.
		if (!DivinationItemBase.SPIRIT_VISION) return;

		Map<java.util.UUID, DivinationRibbonClient.Ribbon> ribbons = DivinationRibbonClient.getRibbons();
		DivinationResultClient.LastResult last = DivinationResultClient.getLastResult();
		if (ribbons.isEmpty() && last == null) return;

		PoseStack poseStack = guiGraphics.pose();
		var matrix = poseStack.last().pose();

		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShader(GameRenderer::getPositionColorShader);

		Tesselator tesselator = Tesselator.getInstance();
		BufferBuilder buffer = tesselator.getBuilder();

		Vec3 camPos = mc.gameRenderer.getMainCamera().getPosition();
		double camX = camPos.x;
		double camY = camPos.y;
		double camZ = camPos.z;

		double yaw = Math.toRadians(mc.player.getYRot());
		double pitch = Math.toRadians(mc.player.getXRot());
		float fov = DEFAULT_FOV_DEG;
		double focal = (screenWidth) / (Math.tan(Math.toRadians(fov) / 2.0) * 2.0);

		if (last != null && last.announceCoords) {
			if (last.foundPos != null) {
				Vec3[] corners = new Vec3[]{
					new Vec3(last.foundPos.getX(), last.foundPos.getY(), last.foundPos.getZ()),
					new Vec3(last.foundPos.getX() + 1, last.foundPos.getY(), last.foundPos.getZ()),
					new Vec3(last.foundPos.getX() + 1, last.foundPos.getY(), last.foundPos.getZ() + 1),
					new Vec3(last.foundPos.getX(), last.foundPos.getY(), last.foundPos.getZ() + 1),
					new Vec3(last.foundPos.getX(), last.foundPos.getY() + 1, last.foundPos.getZ()),
					new Vec3(last.foundPos.getX() + 1, last.foundPos.getY() + 1, last.foundPos.getZ()),
					new Vec3(last.foundPos.getX() + 1, last.foundPos.getY() + 1, last.foundPos.getZ() + 1),
					new Vec3(last.foundPos.getX(), last.foundPos.getY() + 1, last.foundPos.getZ() + 1)
				};
				buffer.begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR);
				for (int[] edge : CUBE_EDGES) {
					var s1 = projectToScreen(corners[edge[0]], camX, camY, camZ, yaw, pitch, focal, screenWidth, screenHeight);
					var s2 = projectToScreen(corners[edge[1]], camX, camY, camZ, yaw, pitch, focal, screenWidth, screenHeight);
					if (s1 == null || s2 == null) continue;
					buffer.vertex(matrix, (float) s1[0], (float) s1[1], 0f).color(1f, 0f, 0f, 1f).endVertex();
					buffer.vertex(matrix, (float) s2[0], (float) s2[1], 0f).color(1f, 0f, 0f, 1f).endVertex();
				}
				tesselator.end();
			}

			if (last.outlineEntityId >= 0 && mc.level != null) {
				var ent = mc.level.getEntity(last.outlineEntityId);
				if (ent != null) {
					var aabb = ent.getBoundingBox();
					Vec3[] corners = new Vec3[]{
						new Vec3(aabb.minX, aabb.minY, aabb.minZ),
						new Vec3(aabb.maxX, aabb.minY, aabb.minZ),
						new Vec3(aabb.maxX, aabb.minY, aabb.maxZ),
						new Vec3(aabb.minX, aabb.minY, aabb.maxZ),
						new Vec3(aabb.minX, aabb.maxY, aabb.minZ),
						new Vec3(aabb.maxX, aabb.maxY, aabb.minZ),
						new Vec3(aabb.maxX, aabb.maxY, aabb.maxZ),
						new Vec3(aabb.minX, aabb.maxY, aabb.maxZ)
					};
					buffer.begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR);
					for (int[] edge : CUBE_EDGES) {
						var s1 = projectToScreen(corners[edge[0]], camX, camY, camZ, yaw, pitch, focal, screenWidth, screenHeight);
						var s2 = projectToScreen(corners[edge[1]], camX, camY, camZ, yaw, pitch, focal, screenWidth, screenHeight);
						if (s1 == null || s2 == null) continue;
						buffer.vertex(matrix, (float) s1[0], (float) s1[1], 0f).color(1f, 0f, 0f, 1f).endVertex();
						buffer.vertex(matrix, (float) s2[0], (float) s2[1], 0f).color(1f, 0f, 0f, 1f).endVertex();
					}
					tesselator.end();
				}
			}
		}

		if (last != null && last.announceCoords && last.foundPos != null) {
			var sCenter = projectToScreen(new Vec3(last.foundPos.getX() + 0.5, last.foundPos.getY() + 0.5, last.foundPos.getZ() + 0.5), camX, camY, camZ, yaw, pitch, focal, screenWidth, screenHeight);
			if (sCenter != null) {
				int cx = (int) sCenter[0];
				int cy = (int) sCenter[1];
				for (int r = 8; r <= 20; r += 4) {
					int alpha = Math.max(32, 160 - r * 6);
					int color = (alpha << 24) | (0xFF << 16);
					guiGraphics.fill(cx - r, cy - r, cx + r, cy + r, color);
				}
			}
		}

		RenderSystem.disableBlend();
	}

	/**
	 * Very small projection routine: camera-relative rotate by yaw/pitch then
	 * simple perspective divide. Returns [x,y] screen coords or null if behind camera.
	 */
	private double[] projectToScreen(Vec3 world, double camX, double camY, double camZ, double yaw, double pitch, double focal, int screenWidth, int screenHeight) {
		double dx = world.x - camX;
		double dy = world.y - camY;
		double dz = world.z - camZ;

		// Rotate around Y (yaw)
		double cosY = Math.cos(-yaw);
		double sinY = Math.sin(-yaw);
		double rx = dx * cosY - dz * sinY;
		double rz = dx * sinY + dz * cosY;

		// Rotate around X (pitch)
		double cosP = Math.cos(-pitch);
		double sinP = Math.sin(-pitch);
		double ry = dy * cosP - rz * sinP;
		double rz2 = dy * sinP + rz * cosP;

		if (rz2 <= 0.01) return null; // behind camera

		double sx = (screenWidth / 2.0) + (rx / rz2) * focal;
		double sy = (screenHeight / 2.0) - (ry / rz2) * focal;
		return new double[]{sx, sy};
	}
}

