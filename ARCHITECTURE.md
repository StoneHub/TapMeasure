# AR Dimension - Architecture Documentation

## Overview

AR Dimension is an intelligent AR measurement application for Android that combines ARCore for spatial awareness with Google Gemini Vision API for scene understanding. The app automatically analyzes rooms and objects to provide accurate dimension measurements without manual calibration.

## Architecture Diagram

```
┌─────────────────────────────────────────────────────────────┐
│                         UI Layer                             │
│                    (Jetpack Compose)                         │
│                       MainActivity                           │
└─────────────────┬───────────────────────────────────────────┘
                  │
                  ▼
┌─────────────────────────────────────────────────────────────┐
│                     Application Logic                        │
├─────────────────┬───────────────┬───────────────────────────┤
│   AR Manager    │ Gemini Client │  Camera Capture           │
│   (ARCore)      │   (Vision AI) │   (Camera2 API)           │
└────────┬────────┴───────┬───────┴────────┬──────────────────┘
         │                │                 │
         ▼                ▼                 ▼
┌─────────────────────────────────────────────────────────────┐
│                      Data Layer                              │
├─────────────────┬───────────────────────────────────────────┤
│   Repository    │           Room Database                   │
│                 │      (MeasurementEntity)                  │
└─────────────────┴───────────────────────────────────────────┘
```

## Core Components

### 1. UI Layer (`ui/`)

**Purpose:** User interface and interaction handling

- Built with Jetpack Compose for modern, declarative UI
- MainActivity coordinates the app lifecycle
- Handles user input, permissions, and displays results
- Future: AR overlay views, measurement history screens

**Key Files:**
- `MainActivity.kt` - Entry point, component initialization

### 2. AR Module (`ar/`)

**Purpose:** ARCore integration for spatial understanding

**Components:**

- **ARCoreManager** - Session lifecycle management
  - Initializes ARCore session
  - Configures plane detection (horizontal & vertical)
  - Handles session pause/resume
  - Provides tracking state information

- **PlaneDetector** - Plane classification and analysis
  - Detects floor, ceiling, and wall planes
  - Calculates plane intersections for room corners
  - Estimates room dimensions from plane data
  - Classifies planes by orientation

- **AnchorManager** - AR anchor management
  - Creates dimension anchors at measurement points
  - Tracks anchor positions in 3D space
  - Calculates distances between anchors
  - Manages anchor lifecycle

**Key Concepts:**
- Planes represent detected surfaces (floors, walls, ceilings)
- Anchors pin virtual measurements to real-world locations
- Tracking state indicates ARCore's confidence in spatial understanding

### 3. Gemini Module (`gemini/`)

**Purpose:** AI-powered scene analysis using Google Gemini Vision API

**Components:**

- **GeminiClient** - API communication
  - Sends camera frames to Gemini API
  - Implements retry logic with exponential backoff
  - Enforces timeouts to prevent hanging
  - Handles API errors gracefully

- **PromptGenerator** - Structured prompt creation
  - Scene analysis prompts (room dimensions, object detection)
  - Object analysis prompts (dimension estimation)
  - Context-aware prompts (uses room data to scale objects)

- **ResponseParser** - JSON response parsing
  - Converts API JSON to type-safe Kotlin objects
  - Validates data (positive dimensions, valid confidence)
  - Handles malformed responses
  - Cleans markdown formatting from responses

**API Flow:**
1. Camera captures frame → Bitmap
2. Bitmap encoded to Base64
3. Prompt generated with context
4. Request sent to Gemini API
5. JSON response parsed
6. Result returned as sealed class (SceneAnalysis | ObjectAnalysis | Error)

### 4. Camera Module (`camera/`)

**Purpose:** Camera frame capture for analysis

**Components:**

- **FrameCapture** - Camera2 API integration
  - Opens back-facing camera
  - Captures frames at controlled rate (2 fps)
  - Converts frames to Bitmap format
  - Manages camera lifecycle

- **CameraPermissionManager** - Permission handling
  - Checks camera and internet permissions
  - Requests permissions from user
  - Provides permission rationale

**Design Note:** Frame rate is intentionally low (2 fps) to:
- Reduce API calls and costs
- Prevent overwhelming the Gemini API
- Allow time for processing between frames

### 5. Data Layer (`data/`)

**Purpose:** Data persistence and domain models

**Components:**

- **Models** (`data/model/`)
  - `RoomDimensions` - Room measurement data
  - `DetectedObject` - Object detection data
  - `MeasurementSnapshot` - Complete measurement record
  - All models include validation in `init` blocks

- **Database** (`data/database/`)
  - `MeasurementEntity` - Room database entity
  - `MeasurementDao` - Database operations
  - `ARDimensionDatabase` - Database singleton
  - Uses JSON serialization for complex types

- **Repository** (`data/repository/`)
  - `MeasurementRepository` - Data access abstraction
  - Converts between entities and domain models
  - Provides Flow-based reactive queries
  - Handles database errors

**Data Flow:**
```
Domain Model → Entity → Database
     ↓            ↑
Repository (converts both directions)
     ↓
Flow<List<DomainModel>> → UI
```

### 6. Utilities (`util/`)

**Purpose:** Shared utilities and helpers

- **BitmapUtils** - Image processing
  - Base64 encoding/decoding
  - Cropping, resizing, rotation
  - Camera Image to Bitmap conversion

- **AppLogger** - Centralized logging
  - Consistent log formatting
  - Different log levels (debug, info, error)
  - Specialized logging (AR events, measurements, network)

- **Constants** - App-wide constants
  - Configuration values
  - Thresholds and limits
  - Error codes

### 7. Configuration (`config/`)

**Purpose:** App configuration and settings

- **AppConfig** - Configuration management
  - API key access (from BuildConfig)
  - Build information (version, debug mode)
  - Feature flags
  - Network settings

## Data Flow

### Measurement Workflow

1. **Initialization**
   ```
   MainActivity.onCreate()
   ├─ Initialize GeminiClient (API key)
   ├─ Initialize FrameCapture (Camera2)
   ├─ Initialize ARCoreManager (Session)
   └─ Initialize MeasurementRepository (Database)
   ```

2. **Permissions**
   ```
   User launches app
   ├─ Check permissions (Camera, Internet)
   ├─ Request if missing
   └─ Enable measurement when granted
   ```

3. **Frame Capture & Analysis**
   ```
   FrameCapture starts (2 fps)
   ├─ Capture frame → Bitmap
   ├─ Send to GeminiClient
   │   ├─ Encode to Base64
   │   ├─ Generate prompt
   │   ├─ Call API (with retry)
   │   └─ Parse response
   └─ Return GeminiResponse
       ├─ SceneAnalysis (room + objects)
       ├─ ObjectAnalysis (specific object)
       └─ Error (if failed)
   ```

4. **AR Plane Detection**
   ```
   ARCoreManager updates
   ├─ Get detected planes
   ├─ PlaneDetector classifies
   │   ├─ Floor plane
   │   ├─ Wall planes
   │   └─ Ceiling plane (if visible)
   ├─ Calculate intersections
   └─ Estimate dimensions
   ```

5. **Dimension Anchoring**
   ```
   AnchorManager creates anchors
   ├─ Anchor at measurement points
   ├─ Track positions in 3D space
   └─ Calculate distances
   ```

6. **Data Persistence**
   ```
   Create MeasurementSnapshot
   ├─ Combine Gemini + ARCore data
   ├─ Calculate overall confidence
   └─ Repository.saveMeasurement()
       ├─ Convert to Entity
       ├─ Serialize JSON fields
       └─ Insert to database
   ```

## Design Decisions

### 1. Sealed Classes for API Responses

**Why:** Type-safe handling of success/error cases

```kotlin
sealed class GeminiResponse {
    data class SceneAnalysis(...) : GeminiResponse()
    data class ObjectAnalysis(...) : GeminiResponse()
    data class Error(...) : GeminiResponse()
}
```

**Benefits:**
- Compiler enforces exhaustive `when` handling
- Clear success vs error distinction
- No null checks needed

### 2. Data Validation in `init` Blocks

**Why:** Fail fast, prevent invalid data

```kotlin
data class RoomDimensions(...) {
    init {
        require(lengthMeters > 0) { "Length must be positive" }
    }
}
```

**Benefits:**
- Invalid data rejected at creation time
- Clear error messages
- No need for separate validation functions

### 3. Coroutines for Async Operations

**Why:** Modern, structured concurrency

**Usage:**
- All API calls are `suspend` functions
- Database operations use `suspend` and `Flow`
- No callback hell, clean error handling

### 4. Repository Pattern

**Why:** Abstraction between data source and business logic

**Benefits:**
- UI layer doesn't know about database details
- Easy to swap data sources
- Testable (can mock repository)

### 5. Low Frame Rate (2 fps)

**Why:** Balance between responsiveness and efficiency

**Considerations:**
- Gemini API has rate limits
- Processing takes time (~1-2 seconds)
- User doesn't need real-time updates
- Reduces battery drain

### 6. JSON Serialization in Database

**Why:** Store complex objects in Room

**Alternative Considered:** Separate tables for objects
**Chosen Approach:** JSON strings in columns

**Rationale:**
- Simpler schema
- Fewer joins
- Measurements are read as complete units
- JSON parsing is fast enough

## Extension Points

### Adding New Scene Types

1. Add constant to `Constants.kt`
2. Update `PromptGenerator` with new prompt
3. Add handling in `ResponseParser`
4. Update UI to display new type

### Adding New Measurement Types

1. Create new data model in `data/model/`
2. Add database entity (or extend existing)
3. Update repository methods
4. Add Gemini prompt variant
5. Update parser for new response format

### Custom AR Visualizations

1. Extend `ARCoreManager` with rendering setup
2. Create custom OpenGL/Filament renderer
3. Use `AnchorManager` to position 3D objects
4. Integrate with Jetpack Compose via AndroidView

## Testing Strategy

### Unit Tests

- **Models:** Validation logic, calculations
- **Parser:** JSON parsing, error handling
- **Utils:** Bitmap operations, logging

### Integration Tests (Future)

- Database operations with in-memory database
- Repository with test DAO
- Camera capture with mock frames

### UI Tests (Future)

- Permission flows
- Measurement workflow
- Error state handling

## Performance Considerations

### Memory

- Bitmaps are compressed before API transmission
- Old measurements can be auto-deleted
- Camera frames are not retained after processing

### Network

- API calls are rate-limited by frame rate
- Retry logic prevents repeated failures
- Timeouts prevent hanging requests

### Battery

- Camera runs at low frame rate
- ARCore plane detection is optimized
- App pauses when backgrounded

## Security Considerations

### API Key

- Stored in `local.properties` (gitignored)
- Loaded via BuildConfig at compile time
- Never hardcoded in source

### Permissions

- Camera: Required for measurement
- Internet: Required for Gemini API
- No other permissions requested

### Data Privacy

- No user data sent to external servers (except images to Gemini)
- Measurements stored locally only
- No analytics in debug builds

## Future Enhancements

1. **Real-time AR Overlay**
   - Display dimensions in AR view
   - Visual anchors at measurement points

2. **Export Functionality**
   - Export measurements to PDF/CSV
   - Share via standard Android sharing

3. **Calibration Mode**
   - User can calibrate with known object
   - Improves accuracy for specific environments

4. **Object Database**
   - Common object sizes for better estimation
   - Learning from user corrections

5. **Multi-room Support**
   - Scan multiple rooms in one session
   - Generate floor plans

6. **Offline Mode**
   - Cache common measurements
   - Local ML model for basic detection

## Conclusion

This architecture balances:
- **Simplicity:** Clear separation of concerns
- **Extensibility:** Easy to add features
- **Performance:** Efficient use of resources
- **Maintainability:** Well-documented, testable code

The combination of ARCore for spatial understanding and Gemini for scene intelligence creates a powerful, user-friendly measurement tool.
