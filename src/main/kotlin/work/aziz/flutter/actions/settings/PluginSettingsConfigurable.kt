package work.aziz.flutter.actions.settings

import com.intellij.openapi.options.Configurable
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBList
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.dsl.builder.panel
import com.intellij.util.ui.FormBuilder
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.awt.Component
import java.awt.Dimension
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.*
import javax.swing.border.EmptyBorder

data class CustomCommand(
    var name: String = "",
    var command: String = "",
    var useRootDirectory: Boolean = false
)

class PluginSettingsConfigurable : Configurable {

    private var panel: JPanel? = null
    private var commandList = JBList<CustomCommand>()
    private var respectPackageFilters: JBCheckBox = JBCheckBox(
        "Show melos script only for current selected project file (using package_filters)",
        PluginSettingsState.instance.state.respectPackageFilters
    )
    private var model = DefaultListModel<CustomCommand>()

    override fun getDisplayName(): String = "Flutter Actions"

    private fun createList(): JBList<CustomCommand> {
        commandList.cellRenderer = object : ListCellRenderer<CustomCommand> {
            private val label = JLabel()

            override fun getListCellRendererComponent(
                list: JList<out CustomCommand>,
                value: CustomCommand,
                index: Int,
                isSelected: Boolean,
                cellHasFocus: Boolean
            ): Component {
                if (value.useRootDirectory) {
                    label.text = "${value.name} → ${value.command} (use root directory)"
                } else {
                    label.text = "${value.name} → ${value.command}"
                }

                label.border = JBUI.Borders.empty(6, 8)
                if (isSelected) {
                    label.background = list.selectionBackground
                    label.foreground = list.selectionForeground
                    label.isOpaque = true
                } else {
                    label.background = list.background
                    label.foreground = list.foreground
                }
                return label
            }
        }

        commandList.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                if (e.clickCount == 2) {
                    val selectedIndex = commandList.selectedIndex
                    if (selectedIndex != -1) {
                        val commandName = model[selectedIndex].name
                        val commandValue = model[selectedIndex].command
                        val useRootDirectory = model[selectedIndex].useRootDirectory

                        val dialog = CustomCommandDialog(commandName, commandValue, useRootDirectory)
                        dialog.show()
                        val newCommand = dialog.getCommand()
                        if (newCommand != null) {
                            model[selectedIndex] = newCommand
                            model.set(selectedIndex, newCommand)
                        }
                    }
                }
            }
        })

        return commandList
    }

    private fun commandListComponent(): JComponent {
        val panel = JPanel()
        panel.layout = BorderLayout()
        val content = JBScrollPane(
            createList(),
            JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
            JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED
        );
        content.preferredSize = Dimension(400, 200)
        panel.add(content)

        return panel
    }

    private fun commandActionComponent(): JComponent {
        val settings = PluginSettingsState.instance.state
        return panel {
            row {
                button("Add Command") {
                    val dialog = CustomCommandDialog()
                    dialog.show()
                    val newCommand = dialog.getCommand()
                    if (newCommand != null) {
                        model.addElement(newCommand)
                        settings.customCommands.add(newCommand)
                    }
                }
                button("Remove Selected") {
                    val selected = commandList.selectedValue
                    if (selected != null) {
                        model.removeElement(selected)
                        settings.customCommands.remove(selected)
                    }
                }
            }
        }
    }

    override fun createComponent(): JComponent {
        model.addAll(PluginSettingsState.instance.state.customCommands)
        commandList.model = model
        val panel = FormBuilder.createFormBuilder()
            .addLabeledComponent(
                "Custom commands:",
                commandListComponent(),
                true,
            )
            .addComponent(commandActionComponent(), 4)
            .addComponent(respectPackageFilters, 4)
            .addComponentFillVertically(JPanel(), 0)
            .panel

        return panel!!
    }

    override fun isModified(): Boolean {
        val settings = PluginSettingsState.instance.state
        return settings.customCommands != model ||
                settings.respectPackageFilters != respectPackageFilters.isSelected
    }

    override fun apply() {
        val settings = PluginSettingsState.instance.state
        settings.customCommands = model.elements().toList().toMutableList()
        settings.respectPackageFilters = respectPackageFilters.isSelected
    }

    override fun reset() {
        val settings = PluginSettingsState.instance
        model.clear()
        model.addAll(settings.customCommands)
        respectPackageFilters.isSelected = settings.respectPackageFilters
    }

    override fun disposeUIResources() {
        panel = null
        respectPackageFilters.text = null
        model.clear()
    }
}