# AR Dimension - Developer Setup Guide

## Prerequisites

Before you begin, ensure you have the following installed:

### Required Software

1. **Android Studio** (Hedgehog 2023.1.1 or later)
   - Download from: https://developer.android.com/studio
   - Includes Android SDK, emulator, and build tools

2. **JDK 17** (Java Development Kit)
   - Bundled with Android Studio
   - Or download from: https://adoptium.net/

3. **Git**
   - Download from: https://git-scm.com/downloads

### Required Hardware

1. **Physical Android Device** (Recommended)
   - Android 9.0 (API 28) or higher
   - ARCore supported device (check: https://developers.google.com/ar/devices)
   - **Target Device:** Samsung Galaxy Fold 6 (or similar)

2. **Development Machine**
   - 8GB RAM minimum (16GB recommended)
   - 10GB free disk space
   - Windows, macOS, or Linux

## Setup Instructions

### 1. Clone the Repository

```bash
git clone <repository-url>
cd TapMeasure
```

### 2. Get Gemini API Key

1. Visit Google AI Studio: https://makersuite.google.com/app/apikey
2. Sign in with your Google account
3. Click "Create API Key"
4. Copy the generated API key (keep it secure!)

### 3. Configure API Key

Create a `local.properties` file in the project root:

```bash
cp local.properties.example local.properties
```

Edit `local.properties` and add your API key:

```properties
GEMINI_API_KEY=your_actual_api_key_here
```

**Important:** Never commit `local.properties` to version control! It's already in `.gitignore`.

### 4. Open Project in Android Studio

1. Launch Android Studio
2. Click "Open" and select the `TapMeasure` directory
3. Wait for Gradle sync to complete (may take a few minutes)
4. Android Studio will download required dependencies

### 5. Configure Android SDK

Android Studio should automatically download required SDK components. If not:

1. Go to **Tools > SDK Manager**
2. Ensure the following are installed:
   - Android SDK Platform 34 (API 34)
   - Android SDK Build-Tools 34.0.0
   - Android Emulator
   - Google Play services

### 6. Verify ARCore Installation

ARCore will be downloaded as a dependency. Verify in `app/build.gradle.kts`:

```kotlin
dependencies {
    implementation("com.google.ar:core:1.41.0")
}
```

## Building the Project

### From Android Studio

1. Click **Build > Make Project** (or press `Ctrl+F9` / `Cmd+F9`)
2. Wait for build to complete
3. Check the **Build** tab for any errors

### From Command Line

```bash
# Clean build
./gradlew clean

# Debug build
./gradlew assembleDebug

# Release build (requires signing configuration)
./gradlew assembleRelease

# Run tests
./gradlew test
```

## Running on Device

### Physical Device (Recommended for AR)

1. Enable Developer Options on your device:
   - Go to Settings > About Phone
   - Tap "Build Number" 7 times
   - Go back to Settings > System > Developer Options
   - Enable "USB Debugging"

2. Connect device via USB

3. In Android Studio:
   - Click **Run > Run 'app'** (or press `Shift+F10`)
   - Select your device from the list

4. Grant permissions when prompted:
   - Camera permission (required)
   - Internet permission (required)

### Emulator (Limited AR Support)

**Note:** ARCore doesn't work fully on emulators. Use for UI testing only.

1. In Android Studio, click **Tools > Device Manager**
2. Click **Create Device**
3. Select a device (e.g., Pixel 6)
4. Choose Android 13 (API 33) or later
5. Click **Finish** and start the emulator
6. Run the app on the emulator

## Project Structure

```
TapMeasure/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/ardimension/
│   │   │   │   ├── ar/                # ARCore integration
│   │   │   │   ├── camera/            # Camera capture
│   │   │   │   ├── gemini/            # Gemini AI client
│   │   │   │   ├── data/              # Data models & database
│   │   │   │   │   ├── model/
│   │   │   │   │   ├── database/
│   │   │   │   │   └── repository/
│   │   │   │   ├── util/              # Utilities
│   │   │   │   ├── config/            # Configuration
│   │   │   │   └── MainActivity.kt
│   │   │   ├── res/                   # Resources (layouts, strings)
│   │   │   └── AndroidManifest.xml
│   │   └── test/                      # Unit tests
│   └── build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
├── local.properties                   # Your API keys (DO NOT COMMIT)
├── local.properties.example           # Template for local.properties
├── ARCHITECTURE.md                    # Architecture documentation
├── DEVELOPER_SETUP.md                 # This file
└── API_INTEGRATION.md                 # Gemini API documentation
```

## Development Workflow

### 1. Daily Development

```bash
# Pull latest changes
git pull origin main

# Create feature branch
git checkout -b feature/your-feature-name

# Make changes
# ...

# Run tests
./gradlew test

# Build and test on device
./gradlew installDebug

# Commit changes
git add .
git commit -m "Your commit message"

# Push to remote
git push origin feature/your-feature-name
```

### 2. Code Style

This project follows Kotlin coding conventions:

- **Indentation:** 4 spaces (no tabs)
- **Line length:** 120 characters max
- **Naming:**
  - Classes: `PascalCase`
  - Functions/variables: `camelCase`
  - Constants: `SCREAMING_SNAKE_CASE`
  - Private properties: prefix with `_` if needed

Android Studio is configured with `.editorconfig` for automatic formatting.

### 3. Commit Messages

Follow conventional commits:

```
feat: Add object dimension estimation
fix: Correct plane detection threshold
docs: Update API integration guide
test: Add unit tests for ResponseParser
refactor: Simplify GeminiClient retry logic
```

## Debugging

### Logging

All logs are prefixed with `ARDimension:`. Filter in Logcat:

```
adb logcat -s ARDimension:*
```

Or in Android Studio Logcat, filter by: `ARDimension`

### Common Log Tags

- `ARDimension:MainActivity` - Main activity events
- `ARDimension:GeminiClient` - API requests/responses
- `ARDimension:ARCoreManager` - AR session events
- `ARDimension:PlaneDetector` - Plane detection
- `ARDimension:FrameCapture` - Camera frames

### Debug Features

In debug builds (automatically enabled):

- Verbose logging
- Plane visualization (future)
- Performance monitoring

### Troubleshooting

#### "API key not configured"

**Solution:** Ensure `local.properties` exists and contains valid API key:
```properties
GEMINI_API_KEY=your_key_here
```
Then rebuild: **Build > Clean Project** → **Build > Rebuild Project**

#### "ARCore not supported"

**Solution:** Check device compatibility at https://developers.google.com/ar/devices
- ARCore requires Android 7.0+ and specific hardware
- Use a physical device, not emulator

#### "Camera permission denied"

**Solution:** Grant permission manually:
1. Settings > Apps > AR Dimension > Permissions
2. Enable Camera permission

#### Gradle sync fails

**Solution:**
1. File > Invalidate Caches > Invalidate and Restart
2. Delete `.gradle` folder in project root
3. Sync again

#### Build errors

**Solution:**
1. Ensure JDK 17 is selected: File > Project Structure > SDK Location
2. Update Android Studio to latest version
3. Run `./gradlew clean build`

## Testing

### Run Unit Tests

```bash
# All tests
./gradlew test

# Specific test class
./gradlew test --tests com.ardimension.gemini.ResponseParserTest

# With code coverage
./gradlew test jacocoTestReport
```

### View Test Results

- HTML report: `app/build/reports/tests/testDebugUnitTest/index.html`
- Coverage: `app/build/reports/jacoco/jacocoTestReport/html/index.html`

### Writing Tests

Tests go in `app/src/test/java/com/ardimension/`

Example:
```kotlin
class MyTest {
    @Test
    fun testSomething() {
        val result = myFunction()
        assertEquals(expected, result)
    }
}
```

## API Rate Limits

### Gemini API Limits (Free Tier)

- 60 requests per minute
- 1,500 requests per day

**App Frame Rate:** 2 fps = 120 requests/minute if continuous

**Recommendation:**
- Use in short bursts
- Add delays between scans
- Monitor usage in Google AI Studio

## Performance Profiling

### Using Android Profiler

1. Run app in debug mode
2. View > Tool Windows > Profiler
3. Monitor:
   - CPU usage
   - Memory allocation
   - Network requests
   - Energy consumption

### Benchmark Tests (Future)

Located in `app/src/androidTest/java/`

## Contributing

### Before Submitting PR

1. Run tests: `./gradlew test`
2. Check code style: Format code (`Ctrl+Alt+L`)
3. Update documentation if needed
4. Test on physical device
5. Write descriptive commit messages

### PR Checklist

- [ ] Tests pass
- [ ] Code follows style guide
- [ ] No hardcoded API keys
- [ ] Documentation updated
- [ ] Tested on physical device
- [ ] No compiler warnings

## Resources

### Official Documentation

- **ARCore:** https://developers.google.com/ar
- **Gemini API:** https://ai.google.dev/docs
- **Jetpack Compose:** https://developer.android.com/jetpack/compose
- **Room Database:** https://developer.android.com/training/data-storage/room
- **Kotlin Coroutines:** https://kotlinlang.org/docs/coroutines-overview.html

### Related Projects

- ARCore SDK Samples: https://github.com/google-ar/arcore-android-sdk
- Gemini API Samples: https://github.com/google/generative-ai-android

### Community

- Stack Overflow tag: `arcore`, `gemini-api`
- Android Developers Discord: https://discord.gg/android

## Support

### Getting Help

1. Check documentation in `/docs` folder
2. Search existing issues on GitHub
3. Ask on Stack Overflow with tags: `android`, `arcore`, `gemini-api`

### Reporting Issues

Include:
- Android version
- Device model
- Steps to reproduce
- Logcat output
- Screenshots (if applicable)

## Next Steps

After setup:

1. Read `ARCHITECTURE.md` to understand the codebase
2. Read `API_INTEGRATION.md` for Gemini API details
3. Run the app and test basic measurement workflow
4. Start developing! 🚀

---

**Happy Coding!** If you encounter any issues, please open a GitHub issue or contact the maintainers.
