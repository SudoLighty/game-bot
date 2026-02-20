package bot;

import org.opencv.core.Mat;
import org.opencv.imgcodecs.Imgcodecs;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public class Trigger {

    private final String name;
    private final Mat template;
    private final double threshold;

    public Trigger(String name, String resourcePath, double threshold) {
        this.name = name;
        this.threshold = threshold;
        this.template = loadFromResources(resourcePath);

        if (this.template.empty()) {
            throw new RuntimeException("Не удалось загрузить триггер: " + resourcePath);
        }
    }

    private Mat loadFromResources(String path) {
        try {
            InputStream is = getClass().getClassLoader().getResourceAsStream(path);
            if (is == null) {
                throw new RuntimeException("Ресурс не найден: " + path);
            }

            File temp = File.createTempFile("trigger_", ".png");
            temp.deleteOnExit();
            Files.copy(is, temp.toPath(), StandardCopyOption.REPLACE_EXISTING);

            return Imgcodecs.imread(temp.getAbsolutePath());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public String getName() {
        return name;
    }

    public Mat getTemplate() {
        return template;
    }

    public double getThreshold() {
        return threshold;
    }
}
