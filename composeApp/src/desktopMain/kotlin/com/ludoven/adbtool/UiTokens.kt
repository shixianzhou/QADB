package com.ludoven.adbtool

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object UiTokens {
    val SpaceXSmall = 4.dp
    val SpaceSmall = 8.dp
    val SpaceMedium = 12.dp
    val SpaceLarge = 16.dp
    val SpaceXLarge = 20.dp
    val SpaceXXLarge = 24.dp
    val SpaceXXXLarge = 32.dp

    val WindowPadding = 16.dp
    val PagePadding = 24.dp
    val PagePaddingCompact = 20.dp
    val SectionSpacing = 20.dp
    val SectionSpacingCompact = 16.dp
    val ItemSpacing = 12.dp
    val ItemSpacingCompact = 8.dp

    val SidebarWidth = 216.dp

    // Fluent / WinUI 3 radii: 4dp for controls, 8dp for surfaces and flyouts.
    val RadiusSmall = 4.dp
    val RadiusMedium = 8.dp
    val RadiusLarge = 8.dp
    val RadiusXLarge = 8.dp
    val RadiusFeature = 8.dp
    val RowRadius = 4.dp
    val BadgeRadius = 999.dp

    val InputHeight = 34.dp
    val PageHeaderHeight = 56.dp
    val ToolbarHeight = 36.dp
    val ControlHeight = 32.dp
    val TableRowHeight = 40.dp
    val ListRowHeight = 40.dp
    val IndicatorWidth = 4.dp

    val IconSmall = 16.dp
    val IconMedium = 18.dp
    val IconLarge = 22.dp

    val TextMicro = 10.sp
    val TextCaption = 12.sp
    val TextBody = 13.sp
    val TextBodyLarge = 14.sp
    val TextAction = 15.sp
    val TextSection = 16.sp
    val TextSectionLarge = 17.sp
    val TextPageTitle = 22.sp

    val BorderWidth = 1.dp
    val CompactDividerWidth = 1.dp

    // Hairline for card and surface outlines: lands on exactly one physical
    // pixel at 125% display scaling, so cards read lighter than 1dp strokes.
    val HairlineWidth = 0.8.dp

    const val HoverDurationMillis = 120
    const val SelectionDurationMillis = 160
    const val ExpandDurationMillis = 160
}
