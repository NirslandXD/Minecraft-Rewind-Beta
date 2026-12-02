package net.minecraft.src;

import java.io.IOException;
import org.lwjgl.opengl.EXTFramebufferObject;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GLContext;

final class RewindPhotoTarget implements AutoCloseable {
	private final int previous = GL11.glGetInteger(EXTFramebufferObject.GL_FRAMEBUFFER_BINDING_EXT);
	private final int framebuffer = EXTFramebufferObject.glGenFramebuffersEXT();
	private final int color = EXTFramebufferObject.glGenRenderbuffersEXT();
	private final int depth = EXTFramebufferObject.glGenRenderbuffersEXT();

	static boolean supported() {
		return GLContext.getCapabilities().GL_EXT_framebuffer_object;
	}

	RewindPhotoTarget(int width, int height) throws IOException {
		int binding = GL11.glGetInteger(EXTFramebufferObject.GL_RENDERBUFFER_BINDING_EXT);
		EXTFramebufferObject.glBindFramebufferEXT(EXTFramebufferObject.GL_FRAMEBUFFER_EXT, this.framebuffer);
		try {
			this.attach(this.color, GL11.GL_RGBA8, EXTFramebufferObject.GL_COLOR_ATTACHMENT0_EXT, width, height);
			this.attach(this.depth, GL14.GL_DEPTH_COMPONENT24, EXTFramebufferObject.GL_DEPTH_ATTACHMENT_EXT, width, height);
			if(EXTFramebufferObject.glCheckFramebufferStatusEXT(EXTFramebufferObject.GL_FRAMEBUFFER_EXT)
					!= EXTFramebufferObject.GL_FRAMEBUFFER_COMPLETE_EXT) {
				throw new IOException("Could not allocate the screenshot framebuffer");
			}
		} catch(IOException | RuntimeException error) {
			this.close();
			throw error;
		} finally {
			EXTFramebufferObject.glBindRenderbufferEXT(EXTFramebufferObject.GL_RENDERBUFFER_EXT, binding);
		}
	}

	private void attach(int buffer, int format, int attachment, int width, int height) {
		EXTFramebufferObject.glBindRenderbufferEXT(EXTFramebufferObject.GL_RENDERBUFFER_EXT, buffer);
		EXTFramebufferObject.glRenderbufferStorageEXT(EXTFramebufferObject.GL_RENDERBUFFER_EXT, format, width, height);
		EXTFramebufferObject.glFramebufferRenderbufferEXT(EXTFramebufferObject.GL_FRAMEBUFFER_EXT, attachment,
				EXTFramebufferObject.GL_RENDERBUFFER_EXT, buffer);
	}

	public void close() {
		EXTFramebufferObject.glBindFramebufferEXT(EXTFramebufferObject.GL_FRAMEBUFFER_EXT, this.previous);
		EXTFramebufferObject.glDeleteFramebuffersEXT(this.framebuffer);
		EXTFramebufferObject.glDeleteRenderbuffersEXT(this.color);
		EXTFramebufferObject.glDeleteRenderbuffersEXT(this.depth);
	}
}
