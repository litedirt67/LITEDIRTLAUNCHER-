package com.litedirts.launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.litedirts.launcher.core.model.InstallProgress
import com.litedirts.launcher.core.model.ModLoaderType
import com.litedirts.launcher.ui.theme.GlassAccent
import com.litedirts.launcher.ui.theme.GlassAccentBright
import com.litedirts.launcher.ui.theme.GlassAccentDeep
import com.litedirts.launcher.ui.theme.GlassAccentSoft
import com.litedirts.launcher.ui.theme.GlassBevelShadow
import com.litedirts.launcher.ui.theme.GlassBgBottom
import com.litedirts.launcher.ui.theme.GlassBgMid
import com.litedirts.launcher.ui.theme.GlassBgTop
import com.litedirts.launcher.ui.theme.GlassDropShadow
import com.litedirts.launcher.ui.theme.GlassError
import com.litedirts.launcher.ui.theme.GlassHighlightBright
import com.litedirts.launcher.ui.theme.GlassHighlightSoft
import com.litedirts.launcher.ui.theme.GlassRecessedTint
import com.litedirts.launcher.ui.theme.GlassSurfaceLight
import com.litedirts.launcher.ui.theme.GlassSurfaceMid
import com.litedirts.launcher.ui.theme.GlassSurfaceTint
import com.litedirts.launcher.ui.theme.GlassTextMuted
import com.litedirts.launcher.ui.theme.GlassTextPrimary
import com.litedirts.launcher.ui.theme.GlassTextSecondary
import com.litedirts.launcher.ui.theme.JetBrainsMonoFamily
import com.litedirts.launcher.ui.theme.LoaderFabricColor
import com.litedirts.launcher.ui.theme.LoaderForgeColor
import com.litedirts.launcher.ui.theme.LoaderNeoForgeColor
import com.litedirts.launcher.ui.theme.LoaderQuiltColor
import com.litedirts.launcher.ui.theme.LoaderVanillaColor
import com.litedirts.launcher.ui.theme.SpaceGroteskFamily

/**
 * Full-screen cool blue-gray Liquid Glass ambient background with soft specular lighting.
 */
@Composable
fun LiquidGlassCanvas(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(GlassBgTop, GlassBgMid, GlassBgBottom),
                    start = Offset(0f, 0f),
                    end = Offset(1100f, 2000f)
                )
            )
            .drawBehind {
                // Soft upper-left cool silver light bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.08f),
                        radius = size.maxDimension * 0.55f
                    ),
                    center = Offset(size.width * 0.14f, size.height * 0.08f),
                    radius = size.maxDimension * 0.55f
                )
                // Soft lower-right cool ice-blue reflection
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GlassAccentSoft.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.88f),
                        radius = size.maxDimension * 0.48f
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.88f),
                    radius = size.maxDimension * 0.48f
                )
            },
        content = content
    )
}

/**
 * Raised convex 3D Liquid Glass panel with bright silver-white beveled borders,
 * translucent frosted gradient fill, soft inner highlight sheen, and realistic ambient shadow.
 */
@Composable
fun LauncherPanel(
    modifier: Modifier = Modifier,
    containerColor: Color = GlassSurfaceLight,
    borderColor: Color = GlassHighlightBright,
    cornerRadius: Dp = 22.dp,
    elevation: Dp = 10.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val glassFill = Brush.linearGradient(
        colors = listOf(
            containerColor.copy(alpha = 0.78f),
            GlassSurfaceMid.copy(alpha = 0.54f),
            GlassSurfaceTint.copy(alpha = 0.46f)
        ),
        start = Offset(0f, 0f),
        end = Offset(600f, 900f)
    )
    val bevelBrush = Brush.linearGradient(
        colors = listOf(
            borderColor.copy(alpha = 0.94f),
            GlassHighlightSoft.copy(alpha = 0.55f),
            GlassBevelShadow.copy(alpha = 0.48f)
        ),
        start = Offset(0f, 0f),
        end = Offset(650f, 800f)
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = GlassDropShadow.copy(alpha = 0.36f),
                spotColor = GlassDropShadow.copy(alpha = 0.44f)
            )
            .clip(shape)
            .background(glassFill, shape)
            .border(1.35.dp, bevelBrush, shape)
            .drawBehind {
                val r = cornerRadius.toPx()
                // Subtle inner white top-edge specular reflection
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.55f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.32f
                    ),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            .then(clickModifier)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Recessed concave 3D frosted well with inverted bevel shadows (top-left shadow, bottom-right highlight).
 */
@Composable
fun ConcaveGlassWell(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val recessedFill = Brush.linearGradient(
        colors = listOf(
            GlassRecessedTint.copy(alpha = 0.52f),
            GlassSurfaceTint.copy(alpha = 0.42f),
            GlassSurfaceMid.copy(alpha = 0.48f)
        ),
        start = Offset(0f, 0f),
        end = Offset(400f, 600f)
    )
    val concaveBevel = Brush.linearGradient(
        colors = listOf(
            GlassBevelShadow.copy(alpha = 0.62f),
            GlassSurfaceTint.copy(alpha = 0.38f),
            GlassHighlightBright.copy(alpha = 0.88f)
        ),
        start = Offset(0f, 0f),
        end = Offset(450f, 550f)
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(recessedFill, shape)
            .border(1.2.dp, concaveBevel, shape)
            .drawBehind {
                // Soft inner top shadow edge for genuine concave depth
                drawLine(
                    color = GlassDropShadow.copy(alpha = 0.22f),
                    start = Offset(cornerRadius.toPx() * 0.4f, 1.5.dp.toPx()),
                    end = Offset(size.width - cornerRadius.toPx() * 0.4f, 1.5.dp.toPx()),
                    strokeWidth = 2.dp.toPx()
                )
            }
            .padding(contentPadding),
        content = content
    )
}

/**
 * Circular 3D convex Liquid Glass icon control.
 */
@Composable
fun CircularGlassButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    tint: Color = GlassTextPrimary,
    active: Boolean = false,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "circularGlassScale"
    )

    val fill = when {
        !enabled -> Brush.linearGradient(listOf(GlassSurfaceTint.copy(0.4f), GlassRecessedTint.copy(0.4f)))
        active -> Brush.linearGradient(listOf(GlassAccentBright.copy(0.9f), GlassAccent))
        pressed -> Brush.linearGradient(listOf(GlassRecessedTint.copy(0.65f), GlassSurfaceLight.copy(0.75f)))
        else -> Brush.linearGradient(listOf(GlassHighlightBright.copy(0.88f), GlassSurfaceTint.copy(0.58f)))
    }
    val rim = if (active) {
        Brush.linearGradient(listOf(Color.White.copy(0.95f), GlassAccentDeep.copy(0.55f)))
    } else {
        Brush.linearGradient(listOf(Color.White.copy(0.96f), GlassBevelShadow.copy(0.55f)))
    }

    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .shadow(
                elevation = if (pressed) 2.dp else 7.dp,
                shape = CircleShape,
                ambientColor = GlassDropShadow.copy(alpha = 0.35f),
                spotColor = GlassDropShadow.copy(alpha = 0.45f)
            )
            .clip(CircleShape)
            .background(fill, CircleShape)
            .border(1.3.dp, rim, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (!enabled) GlassTextMuted else if (active) Color.White else tint,
            modifier = Modifier.size(size * 0.46f)
        )
    }
}

/**
 * Long pill-shaped 3D Liquid Glass action button with bevel rim, top specular sheen, and tactile press depth.
 */
@Composable
fun LauncherActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    emphasized: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pillBtnScale"
    )

    val fillBrush = when {
        !enabled -> Brush.verticalGradient(listOf(GlassSurfaceTint.copy(0.5f), GlassRecessedTint.copy(0.5f)))
        emphasized -> Brush.verticalGradient(listOf(GlassAccentBright, GlassAccent, GlassAccentDeep))
        else -> Brush.verticalGradient(listOf(GlassHighlightBright.copy(0.88f), GlassSurfaceMid.copy(0.68f)))
    }

    val bevelBrush = when {
        !enabled -> Brush.linearGradient(listOf(GlassHighlightSoft.copy(0.5f), GlassBevelShadow.copy(0.4f)))
        emphasized -> Brush.linearGradient(listOf(Color.White.copy(0.85f), GlassAccentDeep.copy(0.6f)))
        else -> Brush.linearGradient(listOf(Color.White.copy(0.95f), GlassBevelShadow.copy(0.58f)))
    }

    val contentColor = when {
        !enabled -> GlassTextMuted
        emphasized -> Color.White
        else -> GlassTextPrimary
    }

    Row(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = if (!enabled || pressed) 2.dp else 8.dp,
                shape = CircleShape,
                ambientColor = if (emphasized) GlassAccent.copy(alpha = 0.4f) else GlassDropShadow.copy(alpha = 0.35f),
                spotColor = if (emphasized) GlassAccentDeep.copy(alpha = 0.45f) else GlassDropShadow.copy(alpha = 0.42f)
            )
            .clip(CircleShape)
            .background(fillBrush, CircleShape)
            .border(1.3.dp, bevelBrush, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Prominent 3D Liquid Glass pill PLAY / TERMINATE launcher button with circular glass lens icon.
 */
@Composable
fun PlayActionButton(
    isRunning: Boolean,
    enabled: Boolean,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && (enabled || isRunning)) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassPlayScale"
    )

    val topColor by animateColorAsState(
        targetValue = when {
            isRunning -> Color(0xFFEF5366)
            !enabled -> GlassSurfaceTint
            else -> GlassAccentBright
        },
        label = "glassPlayTop"
    )
    val bottomColor by animateColorAsState(
        targetValue = when {
            isRunning -> GlassError
            !enabled -> GlassRecessedTint
            else -> GlassAccentDeep
        },
        label = "glassPlayBottom"
    )

    val contentColor = if (!enabled && !isRunning) GlassTextMuted else Color.White
    val shadowColor = if (isRunning) GlassError else if (enabled) GlassAccent else GlassDropShadow

    Row(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = if (pressed) 4.dp else 14.dp,
                shape = CircleShape,
                ambientColor = shadowColor.copy(alpha = 0.45f),
                spotColor = shadowColor.copy(alpha = 0.55f)
            )
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(topColor, bottomColor)), CircleShape)
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.90f), Color.White.copy(alpha = 0.25f), bottomColor)
                ),
                shape = CircleShape
            )
            .drawBehind {
                // Glossy top-edge arc reflection
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.42f), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.46f
                    ),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled || isRunning,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.14f))
                    ),
                    CircleShape
                )
                .border(1.2.dp, Color.White.copy(alpha = 0.72f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(26.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = if (isRunning) "TERMINATE" else "PLAY",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                letterSpacing = 1.4.sp,
                color = contentColor
            )
            Text(
                text = subtitle,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = contentColor.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Long pill-shaped 3D neumorphic glass switch.
 */
@Composable
fun GlassPillSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glassSwitchThumb"
    )
    val trackTop by animateColorAsState(
        targetValue = if (checked) GlassAccent else GlassRecessedTint,
        label = "glassSwitchTrackTop"
    )
    val trackBottom by animateColorAsState(
        targetValue = if (checked) GlassAccentBright else GlassSurfaceTint,
        label = "glassSwitchTrackBottom"
    )

    Box(
        modifier = modifier
            .width(54.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(trackTop, trackBottom)), CircleShape)
            .border(
                1.2.dp,
                Brush.linearGradient(listOf(GlassBevelShadow.copy(0.6f), GlassHighlightBright.copy(0.9f))),
                CircleShape
            )
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(26.dp)
                .shadow(4.dp, CircleShape, ambientColor = GlassDropShadow.copy(0.45f))
                .background(
                    Brush.verticalGradient(listOf(Color.White, GlassSurfaceMid)),
                    CircleShape
                )
                .border(1.dp, Color.White, CircleShape)
        )
    }
}

@Composable
fun LauncherPageHeader(
    eyebrow: String,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = GlassAccentDeep,
                letterSpacing = 1.6.sp
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = GlassTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = GlassTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actions
        )
    }
}

@Composable
fun LauncherSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = 15.dp)
                    .background(
                        Brush.verticalGradient(listOf(GlassAccentBright, GlassAccentDeep)),
                        CircleShape
                    )
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = GlassTextPrimary
            )
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun ModLoaderTag(
    loader: ModLoaderType,
    loaderVersion: String? = null,
    modifier: Modifier = Modifier
) {
    val accentColor = when (loader) {
        ModLoaderType.VANILLA -> LoaderVanillaColor
        ModLoaderType.FABRIC -> LoaderFabricColor
        ModLoaderType.FORGE -> LoaderForgeColor
        ModLoaderType.QUILT -> LoaderQuiltColor
        ModLoaderType.NEOFORGE -> LoaderNeoForgeColor
    }
    val text = if (!loaderVersion.isNullOrBlank()) {
        "${loader.displayName.uppercase()} $loaderVersion"
    } else {
        loader.displayName.uppercase()
    }

    Box(
        modifier = modifier
            .background(GlassHighlightBright.copy(alpha = 0.72f), CircleShape)
            .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.5.sp,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(GlassHighlightBright.copy(alpha = 0.72f), CircleShape)
            .border(1.dp, color.copy(alpha = 0.45f), CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            fontFamily = SpaceGroteskFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LauncherSegmentedSwitch(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    ConcaveGlassWell(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 999.dp,
        contentPadding = PaddingValues(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) GlassTextPrimary else GlassTextSecondary,
                    label = "glassSegmentText"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (selected) {
                                Modifier.shadow(
                                    elevation = 5.dp,
                                    shape = CircleShape,
                                    ambientColor = GlassDropShadow.copy(0.35f)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clip(CircleShape)
                        .then(
                            if (selected) {
                                Modifier
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(GlassHighlightBright.copy(0.95f), GlassSurfaceMid.copy(0.86f))
                                        ),
                                        CircleShape
                                    )
                                    .border(1.2.dp, Color.White, CircleShape)
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onSelect(index) }
                        .padding(vertical = 9.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun LauncherSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    ConcaveGlassWell(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 999.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = GlassTextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = GlassTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = GlassTextPrimary,
                        fontFamily = JetBrainsMonoFamily
                    ),
                    cursorBrush = SolidColor(GlassAccent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = GlassTextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LauncherProgressBanner(
    progress: InstallProgress,
    modifier: Modifier = Modifier,
    onCancel: (() -> Unit)? = null
) {
    val pct = (progress.fraction * 100f).toInt().coerceIn(0, 100)
    LauncherPanel(
        modifier = modifier.fillMaxWidth(),
        containerColor = GlassSurfaceLight,
        borderColor = GlassHighlightBright,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = progress.stage.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = GlassAccentDeep,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "$pct% (${progress.completedItems}/${progress.totalItems})",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GlassTextPrimary
                )
                if (onCancel != null) {
                    CircularGlassButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Cancel Task",
                        onClick = onCancel,
                        size = 26.dp,
                        tint = GlassError
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        // Concave glass progress groove + raised sapphire glass fill
        ConcaveGlassWell(
            modifier = Modifier.fillMaxWidth().height(12.dp),
            cornerRadius = 999.dp,
            contentPadding = PaddingValues(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.fraction.coerceAtLeast(0.03f))
                    .height(8.dp)
                    .background(
                        Brush.horizontalGradient(listOf(GlassAccentDeep, GlassAccent, GlassAccentBright)),
                        CircleShape
                    )
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = progress.currentFile,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            color = GlassTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LauncherChipBadge(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fill = if (selected) {
        Brush.verticalGradient(listOf(GlassAccentBright, GlassAccent))
    } else {
        Brush.verticalGradient(listOf(GlassHighlightBright.copy(0.75f), GlassSurfaceTint.copy(0.65f)))
    }
    val border = if (selected) {
        Brush.linearGradient(listOf(Color.White.copy(0.85f), GlassAccentDeep.copy(0.5f)))
    } else {
        Brush.linearGradient(listOf(Color.White.copy(0.92f), GlassBevelShadow.copy(0.45f)))
    }

    Box(
        modifier = modifier
            .then(if (selected) Modifier.shadow(4.dp, CircleShape, ambientColor = GlassAccent.copy(0.35f)) else Modifier)
            .clip(CircleShape)
            .background(fill, CircleShape)
            .border(1.dp, border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.White else GlassTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    singleLine: Boolean = true,
    maxLines: Int = 1,
    monospace: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = GlassTextSecondary
        )
        ConcaveGlassWell(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 14.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodySmall,
                        color = GlassTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    maxLines = if (singleLine) 1 else maxLines,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = GlassTextPrimary,
                        fontFamily = if (monospace) JetBrainsMonoFamily else SpaceGroteskFamily
                    ),
                    cursorBrush = SolidColor(GlassAccent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun GlassDialog(
    eyebrow: String,
    title: String,
    onDismiss: () -> Unit,
    eyebrowColor: Color = GlassAccentDeep,
    content: @Composable ColumnScope.() -> Unit,
    actions: @Composable RowScope.() -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        LauncherPanel(
            modifier = Modifier.fillMaxWidth(),
            containerColor = GlassSurfaceLight,
            borderColor = GlassHighlightBright,
            cornerRadius = 24.dp,
            elevation = 18.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = eyebrow.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = eyebrowColor,
                    letterSpacing = 1.4.sp
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = GlassTextPrimary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
    }
}

