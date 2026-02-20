package bot;

import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;

public class VisionService {

    private final Robot robot;
    private final Rectangle captureArea;

    public VisionService(Rectangle captureArea) throws AWTException {
        this.robot = new Robot();
        this.captureArea = captureArea;
    }

    public Mat captureScreen() {
        BufferedImage image = robot.createScreenCapture(captureArea);
        byte[] data = ((DataBufferByte) image.getRaster().getDataBuffer()).getData();

        Mat mat = new Mat(
                image.getHeight(),
                image.getWidth(),
                CvType.CV_8UC3
        );
        mat.put(0, 0, data);
        return mat;
    }

    public boolean isTriggerFound(Mat screen, Trigger trigger) {
        Mat result = new Mat();
        Imgproc.matchTemplate(
                screen,
                trigger.getTemplate(),
                result,
                Imgproc.TM_CCOEFF_NORMED
        );

        Core.MinMaxLocResult r = Core.minMaxLoc(result);
        return r.maxVal >= trigger.getThreshold();
    }
}
