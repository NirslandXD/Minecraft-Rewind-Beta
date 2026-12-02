package net.minecraft.src;

import java.io.IOException;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.EXTFramebufferObject;
import org.lwjgl.opengl.GL11;

public final class GuiRewindPhoto extends GuiScreen {
	private static final int PANEL_WIDTH = 142;
	private static final int MAX_PIXELS = 36000000;
	private static final int TILT = 0;
	private static final int TIME = 1;
	private static final int FOG = 2;
	private static final int INTENSITY = 3;
	private static final int JPEG_QUALITY = 4;
	private static final int FRAME_DELAY = 5;
	private static final int SCALE = 6;

	private final RewindPhotoSettings options;
	final RewindPhotoCamera camera;
	private final World world;
	private final RewindPhotoEffects effects = new RewindPhotoEffects();
	private boolean captureOptions;
	private boolean hideControls;
	private int dragButton = -1;
	private int slider = -1;
	private int lastX;
	private int lastY;
	private GuiTextField outputWidth;
	private GuiTextField outputHeight;
	private int pendingFrames = -1;
	private int previousPreviewLight = -1;
	private String status;
	int frameWidth;
	int frameHeight;

	public GuiRewindPhoto(World world, GameSettings settings) {
		this.world = world;
		this.options = settings.rewindPhoto;
		this.camera = this.options.rememberCamera ? this.options.camera : new RewindPhotoCamera();
	}

	public boolean isForWorld(World currentWorld) {
		return this.world == currentWorld;
	}

	public boolean showsPlayer(Entity entity) {
		return this.camera.showPlayer || entity != this.mc.thePlayer;
	}

	public void initGui() {
		this.dragButton = -1;
		this.slider = -1;
		this.outputWidth = null;
		this.outputHeight = null;
		int left = this.width - PANEL_WIDTH - 8;
		this.controlList.add(new GuiButton(0, 8, 8, 64, 20, "Exit"));
		this.controlList.add(new GuiButton(1, this.width / 2 - 60, this.height - 28, 120, 20, "Take photo"));
		this.controlList.add(new GuiButton(2, left, 8, PANEL_WIDTH, 20, this.captureOptions ? "Camera controls" : "Capture settings"));
		if(this.captureOptions) {
			this.controlList.add(new GuiButton(10, left, 32, PANEL_WIDTH, 20, "Format: " + this.options.format));
			this.controlList.add(new GuiButton(12, left, 142, PANEL_WIDTH, 20, "Remember camera: " + onOff(this.options.rememberCamera)));
			this.controlList.add(new GuiButton(13, left, 164, PANEL_WIDTH, 20, "Pause shortcut: " + onOff(this.options.pauseButton)));
			this.outputWidth = this.sizeField(left, this.options.width);
			this.outputHeight = this.sizeField(left + 74, this.options.height);
		} else {
			this.controlList.add(new GuiButton(3, left, 32, 69, 20, "Rotate -90"));
			this.controlList.add(new GuiButton(4, left + 73, 32, 69, 20, "Rotate +90"));
			this.controlList.add(new GuiButton(5, left, 54, PANEL_WIDTH, 20, "Center camera"));
			this.controlList.add(new GuiButton(6, left, 76, PANEL_WIDTH, 20, "Show player: " + onOff(this.camera.showPlayer)));
			GuiButton filter = new GuiButton(7, left, 186, PANEL_WIDTH, 20, this.filterLabel());
			filter.enabled = this.effects.isAvailable();
			this.controlList.add(filter);
		}
	}

	private GuiTextField sizeField(int left, int value) {
		GuiTextField field = new GuiTextField(this, this.fontRenderer, left + 12, 81, 52, 16, value == 0 ? "" : Integer.toString(value));
		field.setMaxStringLength(4);
		return field;
	}

	private static String onOff(boolean enabled) {
		return enabled ? "On" : "Off";
	}

	private String filterLabel() {
		return this.effects.isAvailable() ? "Filter: " + RewindPhotoEffects.NAMES[this.camera.filter] : "Filters unavailable";
	}

	protected void actionPerformed(GuiButton button) {
		switch(button.id) {
		case 0:
			this.mc.displayGuiScreen(null);
			break;
		case 1:
			this.requestCapture();
			break;
		case 2:
			this.captureOptions = !this.captureOptions;
			this.controlList.clear();
			this.initGui();
			break;
		case 3:
			this.camera.rotate(-90.0F);
			break;
		case 4:
			this.camera.rotate(90.0F);
			break;
		case 5:
			this.camera.panX = 0.0D;
			this.camera.panY = 0.0D;
			break;
		case 6:
			this.camera.showPlayer = !this.camera.showPlayer;
			button.displayString = "Show player: " + onOff(this.camera.showPlayer);
			break;
		case 7:
			this.cycleFilter(1);
			break;
		case 10:
			RewindPhotoOutput.Format[] formats = RewindPhotoOutput.Format.values();
			this.options.format = formats[(this.options.format.ordinal() + 1) % formats.length];
			button.displayString = "Format: " + this.options.format;
			break;
		case 12:
			this.options.rememberCamera = !this.options.rememberCamera;
			button.displayString = "Remember camera: " + onOff(this.options.rememberCamera);
			break;
		case 13:
			this.options.pauseButton = !this.options.pauseButton;
			button.displayString = "Pause shortcut: " + onOff(this.options.pauseButton);
			break;
		default:
			break;
		}
	}

	private void cycleFilter(int direction) {
		if(this.effects.isAvailable()) {
			int count = RewindPhotoEffects.NAMES.length;
			this.camera.filter = (this.camera.filter + count + direction) % count;
			for(Object control : this.controlList) {
				GuiButton button = (GuiButton)control;
				if(button.id == 7) {
					button.displayString = this.filterLabel();
				}
			}
		}
	}

	public void handleInput() {
		while(this.mc.currentScreen == this && Mouse.next()) {
			this.handleMouseInput();
		}
		while(this.mc.currentScreen == this && Keyboard.next()) {
			this.handleKeyboardInput();
		}
	}

	protected void keyTyped(char character, int key) {
		if(key == Keyboard.KEY_ESCAPE) {
			this.mc.displayInGameMenu();
		} else if(this.mc.gameSettings.keyBindScreenshotMode.matches(key)) {
			this.mc.displayGuiScreen(null);
		} else if(this.mc.gameSettings.keyBindScreenshot.matches(key)) {
			this.requestCapture();
		} else if(this.captureOptions && (this.outputWidth.isFocused || this.outputHeight.isFocused)
				&& (character >= '0' && character <= '9' || key == Keyboard.KEY_BACK || key == Keyboard.KEY_TAB)) {
			GuiTextField field = this.outputWidth.isFocused ? this.outputWidth : this.outputHeight;
			field.textboxKeyTyped(character, key);
			this.options.width = readSize(this.outputWidth);
			this.options.height = readSize(this.outputHeight);
		} else if(this.mc.gameSettings.keyBindInventory.matches(key)) {
			if(!this.mc.openInventory()) {
				this.mc.displayGuiScreen(null);
			}
		} else if(key == Keyboard.KEY_TAB) {
			this.hideControls = !this.hideControls;
		} else if(key == Keyboard.KEY_LEFT || key == Keyboard.KEY_RIGHT) {
			this.camera.rotate(key == Keyboard.KEY_LEFT ? -90.0F : 90.0F);
		}
	}

	public void selectNextField() {
		if(this.captureOptions) {
			boolean widthFocused = this.outputWidth.isFocused;
			this.outputWidth.setFocused(!widthFocused);
			this.outputHeight.setFocused(widthFocused);
		}
	}

	private static int readSize(GuiTextField field) {
		String text = field.getText();
		return text.isEmpty() ? 0 : Integer.parseInt(text);
	}

	public boolean doesGuiPauseGame() {
		return false;
	}

	public void updateScreen() {
		if(!this.isForWorld(this.mc.theWorld) || !this.mc.canOpenPhotoMode()) {
			this.mc.displayGuiScreen(null);
		} else if(this.captureOptions) {
			this.outputWidth.updateCursorCounter();
			this.outputHeight.updateCursorCounter();
		}
	}

	public void handleMouseInput() {
		int wheel = Mouse.getEventDWheel();
		if(wheel != 0) {
			this.camera.zoom(Integer.signum(wheel));
		}
		super.handleMouseInput();
	}

	protected void mouseClicked(int x, int y, int button) {
		if(!this.hideControls && this.captureOptions) {
			this.outputWidth.mouseClicked(x, y, button);
			this.outputHeight.mouseClicked(x, y, button);
		}
		int left = this.width - PANEL_WIDTH - 8;
		if(!this.hideControls && x >= left && x < left + PANEL_WIDTH && y >= 8 && y < (this.captureOptions ? 184 : 206)) {
			if(button == 0) {
				this.slider = this.sliderAt(y);
				this.updateSlider(x);
				super.mouseClicked(x, y, button);
			} else if(!this.captureOptions && button == 1 && y >= 186) {
				this.cycleFilter(-1);
			}
			return;
		}
		if(!this.hideControls && button == 0 && (x >= 8 && x < 72 && y >= 8 && y < 28
				|| Math.abs(x - this.width / 2) < 60 && y >= this.height - 28 && y < this.height - 8)) {
			super.mouseClicked(x, y, button);
			return;
		}
		if(button == 0 || button == 1) {
			this.dragButton = button;
			this.lastX = x;
			this.lastY = y;
		}
	}

	protected void mouseMovedOrUp(int x, int y, int button) {
		if(button == -1) {
			if(this.slider >= 0) {
				this.updateSlider(x);
			} else if(this.dragButton == 0) {
				double worldUnits = this.camera.span / this.height;
				this.camera.pan((x - this.lastX) * worldUnits, (this.lastY - y) * worldUnits);
			} else if(this.dragButton == 1) {
				this.camera.rotate((x - this.lastX) * 0.7F);
			}
			this.lastX = x;
			this.lastY = y;
		} else {
			if(button == this.dragButton) {
				this.dragButton = -1;
			}
			if(button == 0) {
				this.slider = -1;
			}
			super.mouseMovedOrUp(x, y, button);
		}
	}

	private int sliderAt(int y) {
		if(this.captureOptions) {
			if(y >= 54 && y < 74) return SCALE;
			if(y >= 100 && y < 120 && this.options.format == RewindPhotoOutput.Format.JPEG) return JPEG_QUALITY;
			if(y >= 120 && y < 140) return FRAME_DELAY;
		} else {
			if(y >= 98 && y < 118) return TILT;
			if(y >= 120 && y < 140 && !this.world.multiplayerWorld) return TIME;
			if(y >= 142 && y < 162 && !this.world.multiplayerWorld) return FOG;
			if(y >= 164 && y < 184 && this.camera.filter != 0 && this.effects.isAvailable()) return INTENSITY;
		}
		return -1;
	}

	private void updateSlider(int x) {
		float value = Math.max(0.0F, Math.min(1.0F, (x - (this.width - PANEL_WIDTH - 4)) / (float)(PANEL_WIDTH - 8)));
		switch(this.slider) {
		case TILT: this.camera.tilt = Math.abs(value * 90.0F - RewindPhotoCamera.ISOMETRIC_TILT) < 1.0F
				? RewindPhotoCamera.ISOMETRIC_TILT : value * 90.0F; break;
		case TIME: this.camera.time = Math.round(value * 24000.0F) - 1; break;
		case FOG: this.camera.fog = value; break;
		case INTENSITY: this.camera.intensity = value; break;
		case JPEG_QUALITY: this.options.jpegQuality = Math.round(value * 100.0F); break;
		case FRAME_DELAY: this.options.delay = Math.round(value * 50.0F); break;
		case SCALE: this.options.scale = (1 + Math.round(value * 31.0F)) / 4.0F; break;
		default: break;
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTick) {
		if(this.hideControls) {
			return;
		}
		int left = this.width - PANEL_WIDTH - 8;
		if(this.captureOptions) {
			this.drawSlider("Resolution scale: " + this.options.scale + "x", left, 54,
					(this.options.scale * 4.0F - 1.0F) / 31.0F, true);
			this.drawString(this.fontRenderer, "W", left, 85, 0xFFFFFF);
			this.drawString(this.fontRenderer, "H", left + 74, 85, 0xFFFFFF);
			this.outputWidth.drawTextBox();
			this.outputHeight.drawTextBox();
			this.drawSlider("JPEG quality: " + this.options.jpegQuality + "%", left, 100,
					this.options.jpegQuality / 100.0F, this.options.format == RewindPhotoOutput.Format.JPEG);
			this.drawSlider("Frame delay: " + this.options.delay, left, 120, this.options.delay / 50.0F, true);
		} else {
			this.drawSlider("Tilt: " + Math.round(this.camera.tilt) + " deg", left, 98, this.camera.tilt / 90.0F, true);
			this.drawSlider(this.camera.time < 0 ? "Time: World" : "Time: " + this.camera.time, left, 120,
					(this.camera.time + 1) / 24000.0F, !this.world.multiplayerWorld);
			this.drawSlider("Fog distance: " + Math.round(this.camera.fog * 100.0F) + "%", left, 142,
					this.camera.fog, !this.world.multiplayerWorld);
			this.drawSlider("Intensity: " + Math.round(this.camera.intensity * 100.0F) + "%", left, 164,
					this.camera.intensity, this.camera.filter != 0 && this.effects.isAvailable());
		}
		super.drawScreen(mouseX, mouseY, partialTick);
		this.drawString(this.fontRenderer, "Drag to pan", 8, 36, 0xFFFFFF);
		this.drawString(this.fontRenderer, "Right drag to rotate", 8, 48, 0xFFFFFF);
		this.drawString(this.fontRenderer, "Scroll to zoom", 8, 60, 0xFFFFFF);
		this.drawString(this.fontRenderer, "Tab hides controls", 8, 72, 0xFFFFFF);
		if(this.status != null) {
			this.drawString(this.fontRenderer, this.status, 8, this.height - 44, 0xFFFFFF);
		}
	}

	private void drawSlider(String label, int left, int top, float value, boolean enabled) {
		this.drawRect(left, top, left + PANEL_WIDTH, top + 20, 0xCC181D25);
		this.drawString(this.fontRenderer, label, left + 4, top + 3, enabled ? 0xFFFFFF : 0x929292);
		this.drawRect(left + 4, top + 15, left + PANEL_WIDTH - 4, top + 17, 0xFF5C6472);
		int thumb = left + 4 + Math.round(value * (PANEL_WIDTH - 8));
		this.drawRect(thumb - 2, top + 13, thumb + 2, top + 19, enabled ? 0xFFD8B67E : 0xFF8A8A8A);
	}

	private void requestCapture() {
		if(this.pendingFrames < 0) {
			this.pendingFrames = this.options.delay;
			this.status = "Taking photo...";
		}
	}

	void renderFrame(EntityRenderer renderer, float partialTick, long deadline) {
		float pixelScale = Display.getPixelScaleFactor();
		int width = Math.max(1, Math.round(this.mc.displayWidth * pixelScale));
		int height = Math.max(1, Math.round(this.mc.displayHeight * pixelScale));
		boolean stereo = this.mc.gameSettings.anaglyph;
		this.mc.gameSettings.anaglyph = false;
		EntityRenderer.field_28135_a = false;
		try {
			this.renderScene(renderer, partialTick, deadline, width, height);
			if(this.pendingFrames == 0) {
				this.capture(renderer, partialTick, width, height);
			}
			if(this.pendingFrames >= 0) {
				--this.pendingFrames;
			}
		} finally {
			this.mc.gameSettings.anaglyph = stereo;
			EntityRenderer.field_28135_a = stereo;
		}
	}

	private void renderScene(EntityRenderer renderer, float partialTick, long deadline, int width, int height) {
		this.frameWidth = width;
		this.frameHeight = height;
		long time = this.world.getWorldTime();
		int light = this.world.skylightSubtracted;
		boolean overrideTime = this.camera.time >= 0 && !this.world.multiplayerWorld;
		try {
			if(overrideTime) {
				this.world.setWorldTime(this.camera.time);
				this.world.skylightSubtracted = this.world.calculateSkylightSubtracted(partialTick);
			}
			int previewLight = this.world.skylightSubtracted;
			if(this.previousPreviewLight != (overrideTime ? previewLight : -1)
					&& (previewLight != light || this.previousPreviewLight >= 0)) {
				this.mc.renderGlobal.updateAllRenderers();
			}
			this.previousPreviewLight = overrideTime ? previewLight : -1;
			renderer.renderWorld(partialTick, deadline);
			this.effects.apply(this.camera, width, height);
		} finally {
			if(overrideTime) {
				this.world.setWorldTime(time);
				this.world.skylightSubtracted = light;
			}
		}
	}

	private void capture(EntityRenderer renderer, float partialTick, int screenWidth, int screenHeight) {
		int width = Math.max(1, Math.round((this.options.width == 0 ? screenWidth : this.options.width) * this.options.scale));
		int height = Math.max(1, Math.round((this.options.height == 0 ? screenHeight : this.options.height) * this.options.scale));
		try {
			boolean offscreen = width != screenWidth || height != screenHeight;
			if(offscreen && !RewindPhotoTarget.supported()) {
				throw new IOException("Custom sizes unavailable on this graphics device");
			}
			int limit = GL11.glGetInteger(GL11.GL_MAX_TEXTURE_SIZE);
			if(offscreen) {
				limit = Math.min(limit, GL11.glGetInteger(EXTFramebufferObject.GL_MAX_RENDERBUFFER_SIZE_EXT));
			}
			if(width <= 0 || height <= 0 || width > limit || height > limit || (long)width * height > MAX_PIXELS) {
				throw new IOException("Requested image is too large");
			}

			if(offscreen) {
				try(RewindPhotoTarget target = new RewindPhotoTarget(width, height)) {
					this.renderScene(renderer, partialTick, System.nanoTime() + 30_000_000L, width, height);
					this.writeCapture(width, height);
				} finally {
					this.frameWidth = screenWidth;
					this.frameHeight = screenHeight;
					GL11.glViewport(0, 0, screenWidth, screenHeight);
				}
			} else {
				this.writeCapture(width, height);
			}
		} catch(IOException error) {
			this.status = "Photo failed: " + error.getMessage();
		}
		this.mc.ingameGUI.addChatMessage(this.status);
	}

	private void writeCapture(int width, int height) throws IOException {
		this.status = RewindPhotoOutput.save(this.mc.getMinecraftDir(),
				RewindPhotoOutput.read(width, height), this.options.format, this.options.jpegQuality);
	}

	public void onGuiClosed() {
		this.effects.close();
		if(this.previousPreviewLight >= 0 && this.world == this.mc.theWorld) {
			this.mc.renderGlobal.updateAllRenderers();
		}
		if(this.options.rememberCamera) {
			this.options.camera = this.camera;
		}
		this.mc.gameSettings.saveOptions();
	}
}
