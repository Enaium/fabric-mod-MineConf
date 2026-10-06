package cn.enaium.mineconf.kt

import cn.enaium.mineconf.core.MineConfLoader
import java.nio.file.Paths
import org.junit.jupiter.api.Test

/**
 * @author Enaium
 */
class MineConfLoaderTest {
    @Test
    fun loader() {
        System.setProperty("user.dir", Paths.get("run").toAbsolutePath().toString())
        MineConfLoader.load()
    }
}
