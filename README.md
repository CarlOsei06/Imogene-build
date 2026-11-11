# Imogene — COMP6003 Software Engineering Practice

Imogene is a Java desktop image application with local and remote image-processing modes. The genetic algorithm (GA) functionality has been extracted into a reusable Java library and a standalone HTTP service. In Remote Mode, the desktop application sends requests to the main backend, which forwards GA requests to the separate GA service.

## Project structure

```text
comp6003-fresh/
├── pom.xml                    # Original Imogene desktop application and backend
├── src/                       # Existing application source code
├── test/                      # Existing application tests
├── Imogene-Shared/
│   ├── pom.xml
│   └── src/main/java/         # Shared bitmap and image utilities
├── Imogene-GA/
│   ├── pom.xml
│   ├── src/main/java/         # GA library and standalone HTTP service
│   └── src/test/java/         # GA HTTP integration tests
└── build-all/
    └── pom.xml                # Maven reactor build coordinator
```

The GA library depends on `Imogene-Shared`. The original Imogene application depends on `Imogene-GA`, which brings in `Imogene-Shared` through Maven. The original application no longer needs duplicate source copies of the extracted GA and shared utility classes.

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
2. `Imogene-GA`
3. Original Imogene (`comp6003`)
4. Build coordinator (`imogene-build`)

The `install` goal also installs the libraries into Maven's configured local repository; no manual JAR copying is required.

## Run the application

Start these Java `main` classes in IntelliJ IDEA:

| Component | Main class | Port |
| --- | --- | --- |
| GA service | `com.service.GAService` in `Imogene-GA` | `8081` |
| Main backend / gateway | `com.backend.BackendApplication` in the original project | `8080` |
| Swing desktop application | `com.application.Application` in the original project | — |

For **Remote Mode**, start the GA service first, then the backend, then the desktop application. The desktop application communicates with the backend on port `8080`; it does **not** call the GA service directly.

For **Local Mode**, the desktop application uses the imported GA library. The GA service is not required for local GA execution.

The main backend currently also contains the original image generation and filtering handlers. Extracting these into **Imogene-Gen** is separate work and may alter the final startup procedure and ports.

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

## Tests

The multi-module Maven build executes the test suites in both the GA and original application modules:

```powershell
mvn -f build-all/pom.xml test
```

As of **11 November 2026**, the most recent reported `install` build passed **6 GA HTTP integration tests** and **16 original application tests** (22 total), with no failures or errors.

The GA tests cover initialisation, generation output, best-image retrieval, invalid configuration, executing a step before initialisation, and smoothing. The original application tests cover image-related functionality.

## Troubleshooting

- **`mvn` is not recognised:** use IntelliJ IDEA's bundled Maven and the `build-all` project.
- **Maven cannot resolve `imogene-shared` or `imogene-ga`:** run the full reactor build using `build-all/pom.xml`, rather than building the original module in isolation from a fresh clone.
- **HTTP 502 / “GA service unavailable on port 8081”:** start `com.service.GAService` and confirm that it is listening on port `8081`.
- **Port already in use:** stop any previous instance of the corresponding service before launching it again.

## Development status

The GA extraction and gateway forwarding have been implemented and tested. The planned Imogene-Gen extraction is being handled separately and is not yet part of this README's startup instructions. Further changes should update these instructions and the `build-all/pom.xml` module list accordingly.
