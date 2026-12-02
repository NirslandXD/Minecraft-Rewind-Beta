package net.minecraft.src;

import org.lwjgl.opengl.GL11;

final class RewindPhotoCamera {
	static final float ISOMETRIC_TILT = 35.26439F;
	static final float DISTANCE = 256.0F;
	static final float DEPTH = 640.0F;
	private static final double MAX_PAN = 96.0D;

	float yaw = 45.0F;
	float tilt = ISOMETRIC_TILT;
	double span = 36.0D;
	double panX;
	double panY;
	boolean showPlayer;
	int time = -1;
	float fog = 1.0F;
	int filter;
	float intensity = 1.0F;

	void rotate(float degrees) {
		this.yaw = (this.yaw + degrees) % 360.0F;
	}

	void zoom(int steps) {
		this.span = Math.max(4.0D, Math.min(128.0D, this.span * Math.pow(0.84D, steps)));
	}

	void pan(double x, double y) {
		this.panX = Math.max(-MAX_PAN, Math.min(MAX_PAN, this.panX + x));
		this.panY = Math.max(-MAX_PAN, Math.min(MAX_PAN, this.panY + y));
	}

	void apply(EntityLiving anchor, int width, int height) {
		double halfHeight = this.span / 2.0D;
		double halfWidth = halfHeight * width / height;
		GL11.glMatrixMode(GL11.GL_PROJECTION);
		GL11.glLoadIdentity();
		GL11.glOrtho(-halfWidth, halfWidth, -halfHeight, halfHeight, 0.1D, DEPTH);
		GL11.glMatrixMode(GL11.GL_MODELVIEW);
		GL11.glLoadIdentity();
		GL11.glTranslated(this.panX, this.panY, -DISTANCE);
		GL11.glRotatef(this.tilt, 1.0F, 0.0F, 0.0F);
		GL11.glRotatef(this.yaw, 0.0F, 1.0F, 0.0F);
		GL11.glTranslatef(0.0F, anchor.yOffset - 1.62F, 0.0F);
	}
}
