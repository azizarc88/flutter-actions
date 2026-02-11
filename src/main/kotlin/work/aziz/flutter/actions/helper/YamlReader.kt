package work.aziz.flutter.actions.helper

import org.yaml.snakeyaml.Yaml
import java.io.File

class YamlReader {
    companion object {
        fun from(filePath: String, fileName: String = "pubspec.yaml"): Map<String, Any> {
            val yaml = Yaml()
            val path = "$filePath/$fileName";
            val file = File(path)

            if (!file.exists()) {
                println("Error: File not found -> $path")
                return mapOf()
            }

            file.inputStream().use { inputStream ->
                val data: Map<String, Any> = yaml.load(inputStream)
                return data
            }
        }
    }
}