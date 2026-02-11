package work.aziz.flutter.actions.actions

import com.intellij.openapi.actionSystem.ActionGroup
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.Separator
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.OrderRootType
import com.intellij.openapi.roots.libraries.LibraryTablesRegistrar
import com.intellij.openapi.vfs.VirtualFile
import work.aziz.flutter.actions.helper.WorkingDirectory
import work.aziz.flutter.actions.helper.YamlReader
import work.aziz.flutter.actions.settings.PluginSettingsState

class DynamicSubMenuActionGroup : ActionGroup("Flutter Actions", true) {
    override fun update(e: AnActionEvent) {
        val currentFile: VirtualFile? = e.getData(CommonDataKeys.VIRTUAL_FILE)
        if (currentFile != null) {
            val workingDirectory = WorkingDirectory.from(currentFile.path)
            if (workingDirectory != null) {
                val projectName = YamlReader.from(workingDirectory)["name"] as String
                e.presentation.text = "Actions in ${projectName.replace("_", "-")}"
            }
        }

        super.update(e)
    }

    override fun getActionUpdateThread(): ActionUpdateThread {
        return ActionUpdateThread.BGT
    }

    private fun getDartSdk(project: Project): String {
        var dartSdkPath = "";
        val libraryTable = LibraryTablesRegistrar.getInstance().getLibraryTable(project)
        val libraries = libraryTable.libraries.filter { it.name?.contains("Dart SDK") == true }

        libraries.first().getUrls(OrderRootType.CLASSES)
            .first { it.contains("/bin/cache/dart-sdk") }.let {
                dartSdkPath = it.substring(
                    it.indexOf("///") + 2,
                    it.indexOf("/bin/cache/dart-sdk")
                )

            }

        return dartSdkPath
    }

    override fun getChildren(e: AnActionEvent?): Array<AnAction> {
        val settings = PluginSettingsState.instance.state
        val project: Project? = e?.project
        val editor: Editor? = e?.getData(CommonDataKeys.EDITOR)
        val currentFile: VirtualFile? = e?.getData(CommonDataKeys.VIRTUAL_FILE)

        if (project == null || editor == null || currentFile == null) return AnAction.EMPTY_ARRAY

        val actions = mutableListOf<AnAction>()
        val workingDirectory = WorkingDirectory.from(currentFile.path)
        val dartSdkPath = getDartSdk(project)

        if (workingDirectory != null) {
            actions.add(Separator.create("Flutter Commands"))
            val dynamicItems = listOf(
                FlutterAction(
                    "Run pub get",
                    listOf("dart", "pub", "get"),
                    dartSdkPath,
                    workingDirectory
                ),
                FlutterAction(
                    "Run flutter doctor",
                    listOf("flutter", "doctor", "--verbose"),
                    dartSdkPath,
                    workingDirectory
                ),
                FlutterAction(
                    "Run build runner",
                    listOf("dart", "run", "build_runner", "build", "--delete-conflicting-outputs"),
                    dartSdkPath,
                    workingDirectory
                ),
                FlutterAction(
                    "Run build runner only for ${currentFile.parent.path.substringAfterLast("/")}",
                    listOf(
                        "dart",
                        "run",
                        "build_runner",
                        "build",
                        "--delete-conflicting-outputs",
                        "--build-filter=${currentFile.parent.path}/*.dart"
                    ),
                    dartSdkPath,
                    workingDirectory
                ),
                FlutterAction(
                    "Run flutter clean",
                    listOf("flutter", "clean"),
                    dartSdkPath,
                    workingDirectory
                ),
                FlutterAction(
                    "Run melos activate",
                    listOf("dart", "pub", "global", "activate", "melos"),
                    dartSdkPath,
                    workingDirectory,
                ),
            )

            for (item in dynamicItems) {
                actions.add(item)
            }
        }

        if (settings.customCommands.isNotEmpty()) {
            actions.add(Separator.create("Custom Commands"))
            for (command in settings.customCommands) {
                actions.add(CustomAction(command, dartSdkPath, workingDirectory ?: ""))
            }
        }

        val melosDirectory = WorkingDirectory.from(currentFile.path, "melos.yaml")

        if (melosDirectory != null) {
            val projectName = YamlReader.from(workingDirectory ?: melosDirectory)["name"] as String

            actions.add(Separator.create("Melos Scripts in $projectName"))

            val yaml = YamlReader.from(melosDirectory, "melos.yaml")
            val melos = yaml["scripts"] as LinkedHashMap<*, *>
            for (script in melos) {
                var addScript = true;
                val scriptName = script.key as String
                val scriptValue = script.value as Map<*, *>
                if (settings.respectPackageFilters && scriptValue.containsKey("packageFilters")) {
                    val packageFilters = scriptValue["packageFilters"] as LinkedHashMap<*, *>
                    if (packageFilters.containsKey("scope")) {
                        val scope = packageFilters["scope"] as String
                        if (scope != projectName) {
                            addScript = false
                        }
                    }
                }

                if (addScript) {
                    actions.add(
                        MelosAction(
                            "Melos ${scriptName.replace("_", "-")}",
                            listOf("melos", "run", scriptName),
                            dartSdkPath,
                            melosDirectory
                        )
                    )
                }
            }
        }

        return actions.toTypedArray()
    }
}