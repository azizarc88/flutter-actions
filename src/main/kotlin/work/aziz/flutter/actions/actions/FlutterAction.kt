package work.aziz.flutter.actions.actions

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.project.Project
import work.aziz.flutter.actions.helper.ProcessRunner
import work.aziz.flutter.actions.settings.CustomCommand

class FlutterAction(
    title: String,
    private val commands: List<String>,
    private val dartSdkPath: String,
    private val workingDirectory: String
) : AnAction(title) {
    override fun actionPerformed(e: AnActionEvent) {
        val project: Project? = e.project
        if (project == null) {
            println("No project found")
            return
        }

        FileDocumentManager.getInstance().saveAllDocuments()

        ProcessRunner().runFlutterCommand(project, "$dartSdkPath/bin", commands, workingDirectory)
    }
}

class MelosAction(
    title: String,
    private val commands: List<String>,
    private val dartSdkPath: String,
    private val workingDirectory: String
) : AnAction(title) {
    override fun actionPerformed(e: AnActionEvent) {
        val project: Project? = e.project
        if (project == null) {
            println("No project found")
            return
        }

        FileDocumentManager.getInstance().saveAllDocuments()

        ProcessRunner().runMelosCommand(project, dartSdkPath, commands, workingDirectory)
    }
}

class CustomAction(
    private val command: CustomCommand,
    private val dartSdkPath: String,
    private val workingDirectory: String
) : AnAction(command.name) {
    override fun actionPerformed(e: AnActionEvent) {
        val project: Project? = e.project
        if (project == null) {
            println("No project found")
            return
        }

        FileDocumentManager.getInstance().saveAllDocuments()

        ProcessRunner().runCustomCommand(project, "$dartSdkPath/bin", command, workingDirectory)
    }
}