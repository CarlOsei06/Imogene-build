# Imogene — COMP6003 Software Engineering Practice

Imogene is a Java desktop image application with local and remote image-processing modes. The genetic algorithm (GA) functionality has been extracted into a reusable Java library and a standalone HTTP service. In Remote Mode, the desktop application sends requests to the main backend, which forwards GA requests to the separate GA service.

## Project structure

```text
comp6003-fresh/
├── pom.xml                    # Original Imogene desktop application and backend
├── src/                       # Existing application source code
├── test/                      # Consolidated application, generation, and GA tests
├── Imogene-Shared/
│   ├── pom.xml
│   └── src/main/java/         # Shared bitmap and image utilities
├── Imogene-Gen/
│   ├── pom.xml
│   └── src/main/java/         # Image generation, filtering, and service
├── Imogene-GA/
│   ├── pom.xml
│   └── src/main/java/         # GA library and standalone HTTP service
└── build-all/
    └── pom.xml                # Maven reactor build coordinator
```

`Imogene-Gen` depends on `Imogene-Shared`, and `Imogene-GA` depends on both modules. The original Imogene application imports the feature libraries through Maven. The main backend serves the browser interface and acts as a gateway: it forwards generation and filtering requests to Imogene-Gen and GA requests to Imogene-GA. The former web-interface backend has been consolidated into this server.

## Requirements

- Java Development Kit (JDK) **21**
- Maven (IntelliJ IDEA's bundled Maven is sufficient)
- IntelliJ IDEA, or another Java IDE able to run the application's `main` classes

## Build all projects

From the repository root, run:

```powershell
mvn -f build-all/pom.xml clean install
```

If `mvn` is not available in PowerShell, open the repository in IntelliJ IDEA, link `build-all/pom.xml` as a Maven project, then run **imogene-build → Lifecycle → install**. Use **clean** first when you need a full rebuild.

Maven automatically resolves the module build order:

1. `Imogene-Shared`
2. `Imogene-Gen`
3. `Imogene-GA`
4. Original Imogene (`comp6003`)
5. Build coordinator (`imogene-build`)

The `install` goal also installs the libraries into Maven's configured local repository; no manual JAR copying is required.

## Run the application

Start these Java `main` classes in IntelliJ IDEA:

| Component | Main class | Port |
| --- | --- | --- |
| Image generation service | `com.service.GenService` in `Imogene-Gen` | `8082` |
| GA service | `com.service.GAService` in `Imogene-GA` | `8081` |
| Main backend / gateway | `com.backend.BackendApplication` in the original project | `8080` |
| Swing desktop application | `com.application.Application` in the original project | — |

The browser interface is available at `http://localhost:8080` and uses the same backend endpoints as the desktop application's remote mode.

For **Remote Mode**, start Imogene-Gen and Imogene-GA first, then the backend, then the desktop application. The desktop application communicates with the backend on port `8080`; it does **not** call either feature service directly.

For **Local Mode**, the desktop application uses the imported GA library. The GA service is not required for local GA execution.

The main backend forwards `/generate` and `/filter` to Imogene-Gen on port `8082`.

## GA API endpoints

The GA service exposes the following endpoints. The main backend forwards matching requests to it:

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `POST` | `/ga/start` | Initialise the GA using configuration parameters and optional target image data |
| `POST` | `/ga/step` | Execute one generation and return image pixel data |
| `GET` | `/ga/best` | Retrieve the best image from the most recently completed generation |
| `POST` | `/ga/smooth` | Apply smoothing to the current GA population and return an image |

Example requests through the main backend using PowerShell:

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/ga/start?width=20&height=20&population=20&elite=2&regeneration=2"

$image = Invoke-RestMethod -Method Post -Uri "http://localhost:8080/ga/step"
$image.Count  # Expected: 20 rows

$best = Invoke-RestMethod -Method Get -Uri "http://localhost:8080/ga/best"
$best.Count   # Expected: 20 rows
```

These example requests use the default checkerboard fitness function, so no target image is required. Image-based fitness functions require a matching target image in the request body.

## Imogene-Gen API

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `GET` | `/generate?type=randomBitmap&height=20&width=20` | Generate random pixels |
| `GET` | `/generate?type=randomColour&height=20&width=20` | Generate a solid random colour |
| `POST` | `/filter` | Apply a filter or spectral projection to an image |

The desktop application uses the Imogene-Gen library in Local Mode and reaches these same operations through the backend gateway in Remote Mode.

## Tests

The multi-module Maven build executes the consolidated test suite in the original application module:

```powershell
mvn -f build-all/pom.xml test
```

The suite covers the original application, GA HTTP integration, image generation, and image filtering tests.

The GA tests cover initialisation, generation output, best-image retrieval, invalid configuration, executing a step before initialisation, and smoothing. The generation tests cover image creation and filtering, while the original application tests cover image-related functionality.

## Project files

Use **File → Save Project** to save an Imogene project as an `.imogene` file.
Project files preserve the current image, undo history, redo history, image
dimensions, and upscaling factor. Use **File → Open Project** to restore that
state, including the available undo and redo operations. Ordinary **Save Image**
and **Load Image** remain available for PNG, JPG, and BMP image files; those
formats do not contain Imogene editing history. Reset an active genetic
algorithm before saving or opening a project.

## Troubleshooting

- **`mvn` is not recognised:** use IntelliJ IDEA's bundled Maven and the `build-all` project.
- **Maven cannot resolve `imogene-shared` or `imogene-ga`:** run the full reactor build using `build-all/pom.xml`, rather than building the original module in isolation from a fresh clone.
- **HTTP 502 / “GA service unavailable on port 8081”:** start `com.service.GAService` and confirm that it is listening on port `8081`.
- **Port already in use:** stop any previous instance of the corresponding service before launching it again.

## Development status

The Imogene-Gen and Imogene-GA extractions, standalone services, reusable libraries,
and gateway forwarding are implemented. The reactor build in `build-all/pom.xml`
builds the shared library, both feature libraries, and the original Imogene
application together.
