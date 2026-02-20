import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import nu.pattern.OpenCV;
import org.opencv.core.*;
import org.opencv.core.Point;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;

import java.awt.*;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.util.Base64;

public class Main {

    static final int SCREEN_WIDTH = (int) Toolkit.getDefaultToolkit().getScreenSize().getWidth();
    static final int SCREEN_HEIGHT = (int) Toolkit.getDefaultToolkit().getScreenSize().getHeight();
    static final int MAX_DURATION_MS = 7000; // 100% = 7 секунд
    static Robot robot;

    public static Mat captureScreen() {
        try {
            Rectangle screenRect = new Rectangle(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);
            BufferedImage img = robot.createScreenCapture(screenRect);
            BufferedImage bgrImg = new BufferedImage(SCREEN_WIDTH, SCREEN_HEIGHT, BufferedImage.TYPE_3BYTE_BGR);

            Graphics2D g = bgrImg.createGraphics();
            g.drawImage(img, 0, 0, null);
            g.dispose();

            byte[] pixels = ((DataBufferByte) bgrImg.getRaster().getDataBuffer()).getData();
            Mat mat = new Mat(SCREEN_HEIGHT, SCREEN_WIDTH, CvType.CV_8UC3);
            mat.put(0, 0, pixels);
            return mat;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static boolean found(Mat screen, Mat template) {
        if (template.empty()) return false;

        Mat grayScreen = new Mat();
        Mat grayTemplate = new Mat();

        Imgproc.cvtColor(screen, grayScreen, Imgproc.COLOR_BGR2GRAY);
        Imgproc.cvtColor(template, grayTemplate, Imgproc.COLOR_BGR2GRAY);

        Mat result = new Mat();
        Imgproc.matchTemplate(grayScreen, grayTemplate, result, Imgproc.TM_CCOEFF_NORMED);
        Core.MinMaxLocResult mmr = Core.minMaxLoc(result);

        if (mmr.maxVal > 0.85) {
            Imgproc.rectangle(screen, mmr.maxLoc,
                    new Point(mmr.maxLoc.x + template.cols(), mmr.maxLoc.y + template.rows()),
                    new Scalar(0, 255, 0), 2);
            return true;
        }
        return false;
    }

    public static String describeGameSituation(Mat frame, GoogleAiGeminiChatModel gemini) {
        MatOfByte buf = new MatOfByte();
        Imgcodecs.imencode(".jpg", frame, buf);
        String base64Image = Base64.getEncoder().encodeToString(buf.toArray());

        UserMessage userMessage = UserMessage.from(
                dev.langchain4j.data.message.TextContent.from(
                        "Ты — помощник в видеоигре. Рассчитай движение только используя Лево, Право, Вперед и Назад. " +
                                "Ответ строго в формате: Лево 40%, Право 30%, Вперед 20%"
                ),
                ImageContent.from(base64Image, "image/jpeg")
        );

        return gemini.generate(userMessage).content().text();
    }

    private static void executeInstruction(String instruction) throws Exception {

        String[] parts = instruction.split(",");

        for (String part : parts) {
            part = part.trim().replace(":", " ");

            String[] tokens = part.split(" ");
            if (tokens.length < 2) continue;

            String direction = tokens[0].trim();
            String percentStr = tokens[1].replace("%", "").trim();

            int percent;

            try {
                percent = Integer.parseInt(percentStr);
            } catch (Exception e) {
                continue;
            }

            int duration = (MAX_DURATION_MS * percent) / 100;
            int keyCode = getKeyCode(direction);

            if (keyCode != -1) {
                robot.keyPress(keyCode);
                Thread.sleep(duration);
                robot.keyRelease(keyCode);
                Thread.sleep(100);
            }
        }
    }

    private static int getKeyCode(String direction) {
        switch (direction.toLowerCase()) {
            case "лево":
            case "влево":
                return KeyEvent.VK_A;
            case "право":
            case "вправо":
                return KeyEvent.VK_D;
            case "вперед":
            case "вперёд":
                return KeyEvent.VK_W;
            case "назад":
                return KeyEvent.VK_S;
            default:
                return -1;
        }
    }

    public static void main(String[] args) throws Exception {
        OpenCV.loadLocally();

        boolean answered = false;

        GoogleAiGeminiChatModel gemini = GoogleAiGeminiChatModel.builder()
                .apiKey("YOUR_API_KEY")
                .modelName("gemini-2.5-flash")
                .logRequestsAndResponses(true)
                .build();

        robot = new Robot();
        System.out.println("Запуск... Разрешение: " + SCREEN_WIDTH + "x" + SCREEN_HEIGHT);

        Mat startTpl = Imgcodecs.imread("src/main/triggers/start.png");
        Mat changeTpl = Imgcodecs.imread("src/main/triggers/floorswapicon.png");
        Mat floorcleared = Imgcodecs.imread("src/main/triggers/floorcleared.png");

        if (startTpl.empty() || changeTpl.empty() || floorcleared.empty()) {
            System.out.println("ОШИБКА: Проверь файлы в src/main/triggers/");
            return;
        }

        while (true) {
            Mat frame = captureScreen();

            if (found(frame, startTpl)) {
                robot.keyPress(KeyEvent.VK_W);
            }

            if (found(frame, changeTpl)) {
                robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
                robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
                Thread.sleep(5000);
                answered = false;
            }

            if (found(frame, floorcleared)) {
                if (!answered) {
                    String instruction = describeGameSituation(frame, gemini);
                    System.out.println("Gemini ответ: " + instruction);

                    executeInstruction(instruction);

                    answered = true;
                }
                Thread.sleep(50);
            }

            Thread.sleep(100);
        }
    }
}