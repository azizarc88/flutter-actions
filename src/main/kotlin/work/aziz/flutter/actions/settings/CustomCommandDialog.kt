package work.aziz.flutter.actions.settings

import com.intellij.openapi.ui.DialogWrapper
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.dsl.builder.*
import javax.swing.JComponent
import javax.swing.JPanel
import com.intellij.ui.components.JBTextField

class CustomCommandDialog(name: String = "", command: String = "", useRootDirectory: Boolean = false) : DialogWrapper(true) {

    private val nameField = JBTextField(name,20)
    private val commandField = JBTextField(command,20)
    private val useRootDirectoryCheckbox =JBCheckBox("Use root directory", useRootDirectory)

    init {
        title = "Add New Command"
        init()
    }

    override fun createCenterPanel(): JComponent {
        return panel {
            row("Name:") { cell(nameField,).focused() }
            row("Command:") { cell(commandField) }
            row { cell(useRootDirectoryCheckbox) }
        }
    }

    fun getCommand(): CustomCommand? {
        return if (isOK) {
            CustomCommand(nameField.text.trim(), commandField.text.trim(), useRootDirectoryCheckbox.isSelected)
        } else {
            null
        }
    }
}