package net.minecraft.src;

import java.io.PrintWriter;
import java.util.Properties;

final class RewindPhotoSettings {
	static final String PREFIX = "rewind.photo.";
	boolean pauseButton = true;
	boolean rememberCamera;
	RewindPhotoCamera camera = new RewindPhotoCamera();
	RewindPhotoOutput.Format format = RewindPhotoOutput.Format.PNG;
	float scale = 1.0F;
	int width;
	int height;
	int delay = 2;
	int jpegQuality = 95;

	void load(Properties options) {
		this.camera = new RewindPhotoCamera();
		this.pauseButton = Boolean.parseBoolean(options.getProperty("pauseButton", "true"));
		this.rememberCamera = Boolean.parseBoolean(options.getProperty("rememberCamera", "false"));
		this.scale = (float) read(options, "scale", 1, 0.25, 8);
		this.width = (int) read(options, "width", 0, 0, 9999);
		this.height = (int) read(options, "height", 0, 0, 9999);
		this.delay = (int) read(options, "delay", 2, 0, 50);
		this.jpegQuality = (int) read(options, "jpegQuality", 95, 0, 100);
		try {
			this.format = RewindPhotoOutput.Format.valueOf(options.getProperty("format", "PNG"));
		} catch(IllegalArgumentException ignored) {
			this.format = RewindPhotoOutput.Format.PNG;
		}
		if(this.rememberCamera) {
			this.camera.yaw = (float) read(options, "yaw", 45, -360, 360);
			this.camera.tilt = (float) read(options, "tilt", RewindPhotoCamera.ISOMETRIC_TILT, 0, 90);
			this.camera.span = read(options, "span", 36, 4, 128);
			this.camera.pan(read(options, "panX", 0, -96, 96), read(options, "panY", 0, -96, 96));
			this.camera.showPlayer = Boolean.parseBoolean(options.getProperty("showPlayer", "false"));
			this.camera.time = (int) read(options, "time", -1, -1, 23999);
			this.camera.fog = (float) read(options, "fog", 1, 0, 1);
			this.camera.filter = (int) read(options, "filter", 0, 0, RewindPhotoEffects.NAMES.length - 1);
			this.camera.intensity = (float) read(options, "intensity", 1, 0, 1);
		}
	}

	private static double read(Properties options, String key, double fallback, double min, double max) {
		try {
			double value = Double.parseDouble(options.getProperty(key, ""));
			return value >= min && value <= max ? value : fallback;
		} catch(NumberFormatException ignored) {
			return fallback;
		}
	}

	void save(PrintWriter writer) {
		Properties options = new Properties();
		options.setProperty("pauseButton", String.valueOf(this.pauseButton));
		options.setProperty("rememberCamera", String.valueOf(this.rememberCamera));
		options.setProperty("scale", String.valueOf(this.scale));
		options.setProperty("width", String.valueOf(this.width));
		options.setProperty("height", String.valueOf(this.height));
		options.setProperty("delay", String.valueOf(this.delay));
		options.setProperty("jpegQuality", String.valueOf(this.jpegQuality));
		options.setProperty("format", this.format.name());
		if(this.rememberCamera) {
			options.setProperty("yaw", String.valueOf(this.camera.yaw));
			options.setProperty("tilt", String.valueOf(this.camera.tilt));
			options.setProperty("span", String.valueOf(this.camera.span));
			options.setProperty("panX", String.valueOf(this.camera.panX));
			options.setProperty("panY", String.valueOf(this.camera.panY));
			options.setProperty("showPlayer", String.valueOf(this.camera.showPlayer));
			options.setProperty("time", String.valueOf(this.camera.time));
			options.setProperty("fog", String.valueOf(this.camera.fog));
			options.setProperty("filter", String.valueOf(this.camera.filter));
			options.setProperty("intensity", String.valueOf(this.camera.intensity));
		}

		for(String key : options.stringPropertyNames()) {
			writer.println(PREFIX + key + ":" + options.getProperty(key));
		}
	}
}
