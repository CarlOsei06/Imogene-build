import com.gen.ImageGenerator;
import com.utils.BitMapImage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ImageGeneratorTest {

    @Test
    void randomPixelsHasRequestedDimensionsAndValidChannels() {
        BitMapImage image = ImageGenerator.randomPixels(3, 4);

        assertEquals(4, image.getWidth());
        assertEquals(3, image.getHeight());
        for (int[][] row : image.getRgb()) {
            for (int[] pixel : row) {
                for (int channel : pixel) {
                    assertTrue(channel >= 0 && channel <= 255);
                }
            }
        }
    }

    @Test
    void randomColourUsesOneColourForEveryPixel() {
        BitMapImage image = ImageGenerator.randomColour(3, 4);
        int[] expected = image.getRgb()[0][0];

        for (int[][] row : image.getRgb()) {
            for (int[] pixel : row) {
                assertArrayEquals(expected, pixel);
            }
        }
    }

    @Test
    void rejectsNonPositiveDimensions() {
        assertThrows(IllegalArgumentException.class,
                () -> ImageGenerator.randomPixels(0, 4));
        assertThrows(IllegalArgumentException.class,
                () -> ImageGenerator.randomColour(3, -1));
    }
}
