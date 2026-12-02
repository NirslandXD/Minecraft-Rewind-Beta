package net.minecraft.src;

import java.awt.image.BufferedImage;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

final class RewindPhotoOutput {
	enum Format {
		PNG("png"), JPEG("jpg"), TGA("tga"), BMP("bmp");

		final String extension;

		Format(String extension) {
			this.extension = extension;
		}
	}

	static BufferedImage read(int width, int height) {
		ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 3);
		GL11.glPushClientAttrib(GL11.GL_CLIENT_PIXEL_STORE_BIT);
		try {
			GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
			GL11.glReadPixels(0, 0, width, height, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, pixels);
		} finally {
			GL11.glPopClientAttrib();
		}
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
		int[] row = new int[width];
		for(int y = height - 1; y >= 0; --y) {
			for(int x = 0; x < width; ++x) {
				row[x] = ((pixels.get() & 255) << 16) | ((pixels.get() & 255) << 8) | (pixels.get() & 255);
			}
			image.setRGB(0, y, width, 1, row, 0, width);
		}
		return image;
	}

	static String save(File directory, BufferedImage image, Format format, int jpegQuality) throws IOException {
		File screenshots = new File(directory, "screenshots");
		Files.createDirectories(screenshots.toPath());
		String stem = new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date());
		File file = new File(screenshots, stem + "." + format.extension);
		for(int suffix = 2; !file.createNewFile(); ++suffix) {
			file = new File(screenshots, stem + "_" + suffix + "." + format.extension);
		}

		try {
			if(format == Format.TGA) {
				writeTga(file, image);
			} else if(format == Format.JPEG) {
				writeJpeg(file, image, jpegQuality);
			} else if(!ImageIO.write(image, format.extension, file)) {
				throw new IOException("Image writer unavailable");
			}
		} catch(IOException | RuntimeException error) {
			Files.deleteIfExists(file.toPath());
			throw error;
		}
		return "Saved " + file.getName();
	}

	private static void writeJpeg(File file, BufferedImage image, int quality) throws IOException {
		ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
		try(ImageOutputStream stream = ImageIO.createImageOutputStream(file)) {
			ImageWriteParam options = writer.getDefaultWriteParam();
			options.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
			options.setCompressionQuality(quality / 100.0F);
			writer.setOutput(stream);
			writer.write(null, new IIOImage(image, null, null), options);
		} finally {
			writer.dispose();
		}
	}

	private static void writeTga(File file, BufferedImage image) throws IOException {
		int width = image.getWidth();
		int height = image.getHeight();
		byte[] header = new byte[18];
		header[2] = 2; // Uncompressed true color, top-left origin.
		header[12] = (byte) width;
		header[13] = (byte) (width >> 8);
		header[14] = (byte) height;
		header[15] = (byte) (height >> 8);
		header[16] = 24;
		header[17] = 32;
		try(OutputStream stream = new BufferedOutputStream(Files.newOutputStream(file.toPath()))) {
			stream.write(header);
			byte[] row = new byte[width * 3];
			int[] colors = new int[width];
			for(int y = 0; y < height; ++y) {
				image.getRGB(0, y, width, 1, colors, 0, width);
				for(int x = 0; x < width; ++x) {
					row[x * 3] = (byte) colors[x];
					row[x * 3 + 1] = (byte) (colors[x] >> 8);
					row[x * 3 + 2] = (byte) (colors[x] >> 16);
				}
				stream.write(row);
			}
		}
	}

	private RewindPhotoOutput() {
	}
}
