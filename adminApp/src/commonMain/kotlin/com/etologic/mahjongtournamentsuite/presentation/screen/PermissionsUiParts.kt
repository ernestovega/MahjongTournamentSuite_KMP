package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import com.etologic.mahjongtournamentsuite.domain.model.AdminStatus
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.LevelPermissions
import com.etologic.mahjongtournamentsuite.domain.model.ManagedUser
import com.etologic.mahjongtournamentsuite.domain.model.Permission
import com.etologic.mahjongtournamentsuite.domain.model.RolesCatalog
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.presenter.UsersPresenter
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.save

/** The dialogs of the permissions of one account, with their saves. The accounts screen shows them. */
@Composable
internal fun AccountPermissionsFlow(
    user: ManagedUser,
    access: AdminStatus,
    presenter: UsersPresenter,
    onDismiss: () -> Unit,
    onSaved: (ManagedUser) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var catalog by remember { mutableStateOf<RolesCatalog?>(null) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }
    var newRole by remember { mutableStateOf<Pair<GlobalUserRole, Set<Permission>>?>(null) }
    LaunchedEffect(user.uid) {
        when (val result = presenter.loadRoles()) {
            is AppResult.Success -> catalog = result.value
            is AppResult.Failure -> error = result.error.toUiText()
        }
    }

    fun save(levels: Map<GlobalUserRole, LevelPermissions>) {
        scope.launch {
            saving = true
            when (val result = presenter.setUserPermissions(user.uid, levels)) {
                is AppResult.Success -> onSaved(result.value)
                is AppResult.Failure -> error = result.error.toUiText()
            }
            saving = false
        }
    }

    error?.let {
        AppErrorDialog(message = it, onDismiss = {
            error = null
            if (catalog == null) onDismiss()
        })
    }
    val roles = catalog ?: return
    val pending = newRole
    if (pending != null) {
        NewRoleNameDialog(
            catalog = roles,
            initialName = user.alias.ifBlank { user.email.substringBefore('@') },
            saving = saving,
            onDismiss = { newRole = null },
            onConfirm = { name ->
                scope.launch {
                    saving = true
                    when (val created = presenter.createRole(name, pending.first, pending.second)) {
                        is AppResult.Success -> {
                            newRole = null
                            saving = false
                            val levels = RolesCatalog.CUSTOMIZABLE.filter { it in user.roles }.associateWith { level ->
                                if (level == pending.first) LevelPermissions(created.value.id, created.value.permissions) else LevelPermissions(user.customRoleIds[level], null)
                            }
                            save(levels)
                        }
                        is AppResult.Failure -> {
                            error = created.error.toUiText()
                            saving = false
                        }
                    }
                }
            },
        )
        return
    }
    AccountPermissionsDialog(
        user = user,
        catalog = roles,
        access = access,
        saving = saving,
        onDismiss = onDismiss,
        onSave = ::save,
        onSaveAsNewRole = { level, permissions -> newRole = level to permissions },
    )
}

/** How much the name of the role in the field grows at most with the letters of the user. */
internal const val ROLE_VALUE_MAX_SCALE = 1.5f

/** This style grown with the user's letters up to [maxScale] times its size, never more. */
@Composable
@ReadOnlyComposable
internal fun TextStyle.grownAtMost(maxScale: Float): TextStyle {
    val scale = LocalDensity.current.fontScale
    if (scale <= maxScale || !fontSize.isSp) return this
    val factor = maxScale / scale
    return copy(fontSize = fontSize * factor, lineHeight = if (lineHeight.isSp) lineHeight * factor else lineHeight)
}
