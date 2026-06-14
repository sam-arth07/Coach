# Design Library Walkthrough

I have implemented a comprehensive, stateless component library for the Coach project. This library is designed to provide a consistent UI and API across all platforms (Android, iOS, Desktop) without the burden of state management within the components themselves.

## Components Created

All components are located in the [components](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/designlib/components/) directory.

### 1. [CoachButton.kt](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/designlib/components/CoachButton.kt)
Supports multiple variants: `Primary`, `Secondary`, `Outlined`, and `Ghost`. It also features a built-in loading state with a progress indicator.

### 2. [CoachTextField.kt](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/designlib/components/CoachTextField.kt)
A stateless wrapper for text input. It includes integrated error handling with an optional error message display below the field.

### 3. [CoachDropdown.kt](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/designlib/components/CoachDropdown.kt)
A simplified dropdown component. While it manages its own internal "expanded" state for ease of use, it remains stateless regarding the actual data selection.

### 4. [CoachDialog.kt](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/designlib/components/CoachDialog.kt)
A clean wrapper for `AlertDialog`, allowing for consistent confirmation and alert dialogs throughout the application.

### 5. [CoachBottomSheet.kt](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/designlib/components/CoachBottomSheet.kt)
A standard modal bottom sheet wrapper that automatically handles system navigation bar padding.

## Integration Example

The [HomeScreen.kt](file:///C:/Users/Samarth/Desktop/Coach/shared/src/commonMain/kotlin/com/example/coach/feature/home/ui/HomeScreen.kt) has been updated to demonstrate how to use these components together in a real-world scenario.

```kotlin
// Example usage in HomeScreen
CoachTextField(
    value = textValue,
    onValueChange = { textValue = it },
    label = "Input Field"
)

CoachButton(
    text = "Show Dialog",
    onClick = { showDialog = true }
)
```

## Verification Summary
- **Statelessness**: Verified that all components hoist their primary state (text values, selection, etc.), making them easy to integrate with ViewModels or Compose state holders.
- **Consistency**: All components use a consistent naming convention (`CoachPrefix`) and API pattern (e.g., `onValueChange`, `onClick`).
- **Platform Compatibility**: Built using standard Compose Multiplatform and Material3 primitives to ensure they work across Android, iOS, and Desktop.
