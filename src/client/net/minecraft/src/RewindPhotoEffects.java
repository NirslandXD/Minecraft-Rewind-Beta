package net.minecraft.src;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLContext;

final class RewindPhotoEffects {
	static final String[] NAMES = {"None", "Blur", "Distant Blur", "Eerie", "Inverted", "Outlines",
			"Sketch", "Sepia", "Silhouette", "Tilt Shift", "Vignette"};
	private int program;
	private int colorTexture;
	private int depthTexture;
	private int width;
	private int height;
	private int pixelUniform;
	private int effectUniform;
	private int strengthUniform;
	private boolean failed;

	boolean isAvailable() {
		return !this.failed && GLContext.getCapabilities().OpenGL20;
	}

	void apply(RewindPhotoCamera camera, int width, int height) {
		if(camera.filter == 0 || camera.intensity == 0.0F || !this.isAvailable()) {
			return;
		}

		int previousProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
		GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT
				| GL11.GL_TEXTURE_BIT | GL11.GL_CURRENT_BIT);
		try {
			if(this.program == 0) {
				this.createProgram();
			}
			boolean resize = width != this.width || height != this.height;
			GL13.glActiveTexture(GL13.GL_TEXTURE0);
			copyTexture(this.colorTexture, GL11.GL_RGB8, width, height, resize);
			GL13.glActiveTexture(GL13.GL_TEXTURE1);
			copyTexture(this.depthTexture, GL14.GL_DEPTH_COMPONENT24, width, height, resize);
			this.width = width;
			this.height = height;

			GL11.glDisable(GL11.GL_DEPTH_TEST);
			GL11.glDisable(GL11.GL_ALPHA_TEST);
			GL11.glDisable(GL11.GL_CULL_FACE);
			GL11.glDisable(GL11.GL_BLEND);
			GL11.glDisable(GL11.GL_FOG);
			GL11.glColorMask(true, true, true, true);
			GL20.glUseProgram(this.program);
			GL20.glUniform2f(this.pixelUniform, 1.0F / width, 1.0F / height);
			GL20.glUniform1i(this.effectUniform, camera.filter);
			GL20.glUniform1f(this.strengthUniform, camera.intensity);
			GL11.glBegin(GL11.GL_QUADS);
			drawVertex(-1, -1, 0, 0);
			drawVertex(1, -1, 1, 0);
			drawVertex(1, 1, 1, 1);
			drawVertex(-1, 1, 0, 1);
			GL11.glEnd();
		} catch(IOException error) {
			this.failed = true;
			System.err.println("Photo Mode filters unavailable: " + error.getMessage());
		} finally {
			GL20.glUseProgram(previousProgram);
			GL11.glPopAttrib();
			GL13.glActiveTexture(GL13.GL_TEXTURE0);
		}
	}

	private static void drawVertex(int x, int y, int u, int v) {
		GL11.glTexCoord2f(u, v);
		GL11.glVertex2f(x, y);
	}

	private static void copyTexture(int texture, int format, int width, int height, boolean resize) {
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
		if(resize) {
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
			GL11.glCopyTexImage2D(GL11.GL_TEXTURE_2D, 0, format, 0, 0, width, height, 0);
		} else {
			GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
		}
	}

	private void createProgram() throws IOException {
		String fragment;
		try(InputStream source = RewindPhotoEffects.class.getResourceAsStream("/rewind/photo.frag")) {
			if(source == null) {
				throw new IOException("Missing filter shader");
			}
			ByteArrayOutputStream bytes = new ByteArrayOutputStream();
			byte[] buffer = new byte[4096];
			int length;
			while((length = source.read(buffer)) != -1) {
				bytes.write(buffer, 0, length);
			}
			fragment = new String(bytes.toByteArray(), StandardCharsets.UTF_8);
		}

		int vertex = compile(GL20.GL_VERTEX_SHADER, "#version 110\nvoid main() { gl_Position = gl_Vertex; gl_TexCoord[0] = gl_MultiTexCoord0; }");
		int candidate = GL20.glCreateProgram();
		try {
			int shader = compile(GL20.GL_FRAGMENT_SHADER, fragment);
			GL20.glAttachShader(candidate, vertex);
			GL20.glAttachShader(candidate, shader);
			GL20.glDeleteShader(shader);
			GL20.glLinkProgram(candidate);
			if(GL20.glGetProgrami(candidate, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
				throw new IOException(GL20.glGetProgramInfoLog(candidate, 4096));
			}
			this.program = candidate;
			GL20.glUseProgram(this.program);
			GL20.glUniform1i(GL20.glGetUniformLocation(this.program, "scene"), 0);
			GL20.glUniform1i(GL20.glGetUniformLocation(this.program, "depth"), 1);
			this.pixelUniform = GL20.glGetUniformLocation(this.program, "pixel");
			this.effectUniform = GL20.glGetUniformLocation(this.program, "effect");
			this.strengthUniform = GL20.glGetUniformLocation(this.program, "strength");
			this.colorTexture = GL11.glGenTextures();
			this.depthTexture = GL11.glGenTextures();
		} finally {
			GL20.glDeleteShader(vertex);
			if(this.program == 0) {
				GL20.glDeleteProgram(candidate);
			}
		}
	}

	private static int compile(int type, String source) throws IOException {
		int shader = GL20.glCreateShader(type);
		GL20.glShaderSource(shader, source);
		GL20.glCompileShader(shader);
		if(GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
			String message = GL20.glGetShaderInfoLog(shader, 4096);
			GL20.glDeleteShader(shader);
			throw new IOException(message);
		}
		return shader;
	}

	void close() {
		if(this.program != 0) {
			GL20.glDeleteProgram(this.program);
			GL11.glDeleteTextures(this.colorTexture);
			GL11.glDeleteTextures(this.depthTexture);
		}
	}
}
