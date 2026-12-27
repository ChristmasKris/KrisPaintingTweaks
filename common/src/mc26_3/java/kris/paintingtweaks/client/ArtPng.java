package kris.paintingtweaks.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

/** Bounded PNG sampling for slot art. Never puts a full MPM image on the GUI atlas. */
record ArtPng(int width, int height, int[] argb) {
    static ArtPng read(InputStream stream, int cap) throws IOException {
        // A streamed image can be tens of thousands of pixels wide. Decode a
        // subsample and box-filter the remaining pixels, including transparency.
        try (var input = new MemoryCacheImageInputStream(stream) {
            @Override public int read(byte[] bytes, int offset, int length) throws IOException {
                int count = super.read(bytes, offset, length);
                if (streamPos - flushedPos > 4 * 1024 * 1024) flushBefore(streamPos - 65536);
                return count;
            }
        }) {
            var reader = ImageIO.getImageReadersByFormatName("PNG").next();
            try {
                reader.setInput(input, true, true);
                int w = reader.getWidth(0), h = reader.getHeight(0);
                if (w < 1 || h < 1 || w > 32768 || h > 32768 || cap < 1 || cap > 256) {
                    throw new IOException("Invalid painting preview size");
                }
                int max = Math.max(w, h);
                int step = Math.max(1, max / (cap * 3));
                var params = reader.getDefaultReadParam();
                params.setSourceSubsampling(step, step, Math.min(step / 2, w - 1), Math.min(step / 2, h - 1));
                BufferedImage source = reader.read(0, params);
                int width = Math.max(1, Math.round((float) w * Math.min(cap, max) / max));
                int height = Math.max(1, Math.round((float) h * Math.min(cap, max) / max));
                return downsample(source, width, height);
            } finally {
                reader.dispose();
            }
        }
    }

    private static ArtPng downsample(BufferedImage image, int width, int height) {
        int sw = image.getWidth(), sh = image.getHeight();
        int[] raw = image.getRGB(0, 0, sw, sh, null, 0, sw);
        if (sw == width && sh == height) return new ArtPng(sw, sh, raw);
        int[] out = new int[width * height];
        for (int y = 0; y < height; y++) {
            int y0 = y * sh / height, y1 = (y + 1) * sh / height;
            for (int x = 0; x < width; x++) {
                int x0 = x * sw / width, x1 = (x + 1) * sw / width;
                int a = 0, r = 0, g = 0, b = 0;
                for (int j = y0; j < y1; j++) for (int i = x0; i < x1; i++) {
                    int pixel = raw[j * sw + i], alpha = pixel >>> 24;
                    a += alpha;
                    r += (pixel >> 16 & 255) * alpha;
                    g += (pixel >> 8 & 255) * alpha;
                    b += (pixel & 255) * alpha;
                }
                if (a == 0) continue;
                int n = (x1 - x0) * (y1 - y0);
                out[y * width + x] = (a + n / 2) / n << 24 | (r + a / 2) / a << 16
                        | (g + a / 2) / a << 8 | (b + a / 2) / a;
            }
        }
        return new ArtPng(width, height, out);
    }
}
