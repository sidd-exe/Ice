# Material 3 Expressive in Ice

[Developer docs](README.md) / UI / Design system

Start with an existing control. Color, motion, touch feedback and haptics come from different parts of the tree; copying a screenshot's hex values or animation durations bypasses those preferences.

## Resolve a theme

1. [ThemePalette](../app/src/main/java/com/savagetomato/ice/domain/model/Platform.kt) defines stable names and display labels. `GLACIAL_ICE` is the fallback for an unknown name.
2. [Color.kt](../app/src/main/java/com/savagetomato/ice/ui/theme/Color.kt) maps palettes to light and dark schemes and swatches. [IceTheme](../app/src/main/java/com/savagetomato/ice/ui/theme/Theme.kt) resolves system mode and dynamic color. Use pairs such as `primaryContainer` and `onPrimaryContainer` for readable contrast.
3. [Type.kt](../app/src/main/java/com/savagetomato/ice/ui/theme/Type.kt) and [Shape.kt](../app/src/main/java/com/savagetomato/ice/ui/theme/Shape.kt) define shared typography and corners. Give labels room at larger font scales.

For a new palette, add the enum entry, both complete schemes and three swatches. Check [Appearance](../app/src/main/java/com/savagetomato/ice/ui/settings/AppearanceSubScreen.kt), widget colors and `SettingsBackupTest`. Renaming a serialized enum can silently reset a restored preference.

## Component catalog

The update page, diagnostics and startup sheets share a [status emblem](../app/src/main/java/com/savagetomato/ice/ui/settings/AppUpdatesSubScreen.kt). Use paired tonal colors, an explicit text status, a determinate ring for known byte progress and an expressive loading indicator for indeterminate work. Reduced motion substitutes a static icon. Keep lengthy release notes and technical details expandable; wrap actions for large text.

| Need | Reuse | Integration rule |
| --- | --- | --- |
| Toggle, preference row or exclusive choice | [SettingsComponents](../app/src/main/java/com/savagetomato/ice/ui/components/SettingsComponents.kt) | Use `SettingsToggleRow`, `SettingsNavRow` or `ConnectedButtonGroup`. Avoid deprecated segmented controls. |
| Sheet | [IceModalBottomSheet](../app/src/main/java/com/savagetomato/ice/ui/components/IceModalBottomSheet.kt) | Keep the shared corner transition and status-bar clearance. |
| Refresh, page indicator or action tile | [ExpressiveShapes](../app/src/main/java/com/savagetomato/ice/ui/components/ExpressiveShapes.kt) | Normalize both polygons before creating a `Morph`. |
| Press feedback | [IceMotion](../app/src/main/java/com/savagetomato/ice/ui/theme/IceMotion.kt) | Share one interaction source between `expressivePress` and the clickable control. Avoid a competing gesture detector. |
| Tactile feedback | [IceHaptics](../app/src/main/java/com/savagetomato/ice/ui/haptics/IceHaptics.kt) | Use `LocalIceHaptics` at the event boundary, once per action. |
| Navigation blur | [IceAppShell](../app/src/main/java/com/savagetomato/ice/ui/navigation/IceNavGraph.kt) | Keep Haze on the bottom bar. Dashboard and Practice headers remain clear. |

## Motion that survives interruption

Use spatial springs for movement and effects springs for non-overshooting values. For an animated radius, also clamp the value at the shape boundary. Rapidly reversing a transition must never send a negative radius to Compose.

```kotlin
val motion = LocalIceMotionConfig.current
val corner by animateDpAsState(
    targetValue = if (expanded) 0.dp else 28.dp,
    animationSpec = IceMotion.fastEffects(motion),
    label = "cardCorner"
)
val shape = RoundedCornerShape(corner.coerceAtLeast(0.dp))
```

Keep new components stateless where possible: pass selected state and an event callback, and let the caller coordinate persistence. Check reduced motion, disabled haptics, rapid taps, keyboard focus and TalkBack. Compare light, dark and dynamic colors before sending [review screenshots](../CONTRIBUTING.md).
