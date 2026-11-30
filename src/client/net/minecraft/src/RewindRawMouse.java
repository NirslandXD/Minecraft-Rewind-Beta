package net.minecraft.src;

import net.java.games.input.Component;
import net.java.games.input.Controller;
import net.java.games.input.ControllerEnvironment;

/** Uses the existing JInput mouse backend when it exposes relative axes. */
final class RewindRawMouse {
	private Controller device;
	private Component xAxis;
	private Component yAxis;
	private boolean searched;
	private boolean discardSample = true;

	void reset() {
		this.discardSample = true;
	}

	boolean read(MouseHelper mouse) {
		try {
			if(!this.searched) {
				this.searched = true;
				this.findDevice();
			}
			if(this.device == null || !this.device.poll()) {
				return false;
			}
			if(this.discardSample) {
				this.discardSample = false;
				mouse.deltaX = 0;
				mouse.deltaY = 0;
			} else {
				mouse.deltaX = Math.round(this.xAxis.getPollData());
				mouse.deltaY = -Math.round(this.yAxis.getPollData());
			}
			return true;
		} catch (RuntimeException | LinkageError exception) {
			this.device = null;
			return false;
		}
	}

	private void findDevice() {
		for(Controller controller : ControllerEnvironment.getDefaultEnvironment().getControllers()) {
			if(controller.getType() == Controller.Type.MOUSE) {
				Component x = controller.getComponent(Component.Identifier.Axis.X);
				Component y = controller.getComponent(Component.Identifier.Axis.Y);
				if(x != null && y != null && x.isRelative() && y.isRelative() && controller.poll()) {
					this.device = controller;
					this.xAxis = x;
					this.yAxis = y;
					return;
				}
			}
		}
	}
}
