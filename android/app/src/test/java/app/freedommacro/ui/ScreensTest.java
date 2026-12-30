package app.freedommacro.ui;

import static org.junit.Assert.*;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {29, 33})
public class ScreensTest {
    @Test public void mainScreenOpensAndCollectsDeviceData() throws Exception {
        Robolectric.buildActivity(MainActivity.class).setup();
        Lab.WORK.submit(() -> { }).get();
        assertTrue(Lab.report().contains("Android: "));
    }

    @Test public void overlayOpensAndCloses() { Robolectric.buildService(OverlayService.class).create().destroy(); }
}
