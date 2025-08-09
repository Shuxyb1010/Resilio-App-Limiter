# Resilio

A powerful Android app that enforces daily time limits for apps through real-time tracking and blocking overlays.

## What It Does

Resilio monitors how long you use each app and automatically blocks access when you reach your daily limit. It's perfect for:

- **Digital wellness** - Reduce screen time and app addiction
- **Productivity** - Focus on important tasks without distractions
- **Parental control** - Set limits for children's app usage
- **Self-discipline** - Stick to your own time management goals

## Key Features

### 🚫 Smart Blocking System

- **Full-screen blocking overlay** when limits are reached
- **Non-dismissible** - can't accidentally bypass restrictions
- **Override tokens** for emergency access (configurable per app)
- **Home button still works** - you can always go home

### ⏱️ Real-Time Tracking

- **Live countdown timer** showing remaining time
- **Draggable overlay** that doesn't interfere with app usage
- **Accurate tracking** using Android's built-in usage statistics
- **Automatic pause/resume** when switching between apps

### 📱 Daily Management

- **Automatic reset** at midnight every day
- **Per-app limits** - set different times for different apps
- **Persistent storage** - your settings survive app restarts
- **Boot persistence** - restrictions restart automatically after phone reboot

## Screenshots

[Add screenshots here showing the main interface, blocking overlay, and settings]

## How to Use

### 1. Install and Setup

1. Download and install the app
2. Grant required permissions (usage stats, overlay, notifications)
3. Go to Settings and start the tracking service

### 2. Add Apps and Set Limits

1. Use the App Picker to select apps you want to restrict
2. Set daily time limits for each app (e.g., 2 hours for social media)
3. Configure override tokens if needed

### 3. Monitor and Control

- The timer overlay shows remaining time while using restricted apps
- When time runs out, the blocking overlay appears
- Use override tokens for additional time in emergencies
- Check usage history in the app

## Permissions Required

- **Usage Stats** - To track how long you use each app
- **Overlay** - To show the blocking screen and timer
- **Notifications** - To keep the tracking service running
- **Boot** - To restart restrictions after phone reboot

## Technical Details

### Architecture

- **MVVM pattern** with Repository layer
- **Room database** for persistent storage
- **WorkManager** for reliable daily resets
- **Foreground service** for continuous tracking

### Core Components

- `UsageTrackingService` - Monitors app usage in real-time
- `BlockingOverlayActivity` - Full-screen blocking interface
- `TimerOverlayService` - Draggable countdown timer
- `DailyResetWorker` - Handles midnight resets
- `BootReceiver` - Restarts service after reboot

### Data Models

```kotlin
// App with daily limits and remaining balance
data class App(
    val appId: String,           // Package name
    val appName: String,         // Display name
    val dailyLimit: Long,        // Daily limit in milliseconds
    val remainingBalance: Long,  // Remaining time
    val overrideCount: Int,      // Number of override tokens
    val isEnabled: Boolean       // Whether tracking is enabled
)
```

## Building the Project

### Prerequisites

- Android Studio Arctic Fox or later
- Android SDK API 21+
- Kotlin 1.8.0+

### Build Steps

1. Clone the repository
2. Open in Android Studio
3. Sync Gradle files
4. Build and run on device/emulator

### Testing

- Use the **red play button** in the top bar to test the blocking overlay
- This creates a test scenario with no remaining time
- Perfect for demonstrating the blocking functionality

## Troubleshooting

### Common Issues

**App not tracking time:**

- Check if usage stats permission is granted
- Ensure tracking service is running in Settings
- Restart the app and try again

**Blocking overlay not appearing:**

- Verify overlay permission is granted
- Check if the app has remaining time
- Try using the test button (red play icon)

**Service stops after reboot:**

- Make sure boot permission is granted
- Check if battery optimization is disabled for the app
- Restart the tracking service manually

**Timer overlay not showing:**

- Ensure overlay permission is granted
- Check if the app is in the restricted list
- Verify tracking service is active

## Development

### Project Structure

```
app/src/main/java/com/solance/resilio/
├── data/           # Database and data access
├── model/          # Data models
├── repo/           # Repository layer
├── service/        # Background services
├── ui/             # User interface components
├── viewmodel/      # ViewModels for UI logic
└── utils/          # Utility classes
```

### Key Services

- **UsageTrackingService**: Core tracking logic
- **TimerOverlayService**: Timer display
- **BlockingOverlayActivity**: Blocking interface
- **DailyResetWorker**: Scheduled resets

### Adding New Features

1. Follow MVVM architecture pattern
2. Use Repository pattern for data access
3. Implement proper error handling
4. Add unit tests for new functionality
5. Update documentation

## Contributing

We welcome contributions! Here's how to help:

1. **Report bugs** - Use the Issues tab with detailed information
2. **Suggest features** - Describe the use case and value
3. **Submit code** - Fork, make changes, and create a pull request
4. **Improve docs** - Help make the app easier to use

### Development Guidelines

- Follow Kotlin coding conventions
- Write meaningful commit messages
- Test your changes thoroughly
- Keep functions focused and single-purpose

## Support

- **Issues**: Report bugs and request features on GitHub
- **Discussions**: Ask questions and share ideas

## Roadmap

### Planned Features

- Weekly limits in addition to daily
- Custom override durations per app
- Usage analytics and reporting
- 15-second overlay Reminder before continuing

### Recent Updates

- Initial release with core functionality
- MVVM architecture implementation
- Room database for data persistence
- Material Design 3 UI components

---

**TimedAppRestrictor** - Take control of your digital time and build better habits.
