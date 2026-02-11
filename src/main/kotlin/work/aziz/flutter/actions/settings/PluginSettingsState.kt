package work.aziz.flutter.actions.settings

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import com.intellij.openapi.components.*
import com.intellij.openapi.project.Project

@Service
@State(
    name = "FlutterActionsSettings",
    storages = [Storage("flutter_actions_settings.xml")]
)
class PluginSettingsState : PersistentStateComponent<PluginSettingsState> {

    var customCommands: MutableList<CustomCommand> = mutableListOf()
    var respectPackageFilters: Boolean = true

    override fun getState(): PluginSettingsState = this

    override fun loadState(state: PluginSettingsState) {
        this.customCommands = state.customCommands
        this.respectPackageFilters = state.respectPackageFilters
    }

    companion object {
        val instance: PluginSettingsState
            get() = service()
    }
}