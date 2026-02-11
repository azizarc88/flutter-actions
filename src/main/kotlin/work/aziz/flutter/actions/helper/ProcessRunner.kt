package work.aziz.flutter.actions.helper

import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.process.KillableProcessHandler
import com.intellij.execution.process.ProcessAdapter
import com.intellij.execution.process.ProcessEvent
import com.intellij.execution.process.ProcessHandler
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Key
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.ui.JBColor
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.content.Content
import com.intellij.ui.content.ContentFactory
import com.intellij.util.EnvironmentUtil
import com.intellij.util.ui.JBUI
import work.aziz.flutter.actions.settings.CustomCommand
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Component
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.Insets
import java.awt.RenderingHints
import java.nio.charset.StandardCharsets
import javax.swing.JScrollPane
import javax.swing.JTextArea
import javax.swing.border.Border

class ProcessRunner {
    private fun generateToolWindow(project: Project, projectName: String): List<Component> {
        val toolWindowManager = ToolWindowManager.getInstance(project)
        val toolWindowId = "flutter_actions"
        var toolWindow = toolWindowManager.getToolWindow(toolWindowId)

        if (toolWindow == null) {
            toolWindow = toolWindowManager.registerToolWindow(toolWindowId) {}
            toolWindow.title = "Flutter Actions"
        }

        val contentManager = toolWindow.contentManager
        var existingContent: Content? = null

        // 🔹 Check if a tab with the same command already exists
        for (i in 0 until contentManager.contentCount) {
            val content = contentManager.getContent(i)
            if (content?.displayName == projectName) {
                existingContent = content
                break
            }
        }

        val textArea: JTextArea
        val scrollPane: JScrollPane

        if (existingContent != null) {
            scrollPane = existingContent.component as JScrollPane
            textArea = (scrollPane.viewport.view as JTextArea)
            textArea.text = ""
            contentManager.setSelectedContent(existingContent)
        } else {
            textArea = JTextArea().apply { isEditable = false }
            scrollPane = JBScrollPane(textArea)
            val contentFactory = ContentFactory.getInstance()
            val newContent = contentFactory.createContent(scrollPane, projectName, false)
            contentManager.addContent(newContent)
            contentManager.setSelectedContent(newContent)
        }

        textArea.border = JBUI.Borders.empty(10)

        ApplicationManager.getApplication().invokeLater {
            toolWindow.activate(null)
        }

        return listOf(textArea, scrollPane)
    }

    fun runFlutterCommand(
        project: Project,
        dartSdk: String,
        command: List<String>,
        workingDirectory: String
    ) {
        val projectName = YamlReader.from(workingDirectory)["name"] as String
        val components = generateToolWindow(project, projectName)

        val commandList = listOf("$dartSdk/${command.first()}") + command.subList(1, command.size)
        runCommand(commandList, workingDirectory, components, dartSdk)
    }

    fun runMelosCommand(
        project: Project,
        dartSdk: String,
        command: List<String>,
        workingDirectory: String
    ) {
        val projectName = YamlReader.from(workingDirectory)["name"] as String
        val components = generateToolWindow(project, projectName)
        val commandList = command + listOf("--sdk-path", dartSdk)

        runCommand(commandList, workingDirectory, components, "$dartSdk/bin")
    }

    fun runCustomCommand(
        project: Project,
        dartSdk: String,
        command: CustomCommand,
        workingDirectory: String
    ) {
        val directory: String = if (command.useRootDirectory) {
            project.basePath ?: ""
        } else {
            workingDirectory
        }

        val projectName = YamlReader.from(directory)["name"] as String? ?: "Custom Command"
        val components = generateToolWindow(project, projectName)

        runCommand(command.command.split(" "), directory, components, dartSdk)
    }

    private fun runCommand(
        command: List<String>,
        workingDirectory: String,
        component: List<Component>,
        path: String
    ) {
        val textArea = component[0] as JTextArea
        val scrollPane = component[1] as JScrollPane

        val systemPath = EnvironmentUtil.getValue("PATH") ?: ""
        val commandLine =
            GeneralCommandLine(command.first())
                .withParameters(command.subList(1, command.size))
                .withWorkDirectory(workingDirectory)
                .withParentEnvironmentType(GeneralCommandLine.ParentEnvironmentType.CONSOLE)
                .withEnvironment(EnvironmentUtil.getEnvironmentMap())
                .withCharset(StandardCharsets.UTF_8)
        commandLine.environment["PATH"] = "$path:$systemPath"
        val process = commandLine.createProcess()

        textArea.append("Running in: $workingDirectory\n\n")

        ApplicationManager.getApplication().executeOnPooledThread {
            try {
                val processHandler: ProcessHandler = KillableProcessHandler(
                    process,
                    commandLine.commandLineString
                )

                processHandler.addProcessListener(object : ProcessAdapter() {
                    override fun onTextAvailable(event: ProcessEvent, outputType: Key<*>) {
                        ApplicationManager.getApplication().invokeLater {
                            scrollPane.border = RoundedBorder(JBColor.ORANGE, 2)

                            textArea.append(event.text)
                            textArea.caretPosition = textArea.document.length
                        }
                    }

                    override fun processTerminated(event: ProcessEvent) {
                        if (event.exitCode == 0) {
                            scrollPane.border = JBUI.Borders.empty(2)
                        } else {
                            scrollPane.border = RoundedBorder(JBColor.RED, 2)
                        }

                        val file =
                            LocalFileSystem.getInstance().refreshAndFindFileByPath(workingDirectory)
                        file?.refresh(true, true)

                        processHandler.destroyProcess()
                    }
                })

                processHandler.startNotify()
            } catch (e: Exception) {
                ApplicationManager.getApplication().invokeLater {
                    textArea.text = "Error executing command: ${e.message}"
                    scrollPane.border = RoundedBorder(JBColor.RED, 2)
                }
            }
        }
    }

    class RoundedBorder(
        private val color: Color,
        private val thickness: Int,
        private val radius: Int = 8
    ) :
        Border {
        override fun paintBorder(
            c: Component,
            g: Graphics,
            x: Int,
            y: Int,
            width: Int,
            height: Int
        ) {
            val g2 = g as Graphics2D
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

            val strokeThickness = thickness.toFloat()
            g2.stroke = BasicStroke(strokeThickness)
            g2.color = color

            // Draw rounded rectangle border
            g2.drawRoundRect(
                x + thickness / 2, y + thickness / 2,
                width - thickness, height - thickness,
                radius, radius
            )
        }

        override fun getBorderInsets(c: Component?): Insets {
            return JBUI.insets(thickness, thickness, thickness, thickness)
        }

        override fun isBorderOpaque(): Boolean = false
    }
}