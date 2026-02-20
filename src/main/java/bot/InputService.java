package bot;

import java.awt.*;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

public class InputService {

    private final Robot robot;

    public InputService() throws AWTException {
        this.robot = new Robot();
        this.robot.setAutoDelay(5);
    }

    // ===== КЛАВИАТУРА =====

    public void pressKey(int keyCode) {
        robot.keyPress(keyCode);
    }

    public void releaseKey(int keyCode) {
        robot.keyRelease(keyCode);
    }

    public void tapKey(int keyCode) {
        robot.keyPress(keyCode);
        robot.keyRelease(keyCode);
    }

    // ===== МЫШЬ =====

    public void leftClick() {
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
    }

    public void moveMouse(int x, int y) {
        robot.mouseMove(x, y);
    }
}
