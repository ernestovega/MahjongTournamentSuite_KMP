package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableDivider
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableRow
import com.etologic.mahjongtournamentsuite.presentation.components.FocusHighlightContainer
import com.etologic.mahjongtournamentsuite.presentation.components.LocalMtsCardColor
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerPhoto
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerPhotoPlaceholder
import com.etologic.mahjongtournamentsuite.presentation.components.ProfilePhoto
import com.etologic.mahjongtournamentsuite.presentation.components.activateOnEnter
import com.etologic.mahjongtournamentsuite.presentation.components.verticalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.platform.SelectedImage
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasizedIf
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.photoWithTextScale
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.all_countries
import mahjongtournamentsuite.adminapp.generated.resources.close
import mahjongtournamentsuite.adminapp.generated.resources.country
import mahjongtournamentsuite.adminapp.generated.resources.edit
import mahjongtournamentsuite.adminapp.generated.resources.ema_number
import mahjongtournamentsuite.adminapp.generated.resources.name
import mahjongtournamentsuite.adminapp.generated.resources.only_admins_can_edit_the_player
import mahjongtournamentsuite.adminapp.generated.resources.photo
import mahjongtournamentsuite.adminapp.generated.resources.photo_choose
import mahjongtournamentsuite.adminapp.generated.resources.photo_choose_new
import mahjongtournamentsuite.adminapp.generated.resources.photo_error_size
import mahjongtournamentsuite.adminapp.generated.resources.photo_error_type
import mahjongtournamentsuite.adminapp.generated.resources.photo_of
import mahjongtournamentsuite.adminapp.generated.resources.player
import mahjongtournamentsuite.adminapp.generated.resources.player_active
import mahjongtournamentsuite.adminapp.generated.resources.player_disabled
import mahjongtournamentsuite.adminapp.generated.resources.reactivate_player
import mahjongtournamentsuite.adminapp.generated.resources.status
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton as IconButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton as TextButton

/** A row of the grouped list: the country of a group, or one of its players. */
internal sealed interface PlayerBaseEntry {
    data class Header(val code: String, val count: Int) : PlayerBaseEntry

    data class Item(val player: Player, val first: Boolean, val last: Boolean) : PlayerBaseEntry
}

/** A country of the filters panel: its code, its name in the language of the app, and its players in the base. */
internal data class CountryOption(val code: String, val name: String, val count: Int)

/** The keys of the sections of the form of an EMA player. */
internal const val PLAYER_SECTION_PLAYER = "player"

internal const val PLAYER_SECTION_STATUS = "status"

private val PlayerFormPhotoSize = 120.dp

/** The photo at the top of the form of a player, centered, with the button that chooses another one. */
@Composable
internal fun PlayerFormPhoto(photoUrl: String?, playerName: String, hasPhoto: Boolean, enabled: Boolean, onChoose: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = MtsTheme.spacing.lg), horizontalAlignment = Alignment.CenterHorizontally) {
        ProfilePhoto(photoUrl = photoUrl, name = playerName, size = PlayerFormPhotoSize)
        TextButton(enabled = enabled, onClick = onChoose) {
            ButtonText(stringResource(if (hasPhoto) Res.string.photo_choose_new else Res.string.photo_choose))
        }
    }
}

internal val FiltersPanelWidth = 288.dp

internal val DetailsPanelWidth = 360.dp

/** A country of the filters panel. A tap selects it or takes it out; "All countries" ([code] null) clears them. */
@Composable
internal fun CountryFilterRow(code: String?, name: String, count: Int, selected: Boolean, description: String, onClick: () -> Unit) {
    DataTableRow(
        modifier = Modifier.semantics { contentDescription = description },
        onClick = onClick,
        highlighted = selected,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
            if (code == null) {
                Icon(Icons.Default.Public, contentDescription = null, Modifier.size(20.dp.withTextScale()))
            } else {
                CountryFlag(code = code, tooltip = false)
            }
        }
        Text(
            name,
            modifier = Modifier.weight(1f),
            style = LocalTextStyle.current.emphasizedIf(selected),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(count.toString(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The button of a phone that opens the filters: the chosen countries, or All countries, and how many other filters are on. */
@Composable
internal fun CountryFiltersButton(countries: List<String>, otherFilters: Int, onClick: () -> Unit) {
    val countriesText = if (countries.isEmpty()) stringResource(Res.string.all_countries) else countries.joinToString(", ")
    // Not a button with a capital text: it reads like a field that shows the chosen countries.
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = panelColor(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.FilterList, contentDescription = null, Modifier.size(20.dp.withTextScale()), tint = MaterialTheme.colorScheme.primary)
            Text(
                countriesText,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (otherFilters > 0) {
                Text(
                    "+$otherFilters",
                    modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary).padding(horizontal = 8.dp, vertical = 2.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

/** The title of a country in the list. It stays at the top while the list scrolls through its players. */
@Composable
internal fun CountryGroupHeader(code: String, name: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CountryFlag(code = code, tooltip = false)
        Text(name, style = MaterialTheme.typography.titleSmall.emphasized())
        Text("· $count", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A player of a country group. The rows of a group make one card: the first rounds its top, the last its bottom. */
@Composable
internal fun PlayerGroupRow(
    player: Player,
    first: Boolean,
    last: Boolean,
    compact: Boolean,
    selected: Boolean,
    checkable: Boolean,
    checked: Boolean,
    checkEnabled: Boolean,
    onCheckedChange: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = MaterialTheme.shapes.medium
    val none = CornerSize(0.dp)
    val shape = cardShape.copy(
        topStart = if (first) cardShape.topStart else none,
        topEnd = if (first) cardShape.topEnd else none,
        bottomStart = if (last) cardShape.bottomStart else none,
        bottomEnd = if (last) cardShape.bottomEnd else none,
    )
    Column(Modifier.padding(bottom = if (last) 8.dp else 0.dp).clip(shape).background(panelColor())) {
        DataTableRow(
            modifier = modifier,
            onClick = onClick,
            highlighted = selected,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
            if (checkable) {
                val checkDescription = "${player.displayName} ${player.emaId}"
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onCheckedChange() },
                    enabled = checkEnabled,
                    modifier = Modifier.semantics { contentDescription = checkDescription },
                )
            }
            PlayerPhoto(player.photoUrl, player.displayName, PlayerPhotoSize.photoWithTextScale())
            if (compact) {
                Column(Modifier.weight(1f)) {
                    Text(player.displayName, maxLines = 2, overflow = TextOverflow.Ellipsis, style = player.rowTextStyle().emphasized())
                    Text(
                        "EMA ${player.emaId}",
                        style = MaterialTheme.typography.bodySmall.merge(player.rowTextStyle()),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                PlayerStatusTags(player, iconsOnly = true)
            } else {
                Text(
                    player.displayName,
                    modifier = Modifier.weight(1f),
                    style = player.rowTextStyle().emphasized(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                PlayerStatusTags(player, iconsOnly = false)
                Text(
                    player.emaId,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = player.rowTextStyle(),
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(PlayerEmaColumnWidth),
                )
            }
        }
        if (!last) DataTableDivider()
    }
}

/** Deactivated, as a small tag. A phone shows only its icon. */
@Composable
private fun PlayerStatusTags(player: Player, iconsOnly: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (player.disabled) {
            StatusTag(
                Icons.Default.Block,
                stringResource(Res.string.player_disabled),
                iconsOnly,
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatusTag(icon: ImageVector, text: String, iconOnly: Boolean, container: Color, content: Color) {
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(container)
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .then(if (iconOnly) Modifier.semantics { contentDescription = text } else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp.withTextScale()))
        if (!iconOnly) Text(text, style = MaterialTheme.typography.labelMedium, color = content)
    }
}

/**
 * The details of a player, to read: the photo on a band of the header color, the name and the country, and the EMA
 * number and the status. Edit opens the fields in a dialog. Reactivate saves at once.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EmaPlayerProfile(
    player: Player,
    countryName: String,
    canEdit: Boolean,
    canReactivate: Boolean,
    busy: Boolean,
    onEdit: () -> Unit,
    onChoosePhoto: () -> Unit,
    onReactivate: () -> Unit,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    MtsCard(modifier) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier.fillMaxSize().verticalScrollWithIndicators(scrollState, MtsScrollbar.Overlay),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().height(ProfileBandHeight).background(MtsTheme.colors.header)) {
                if (onClose != null) {
                    IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopStart).padding(4.dp)) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.close), tint = MtsTheme.colors.onHeader)
                    }
                }
                if (canEdit) {
                    TextButton(
                        onClick = onEdit,
                        enabled = !busy,
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = MtsTheme.colors.onHeader),
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, Modifier.size(18.dp.withTextScale()))
                        ButtonText(stringResource(Res.string.edit), Modifier.padding(start = 8.dp))
                    }
                }
            }
            Box(Modifier.offset(y = -(ProfilePhotoSize / 2))) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(panelColor())
                        .padding(4.dp),
                ) {
                    PlayerPhoto(player.photoUrl, player.displayName, ProfilePhotoSize)
                }
                if (canEdit) {
                    IconButton(
                        onClick = onChoosePhoto,
                        enabled = !busy,
                        modifier = Modifier.align(Alignment.BottomEnd),
                        buttonModifier = Modifier.size(40.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(
                            Icons.Default.PhotoCamera,
                            contentDescription = stringResource(if (player.photoUrl.isNullOrBlank()) Res.string.photo_choose else Res.string.photo_choose_new),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp.withTextScale()),
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().offset(y = -(ProfilePhotoSize / 2)).padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    player.displayName,
                    style = (MaterialTheme.typography.titleLarge.merge(player.rowTextStyle())).emphasized().holdingTitle(),
                    textAlign = TextAlign.Center,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CountryFlag(code = player.country, tooltip = false)
                    Text(countryName, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(12.dp))
                ProfileFact(stringResource(Res.string.ema_number)) { Text(player.emaId, style = LocalTextStyle.current.emphasized()) }
                ProfileFact(stringResource(Res.string.status)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier.size(8.dp).clip(CircleShape)
                                .background(if (player.disabled) MaterialTheme.colorScheme.onSurfaceVariant else MtsTheme.colors.gain),
                        )
                        Text(stringResource(if (player.disabled) Res.string.player_disabled else Res.string.player_active), style = LocalTextStyle.current.emphasized())
                    }
                }
                if (canEdit) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (player.disabled && canReactivate) {
                            OutlinedButton(onClick = onReactivate, enabled = !busy) {
                                Icon(Icons.Default.Restore, contentDescription = null, Modifier.size(18.dp.withTextScale()))
                                ButtonText(stringResource(Res.string.reactivate_player), Modifier.padding(start = 8.dp))
                            }
                        }
                    }
                } else {
                    Text(
                        stringResource(Res.string.only_admins_can_edit_the_player),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileFact(label: String, value: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, modifier = Modifier.width(120.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            value()
        }
        DataTableDivider()
    }
}

/** The color of the card around (or of the cards of the app on the page), for the panels and the rows of the groups. */
@Composable
private fun panelColor(): Color = LocalMtsCardColor.current.takeOrElse { MtsCardDefaults.containerColor(MtsCardStyle.Raised) }

private val ProfileBandHeight = 112.dp

private val ProfilePhotoSize = 120.dp

/** A deactivated player is grey and crossed out in the list. */
@Composable
private fun Player.rowTextStyle(): TextStyle = if (disabled) {
    LocalTextStyle.current.copy(
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
        textDecoration = TextDecoration.LineThrough,
    )
} else {
    LocalTextStyle.current
}

internal val PlayerPhotoSize = 40.dp

internal val PlayerPhotoColumnWidth = 48.dp

/** The width of a photo column: [PlayerPhotoColumnWidth] with room for the photo grown with the letters. */
@Composable
internal fun playerPhotoColumnWidth(): Dp = PlayerPhotoColumnWidth + PlayerPhotoSize.photoWithTextScale() - PlayerPhotoSize

private val PlayerEmaColumnWidth = 96.dp

private const val MaxPlayerPhotoBytes = 5 * 1024 * 1024

private val SupportedPlayerPhotoTypes = setOf("image/jpeg", "image/png", "image/webp", "image/gif")

@Composable
private fun PlayerPhotoPreview(
    model: Any?,
    playerName: String,
    maxWidth: androidx.compose.ui.unit.Dp,
    maxHeight: androidx.compose.ui.unit.Dp,
    enabled: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val photo: @Composable () -> Unit = {
        if (model == null) {
            PlayerPhotoPlaceholder(160.dp)
        } else {
            AsyncImage(
                model = model,
                contentDescription = stringResource(Res.string.photo_of, playerName),
                contentScale = ContentScale.Fit,
                modifier = Modifier.sizeIn(
                    minWidth = 120.dp,
                    minHeight = 120.dp,
                    maxWidth = maxWidth,
                    maxHeight = maxHeight,
                ),
            )
        }
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        if (onClick == null) {
            photo()
        } else {
            FocusHighlightContainer(
                modifier = Modifier,
                interactionSource = interactionSource,
                lightsUpContent = true,
            ) {
                Box(
                    modifier = Modifier
                        .clickable(
                            enabled = enabled,
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onClick,
                        )
                        .activateOnEnter(enabled = enabled, onClick = onClick),
                ) {
                    photo()
                    if (enabled) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(Res.string.photo_choose_new),
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .padding(8.dp)
                                .size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

internal fun validatePlayerPhoto(image: SelectedImage): UiText? = when {
    image.contentType !in SupportedPlayerPhotoTypes -> UiText.of(Res.string.photo_error_type)
    image.bytes.size > MaxPlayerPhotoBytes -> UiText.of(Res.string.photo_error_size)
    else -> null
}

/** A player has the three-letter code of the EMA, or an empty code when they have no country (a guest). */
internal fun isValidPlayerCountry(code: String): Boolean = code.trim().let { it.isEmpty() || it.matches(Regex("^[A-Za-z]{3}$")) }
