package cn.enaium.mineconf.java;

import cn.enaium.mineconf.core.MineConfLoader;
import org.junit.jupiter.api.Test;

/**
 * @author Enaium
 */
public class MineConfLoaderTest {
    @Test
    public void loader() {
        System.setProperty("user.dir", java.nio.file.Paths.get("run").toAbsolutePath().toString());
        MineConfLoader.load();
    }
}
