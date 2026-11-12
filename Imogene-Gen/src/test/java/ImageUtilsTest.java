import com.utils.BitMapImage;
import com.utils.ImageUtils;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ImageUtilsTest {

    @Test
    void invertReversesEachRgbChannel() {
        BitMapImage result = ImageUtils.invert(new BitMapImage(new int[][][]{
                {{0, 10, 255}, {40, 100, 200}}
        }));

        assertArrayEquals(new int[]{255, 245, 0}, result.getRgb()[0][0]);
        assertArrayEquals(new int[]{215, 155, 55}, result.getRgb()[0][1]);
    }

    @Test
    void grayscaleProducesEqualChannels() {
        BitMapImage result = ImageUtils.grayscale(new BitMapImage(new int[][][]{
                {{30, 90, 150}}
        }));

        int[] pixel = result.getRgb()[0][0];
        assertEquals(pixel[0], pixel[1]);
        assertEquals(pixel[1], pixel[2]);
    }

    @Test
    void rgbBalancingPreservesDimensionsAndChannelRange() {
        BitMapImage result = ImageUtils.rgbBalancing(new BitMapImage(new int[][][]{
                {{255, 100, 20}, {0, 50, 200}}
        }), 0.6, 0.2, 0.2);

        assertEquals(2, result.getWidth());
        assertEquals(1, result.getHeight());
        for (int[] pixel : result.getRgb()[0]) {
            for (int channel : pixel) {
                assertTrue(channel >= 0 && channel <= 255);
            }
        }
    }

    @Test
    void spectralProjectionPreservesDimensionsAndChannelRange() {
        BitMapImage result = ImageUtils.spectralProjection(new BitMapImage(new int[][][]{
                {{255, 0, 0}, {0, 255, 0}}
        }), "Red", "Blue");

        assertEquals(2, result.getWidth());
        assertEquals(1, result.getHeight());
        for (int[] pixel : result.getRgb()[0]) {
            for (int channel : pixel) {
                assertTrue(channel >= 0 && channel <= 255);
            }
        }
    }
}
