# Imogene | COMP6003 Software Engineering Practice

### Collaborative Software Engineering Project | University of Kent

Imogene is a Java-based image editing application developed and extended
as part of the COMP6003 Software Engineering Practice module at the
University of Kent.

This project was completed collaboratively by a team of three Computer
Science students. Our objective was to enhance an existing image editing
application by implementing additional functionality, improving its
software architecture, and integrating reusable components.

The enhanced application supports:

- Desktop image editing using Java Swing
- Browser-based image editing
- Image generation and filtering
- Genetic algorithm (GA) functionality
- Local and remote image processing
- Saving and restoring editing sessions
- Modular Java libraries and HTTP services

The project involved collaborative development, integration, testing,
and software engineering practices.

---

## Team and Contributions

### Group Development

Imogene was developed as a university group project involving three
Computer Science students.

Development responsibilities were distributed according to individual
technical experience and interests.

The team collaborated on implementing new functionality, integrating
components into the existing application, testing the system, and
improving its overall architecture.

GitLab was used for version control throughout development.

### My Contributions

**Developer: Carl Osei**

My primary responsibilities included the following features:

#### 1. Save Project Functionality

Implemented functionality allowing users to save and restore complete
image editing sessions.

Key features:
- Saving image data in a custom `.imogene` project format
- Preserving undo and redo history
- Restoring image dimensions and scaling information
- Implementing deep copying to maintain independent image states
- Supporting continued editing after reopening saved projects

#### 2. Imogene-Gen Module

Worked on extracting image generation and filtering functionality
into a reusable Java Maven module.

Key contributions:
- Modularising image generation and filtering functionality
- Supporting Local Mode and Remote Mode
- Integrating the module with the existing desktop application
- Supporting communication with backend HTTP services
- Improving code reuse and maintainability

#### 3. Web Interface

Developed a browser-based interface for accessing Imogene's
image editing functionality.

Key contributions:
- Building the interface using HTML, CSS, and JavaScript
- Implementing an image display canvas
- Developing editing toolbars and controls
- Integrating image filtering and resizing functionality
- Providing access to genetic algorithm features
- Connecting the interface to existing Java backend services
- Implementing responsive layouts and light/dark themes

These contributions formed part of the wider collaborative
development effort.

---

## Technologies Used

- Java 21
- Java Swing
- Maven
- HTML
- CSS
- JavaScript
- HTTP/REST APIs
- Git and GitLab
- IntelliJ IDEA

---

## Project Architecture

Imogene uses a modular Java architecture designed to separate
different areas of application functionality.

The application supports both local and remote image processing.

The genetic algorithm functionality is provided through a reusable
Java library and a standalone HTTP service.

In Remote Mode, the desktop application communicates with the
main backend, which forwards requests to the appropriate services.

The backend also serves the browser interface.

### Project Structure

```text
comp6003-fresh/
├── pom.xml                    # Original desktop application and backend
├── src/                       # Application source code
├── test/                      # Consolidated application and feature tests
├── Imogene-Shared/
│   ├── pom.xml
│   └── src/main/java/         # Shared bitmap and image utilities
├── Imogene-Gen/
│   ├── pom.xml
│   └── src/main/java/         # Image generation, filtering, and service
├── Imogene-GA/
│   ├── pom.xml
│   └── src/main/java/         # GA library and HTTP service
└── build-all/
    └── pom.xml                # Maven build coordinator
```

### Module Dependencies

- `Imogene-Gen` depends on `Imogene-Shared`.
- `Imogene-GA` depends on both `Imogene-Shared` and `Imogene-Gen`.
- The original Imogene application imports the feature libraries
  through Maven.
- The main backend forwards generation and filtering requests
  to Imogene-Gen.
- Genetic algorithm requests are forwarded to Imogene-GA.

The previous web-interface backend has been consolidated into
the main backend.

This modular structure supports code reuse, separation of
concerns, and maintainability.

---

## Requirements

To build and run the application, you will need:

- Java Development Kit (JDK) 21
- Apache Maven
- IntelliJ IDEA or another compatible Java IDE

IntelliJ IDEA's bundled Maven can be used if Maven is not
installed separately.

---

## Building the Project

From the repository root, execute:

```powershell
mvn -f build-all/pom.xml clean install
```

This command builds the complete multi-module project.

### Build Order

Maven resolves the module dependencies automatically:

1. Imogene-Shared
2. Imogene-Gen
3. Imogene-GA
4. Original Imogene application (`comp6003`)
5. Build coordinator (`imogene-build`)

The `install` goal also installs the libraries into Maven's
configured local repository.

No manual JAR copying is required.

### Building with IntelliJ IDEA

If Maven is unavailable in PowerShell:

1. Open the repository in IntelliJ IDEA.
2. Link `build-all/pom.xml` as a Maven project.
3. Open the Maven tool window.
4. Navigate to `imogene-build`.
5. Run **Lifecycle → install**.

Run **clean** first when a full rebuild is required.

---

## Running the Application

Start the following Java main classes in IntelliJ IDEA.

| Component | Main Class | Port |
|-----------|------------|------|
| Image Generation Service | `com.service.GenService` | 8082 |
| Genetic Algorithm Service | `com.service.GAService` | 8081 |
| Main Backend | `com.backend.BackendApplication` | 8080 |
| Desktop Application | `com.application.Application` | N/A |

### Browser Interface

Once the backend is running, access the browser interface at:

http://localhost:8080

The browser interface communicates with the same backend
services used by the desktop application's Remote Mode.

### Remote Mode

Start the components in the following order:

1. Imogene-Gen service
2. Imogene-GA service
3. Main backend
4. Desktop application

In Remote Mode, the desktop application communicates with
the backend on port `8080`.

The backend forwards requests to the appropriate services.

The desktop application does not directly communicate with
the standalone feature services.

### Local Mode

In Local Mode, the desktop application uses the imported
Java libraries directly.

The standalone GA HTTP service is not required for local
genetic algorithm execution.

---

## Genetic Algorithm API

The Imogene-GA service provides HTTP endpoints for executing
genetic algorithm operations.

The main backend forwards matching requests to the service.

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/ga/start` | Initialise the genetic algorithm |
| POST | `/ga/step` | Execute one generation |
| GET | `/ga/best` | Retrieve the best generated image |
| POST | `/ga/smooth` | Apply smoothing to the current population |

### Example Requests

Initialise the genetic algorithm:

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/ga/start?width=20&height=20&population=20&elite=2&regeneration=2"
```

Execute one generation:

```powershell
$image = Invoke-RestMethod -Method Post -Uri "http://localhost:8080/ga/step"

$image.Count
```

Retrieve the best image:

```powershell
$best = Invoke-RestMethod -Method Get -Uri "http://localhost:8080/ga/best"

$best.Count
```

These examples use the default checkerboard fitness function,
so no target image is required.

Image-based fitness functions require a matching target image
in the request body.

---

## Image Generation API

Imogene-Gen provides image generation and filtering operations.

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/generate?type=randomBitmap&height=20&width=20` | Generate random pixels |
| GET | `/generate?type=randomColour&height=20&width=20` | Generate a solid random colour |
| POST | `/filter` | Apply image filtering or spectral projection |

The desktop application uses the Imogene-Gen library directly
in Local Mode.

In Remote Mode, requests are forwarded through the main backend
to the Imogene-Gen service on port `8082`.

---

## Saving and Loading Projects

One of the features implemented during development was the
ability to preserve complete editing sessions.

### Save Project

Use:

**File → Save Project**

Projects are saved using the `.imogene` file extension.

Saved projects preserve:

- Current image data
- Undo history
- Redo history
- Image dimensions
- Upscaling factor

### Open Project

Use:

**File → Open Project**

Opening a saved project restores the editing session,
including available undo and redo operations.

### Image Export

The application also supports conventional image formats:

- PNG
- JPG
- BMP

Unlike `.imogene` project files, exported images do not
preserve editing history.

An active genetic algorithm should be reset before saving
or opening a project.

---

## Testing

The team performed testing to verify that the enhanced
functionality integrated correctly with the existing application.

The multi-module Maven build executes the consolidated test
suite located in the original application module.

Run:

```powershell
mvn -f build-all/pom.xml test
```

### Test Coverage

The test suite includes:

**Original Application**
- Existing image-related functionality

**Image Generation**
- Image creation
- Image filtering

**Genetic Algorithm**
- GA initialisation
- Generation output
- Best-image retrieval
- Invalid configuration handling
- Executing steps before initialisation
- Smoothing functionality
- HTTP integration

Testing helped identify integration issues and verify
the behaviour of the different modules.

---

## Troubleshooting

### Maven Not Recognised

If `mvn` is not recognised in PowerShell, use IntelliJ IDEA's
bundled Maven.

Open the `build-all` Maven project and run the install lifecycle.

### Maven Dependency Errors

If Maven cannot resolve `imogene-shared` or `imogene-ga`,
run the complete reactor build:

```powershell
mvn -f build-all/pom.xml clean install
```

Avoid building the original application module independently
before installing its dependencies.

### GA Service Unavailable

If the backend returns an HTTP 502 error indicating that
the GA service is unavailable:

1. Start `com.service.GAService`.
2. Confirm that the service is listening on port `8081`.
3. Restart the backend if necessary.

### Port Already in Use

Stop any previously running instance of the relevant
service before starting another instance.

---

## Development Status

The COMP6003 Imogene project was completed as a collaborative
software engineering assignment.

The enhanced application includes:

- Extracted Imogene-Gen and Imogene-GA modules
- Reusable Java libraries
- Standalone HTTP services
- Backend gateway forwarding
- Browser-based image editing
- Persistent project saving and restoration
- Consolidated testing
- Multi-module Maven build configuration

The completed system demonstrates the integration of
desktop applications, reusable software libraries,
HTTP services, and browser-based interfaces.

---

## Academic Attribution

This repository contains work completed as part of the
COMP6003 Software Engineering Practice module at the
University of Kent.

The project was developed collaboratively by a team of
three students, building upon an existing Imogene application.

The implementation represents the combined contributions
of the group.

My individual contributions are documented in the
"My Contributions" section above.

This repository is maintained as a personal software
engineering portfolio project to demonstrate the technical
skills and experience gained during development.
