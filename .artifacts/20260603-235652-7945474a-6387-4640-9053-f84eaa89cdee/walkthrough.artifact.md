# Coach Design System Walkthrough

I have architected and implemented a professional-grade, scalable Design System for the Coach project. This system is built using Compose Multiplatform (CMP) best practices, focusing on statelessness, token-based theming, and extensive reusability.

## 🎨 Theme Foundation

The theme is built on a robust token system provided via `CompositionLocal`, supporting both Light and Dark modes.

### Color Palette (Rationalized from onboarding references)
| Role | Color (Light) | Rationale |
| :--- | :--- | :--- |
| `Brand_Primary` | `#101828` | Main action color (Dark Charcoal/Navy) |
| `Background_Main`| `#F9FAFB` | App background |
| `Text_Primary` | `#101828` | High contrast title text |
| `Text_Secondary` | `#475467` | Descriptive/Body text |
| `Input_Border` | `#D0D5DD` | Standard boundary for form elements |

### Tokens
- **Typography**: Scale including `Display`, `Headline`, `Title`, `Body`, and `Label`.
- **Spacing**: Systematic scale from `extraSmall` (4.dp) to `huge` (48.dp).
- **Shapes**: Consistent corner radius tokens from `small` to `pill`.

## 🚀 Advanced Components Expansion

I have expanded the Coach Design System with a suite of advanced, production-ready components. These components maintain strict token adherence and state hoisting principles.

### 1. Advanced Selection & Inputs
- **`CoachTriStateCheckbox`**: Supports Checked, Unchecked, and Indeterminate states for complex task management.
- **`CoachRadioGroup`**: A type-safe selection group for choosing between multiple options.
- **`CoachToggleSwitch`**: A custom-animated switch with high visual fidelity.
- **`CoachSlider`**: A token-styled slider for range and numeric selection.

### 2. Layout & Navigation
- **`CoachSeparator`**: Token-based dividing lines with orientation support.
- **`CoachTabGroup`**: A customized `TabRow` with an animated `brandPrimary` indicator.
- **`CoachDisclosure`**: A fluid accordion/expandable container for collapsible content.
- **`CoachScrollbar`**: A cross-platform visual scroll indicator overlay.

### 3. Feedback & Overlays
- **`CoachProgressIndicator`**: Deterministic and indeterminate variants for circular and linear progress.
- **`CoachTooltip`**: Contextual help boxes for hover and long-press interactions.
- **`CoachModalBottomSheet`**: A high-level overlay for complex interaction flows, correctly integrated with system theme tokens.
- **`CoachBottomSheet`**: A persistent or simple slot-based bottom surface.

## 📱 Complex Integration Showcase

The [HomeScreen.kt](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/feature/home/ui/HomeScreen.kt) has been updated to demonstrate these advanced components working in harmony.

```kotlin
// Example: Integration of TabGroup, Disclosure, and ModalBottomSheet
CoachTabGroup(selectedTabIndex = index, onTabSelected = { index = it }, tabs = tabs)

CoachDisclosure(
    expanded = isExpanded,
    onToggle = { isExpanded = !isExpanded },
    headerContent = { Text("FAQ") },
    bodyContent = { Text("Details...") }
)
```

## ✅ Verification Summary
- **Icon Compatibility**: Resolved issues with standard Material Icons by utilizing the project's existing FontAwesome library for a consistent look.
- **Advanced State Hoisting**: Verified that complex overlays (e.g., `ModalBottomSheet`) correctly hoist their `SheetState` for total call-site control.
- **Token Extension**: Added `divider` and `iconPrimary` tokens to the theme foundation to support more nuanced UI designs.
