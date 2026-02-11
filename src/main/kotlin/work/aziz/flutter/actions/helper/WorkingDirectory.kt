package work.aziz.flutter.actions.helper

import org.yaml.snakeyaml.Yaml
import java.io.File

class WorkingDirectory {
    companion object {
        fun from(startingPath: String, checkFile: String = "pubspec.yaml"): String? {
            var currentDir = File(startingPath).absoluteFile

            while (currentDir.parentFile != null) {
                if (File(currentDir, checkFile).exists()) {
                    return currentDir.absolutePath
                }
                currentDir = currentDir.parentFile!!
            }

            return null
        }
    }
}