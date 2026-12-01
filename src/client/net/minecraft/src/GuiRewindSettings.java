package net.minecraft.src;

public final class GuiRewindSettings extends GuiScreen {
	private static final int[] AUTOSAVE_INTERVALS = {15, 30, 60, 120, 300, 600};
	private final GuiScreen parent;
	private final GameSettings settings;

	public GuiRewindSettings(GuiScreen parent, GameSettings settings) {
		this.parent = parent;
		this.settings = settings;
	}

	public void initGui() {
		int top = this.height / 6;
		int left = this.width / 2 - 155;
		for(int index = 0; index < 5; ++index) {
			this.controlList.add(new GuiSmallButton(index, left + index % 2 * 160, top + index / 2 * 24, this.optionName(index)));
		}
		this.controlList.add(new GuiButton(200, this.width / 2 - 100, top + 124, StringTranslate.getInstance().translateKey("gui.done")));
	}

	protected void actionPerformed(GuiButton button) {
		if(!button.enabled) {
			return;
		}
		switch(button.id) {
		case 0:
			this.settings.rewindRawMouseInput = !this.settings.rewindRawMouseInput;
			break;
		case 1:
			this.settings.rewindDepthPrecision = !this.settings.rewindDepthPrecision;
			break;
		case 2:
			this.settings.rewindWindowsMmcss = !this.settings.rewindWindowsMmcss;
			break;
		case 3:
			this.settings.rewindTcpNoDelay = !this.settings.rewindTcpNoDelay;
			break;
		case 4:
			this.settings.rewindAutosaveSeconds = nextAutosaveInterval(this.settings.rewindAutosaveSeconds);
			if(this.mc.theWorld != null && !this.mc.theWorld.multiplayerWorld) {
				this.mc.theWorld.setAutosaveSeconds(this.settings.rewindAutosaveSeconds);
			}
			break;
		case 200:
			this.mc.displayGuiScreen(this.parent);
			return;
		default:
			return;
		}
		button.displayString = this.optionName(button.id);
		this.settings.saveOptions();
	}

	private static int nextAutosaveInterval(int current) {
		for(int interval : AUTOSAVE_INTERVALS) {
			if(interval > current) {
				return interval;
			}
		}
		return AUTOSAVE_INTERVALS[0];
	}

	private String optionName(int index) {
		switch(index) {
		case 0:
			return "Raw Mouse: " + this.onOrOff(this.settings.rewindRawMouseInput);
		case 1:
			return "24-bit Depth: " + this.onOrOff(this.settings.rewindDepthPrecision);
		case 2:
			return "Windows MMCSS: " + this.onOrOff(this.settings.rewindWindowsMmcss);
		case 3:
			return "TCP No Delay: " + this.onOrOff(this.settings.rewindTcpNoDelay);
		default:
			return "Autosave: " + this.settings.rewindAutosaveSeconds + "s";
		}
	}

	private String onOrOff(boolean enabled) {
		return StringTranslate.getInstance().translateKey(enabled ? "options.on" : "options.off");
	}

	protected void keyTyped(char character, int key) {
		if(key == org.lwjgl.input.Keyboard.KEY_ESCAPE) {
			this.mc.displayGuiScreen(this.parent);
		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRenderer, "Rewind Settings", this.width / 2, 20, 16777215);
		this.drawCenteredString(this.fontRenderer, "Restart for depth buffer and MMCSS changes.", this.width / 2, this.height / 6 + 80, 10526880);
		this.drawCenteredString(this.fontRenderer, "Reconnect for TCP changes.", this.width / 2, this.height / 6 + 93, 10526880);
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
