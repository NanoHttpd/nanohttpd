# 5. Task 4: Software Dependency and Change-Readiness Assessment

## 5.1 Dependency Analysis Approach

This section analyses the dependency structure and change readiness of **NanoHTTPD 2.3.2-SNAPSHOT**. The assessment uses the Maven reactor POMs, module POMs, Gradle configuration, source code, and the following generated evidence files:

1. `docs/dep-tree.txt` — Maven dependency tree.
2. `docs/dep-analyze.txt` — Maven dependency analysis.
3. `docs/dep-updates.txt` — available dependency updates.
4. `docs/plugin-updates.txt` — available Maven plugin updates.

The following Maven commands were used or assessed:

```powershell
mvn dependency:tree -Dverbose
mvn dependency:analyze
mvn versions:display-dependency-updates
mvn versions:display-plugin-updates
mvn clean test
mvn -DskipTests package
mvn -DskipTests package dependency:analyze
mvn org.owasp:dependency-check-maven:12.1.0:aggregate
```

For this report, dependencies are classified as:

- **Direct**: declared in a module POM.
- **Transitive**: introduced by another dependency.
- **Compile**: required for compilation and runtime.
- **Provided**: required for compilation but supplied by the embedding application or runtime.
- **Test**: used only during testing.
- **Internal**: one NanoHTTPD module depending on another NanoHTTPD module.

A complete OWASP Dependency-Check run was attempted but did not complete. The NVD update was still in progress after approximately 13 minutes, no NVD API key was configured, and a PKIX certificate warning was reported for `jvnet-nexus-releases`. Therefore, the report separates locally verifiable POM and version evidence from vulnerability conclusions obtained from official Apache advisories.

No CVE is accepted solely from an AI-generated explanation or an uncompleted dependency scan.

AI use should be documented in the group's shared AI Usage Log or appendix. Verification evidence for dependency conclusions is maintained through POM files, Maven reports, official advisory references, and source inspection rather than by relying on AI-generated explanations alone.

### 5.1.1 Summary of AI Verification and Corrections

To satisfy verification requirements, AI-assisted dependency observations were cross-checked against module POMs, Maven build outputs, and Java source imports. Key corrections recorded during Task 4 include:

| Initial / AI-Assisted Observation | Verification Method | Verified Reality & Correction Applied |
|---|---|---|
| Assuming all dependencies in `fileupload` are Apache-2.0 licensed | Inspected `fileupload/pom.xml` and dependency metadata | `commons-fileupload:1.3.1` and `commons-io:2.2` are Apache 2.0, whereas `javax.servlet:servlet-api:2.5` has no `<licenses>` declaration in its POM and is governed by CDDL/GPLv2 binary distribution terms. |
| Treating the 72 compiler errors in `docs/dep-analyze.txt` as `webserver` source defects | Inspected `docs/dep-analyze.txt` lifecycle log and `webserver` source | `dependency:analyze` forked `test-compile` without first packaging `nanohttpd` (`core`), so `webserver` could not resolve `core` symbols. `mvn -DskipTests package` succeeds, and `mvn -DskipTests package dependency:analyze` resolves the reactor correctly. |
| Assuming `samples` uses `nanohttpd-webserver` at compile time | Inspected `samples/pom.xml` and all `.java` files in `samples` | `samples/pom.xml` declares `nanohttpd-webserver` with `compile` scope, but `HelloServer`, `DebugServer`, and `TempFilesServer` only import `org.nanohttpd.*` core classes. |

## 5.2 Internal Dependencies

### 5.2.1 Maven Reactor Structure

The root POM declares the following modules:

1. `core`
2. `samples`
3. `webserver`
4. `websocket`
5. `markdown-plugin`
6. `nanolets`
7. `fileupload`

The Gradle project names are defined in `settings.gradle` and map to the same directories:

| Maven artifact | Gradle project name | Directory |
|---|---|---|
| `nanohttpd` | `:nanohttpd` | `core` |
| `nanohttpd-samples` | `:nanohttpd-samples` | `samples` |
| `nanohttpd-webserver` | `:nanohttpd-webserver` | `webserver` |
| `nanohttpd-websocket` | `:nanohttpd-websocket` | `websocket` |
| `nanohttpd-webserver-markdown-plugin` | `:nanohttpd-webserver-markdown-plugin` | `markdown-plugin` |
| `nanohttpd-nanolets` | `:nanohttpd-nanolets` | `nanolets` |
| `nanohttpd-apache-fileupload` | `:nanohttpd-apache-fileupload` | `fileupload` |

### 5.2.2 Module Dependencies

| Dependent module | Dependency | Scope |
|---|---|---|
| `nanohttpd-webserver` | `nanohttpd` | compile |
| `nanohttpd-samples` | `nanohttpd`, `nanohttpd-webserver` | compile |
| `nanohttpd-websocket` | `nanohttpd` | compile |
| `nanohttpd-nanolets` | `nanohttpd` | compile |
| `nanohttpd-apache-fileupload` | `nanohttpd` | provided |
| `nanohttpd-webserver-markdown-plugin` | `nanohttpd`, `nanohttpd-webserver` | provided |

The core module is the principal internal dependency. `NanoHTTPD`, `HTTPSession`, `IHTTPSession`, `Response`, and the temp-file and threading abstractions are consumed by multiple modules.

The core package structure shows that `org.nanohttpd.protocols.http` and its subpackages form the core HTTP control layer. The main package depends on `request`, `response`, `content`, `sockets`, `threading`, `tempfiles`, and `util` abstractions. Source inspection identifies reverse dependencies in which subpackages import classes from `org.nanohttpd.protocols.http`, creating bidirectional package coupling rather than a strictly acyclic hierarchy:

- `org.nanohttpd.protocols.http` ↔ `org.nanohttpd.protocols.http.response` (`NanoHTTPD` and `HTTPSession` depend on `Response` and `Status`, while `Response` imports `NanoHTTPD`).
- `org.nanohttpd.protocols.http` ↔ `org.nanohttpd.protocols.http.tempfiles` (`NanoHTTPD`, `ClientHandler`, and `HTTPSession` use `ITempFileManager` and `ITempFile`, while `DefaultTempFileManager` and `DefaultTempFile` import `NanoHTTPD`).
- `org.nanohttpd.protocols.http` ↔ `org.nanohttpd.protocols.http.threading` (`NanoHTTPD` uses `IAsyncRunner` and `DefaultAsyncRunner`, while both import `ClientHandler`).
- `org.nanohttpd.protocols.http` ↔ `org.nanohttpd.util` (`NanoHTTPD` uses `IFactory`, `IFactoryThrowing`, and `IHandler`, while `ServerRunner` imports `NanoHTTPD`).

In addition, one lateral cycle exists between sibling subpackages: `org.nanohttpd.protocols.http.response` ↔ `org.nanohttpd.protocols.http.content` (`Response` imports `ContentType`, and `CookieHandler` imports `Response`).

### 5.2.3 Relocation and Legacy Coordinate Metadata

The `relocation/pom.xml` is not included in the main Maven reactor declared in the root POM. It is relocation metadata for Maven users of the legacy `com.nanohttpd` coordinates used by version 2.2.0. Its POM and child relocation POMs redirect consumers to the current `org.nanohttpd` coordinates. It should be treated as release/distribution metadata rather than runtime source dependency.

### 5.2.4 Verified POM and Build Defects

#### Samples module redundancy

`samples/pom.xml` declares both `nanohttpd` and `nanohttpd-webserver` with compile scope. The `HelloServer`, `DebugServer`, and `TempFilesServer` sample sources use the core HTTP API and do not reference the `org.nanohttpd.webserver` package or its classes. The webserver dependency is therefore redundant in the current source implementation and can unnecessarily increase the sample module's dependency surface.

#### Obsolete `mainClass` values

The executable JAR configurations in:

- `webserver/pom.xml`
- `websocket/pom.xml`
- `markdown-plugin/pom.xml`

still specify old `fi.iki.elonen.*` package names. The source classes now use `org.nanohttpd.*`. Consequently, executing the generated JAR with the configured manifest may produce `ClassNotFoundException` or cannot-find-main-class behaviour until the `mainClass` values are corrected.

#### `dependency:analyze` webserver compiler failure

The 72 compiler errors in `docs/dep-analyze.txt` report that `org.nanohttpd.protocols.http`, `Response`, `IHTTPSession`, `Status`, and `ServerRunner` cannot be found in the webserver module. The cause is the build lifecycle used for `dependency:analyze`: it runs through `test-compile` without first packaging the core JAR in the same invocation. The core module is present as an internal reactor dependency, but webserver cannot resolve its classes as a packaged artifact at that point.

Running:

```powershell
mvn -DskipTests package dependency:analyze
```

packages the core JAR and succeeds in resolving the reactor. Running `mvn package dependency:analyze` without skipping tests is still stopped by the legacy Surefire/JDK 11 test JVM issue. The original compiler errors should not be recorded as source-code defects or webserver package defects.

### 5.2.5 Undeclared Dependencies

`docs/dep-analyze.txt` identifies two undeclared core test dependencies:

- `org.apache.httpcomponents:httpcore:4.2.4:test`
- `org.hamcrest:hamcrest-core:1.3:test`

They are introduced transitively. Test sources directly or transitively reference their API/test support. They should be declared directly to avoid future removal or classpath drift.

## 5.3 External Dependencies

### 5.3.1 External Dependency Inventory

| Dependency | Version | Module | Relationship | Scope | Purpose | Licence |
|---|---|---|---|---|---|---|
| JUnit | 4.12 | all modules | direct/transitive root | test | Unit testing | Eclipse Public License 1.0 |
| Hamcrest Core | 1.3 | core, through JUnit | transitive | test | Assertions | BSD 3-Clause |
| Apache HttpClient | 4.2.5 | core | direct | test | HTTP integration tests | Apache Licence 2.0 |
| Apache HttpMime | 4.2.5 | core | direct | test | MIME integration tests | Apache Licence 2.0 |
| Apache HttpClient | 4.4.1 | webserver, nanolets, fileupload | direct | test | HTTP integration tests | Apache Licence 2.0 |
| Apache HttpMime | 4.4.1 | fileupload | direct | test | Multipart HTTP tests | Apache Licence 2.0 |
| HttpCore | 4.2.4 | core | transitive | test | HttpClient test support | Apache Licence 2.0 |
| Commons Logging | 1.1.1 / 1.2 | HTTP test modules | transitive | test | HTTP client logging | Apache Licence 2.0 |
| Commons Codec | 1.6 / 1.9 | HTTP test modules | transitive | test | HTTP encoding support | Apache Licence 2.0 |
| Commons FileUpload | 1.3.1 | fileupload | direct | compile | Multipart file upload | Apache Licence 2.0 |
| Commons IO | 2.2 | fileupload | transitive | compile | I/O support | Apache Licence 2.0 |
| Servlet API | 2.5 | fileupload | direct | provided | Servlet integration API | POM has no licence declaration; binary distribution is subject to CDDL/GPLv2 terms |
| Pegdown | 1.4.1 | markdown-plugin | direct | compile | Markdown processing | Apache Licence 2.0 |
| Parboiled Java | 1.1.5 | markdown-plugin | transitive | compile | Pegdown parser support | Apache Licence 2.0 |
| Parboiled Core | 1.1.5 | markdown-plugin | transitive | compile | Parser framework support | Apache Licence 2.0 |
| ASM | 4.1 | markdown-plugin | transitive | compile | Bytecode/parser support | BSD 3-Clause |
| ASM Tree | 4.1 | markdown-plugin | transitive | compile | ASM support | BSD 3-Clause |
| ASM Analysis | 4.1 | markdown-plugin | transitive | compile | ASM support | BSD 3-Clause |
| ASM Util | 4.1 | markdown-plugin | transitive | compile | ASM support | BSD 3-Clause |
| Mockito All | 1.9.5 | websocket | direct | test | Test mocking | MIT |
| Jetty WebSocket Client | 9.3.0.M2 | websocket | direct | test | WebSocket integration tests | Apache Licence 2.0 / EPL 1.0 |
| Jetty WebSocket Common/API/IO/Util | 9.3.0.M2 | websocket | transitive | test | WebSocket test support | Apache Licence 2.0 / EPL 1.0 |

### 5.3.2 Direct and Transitive Dependency Chains

#### Markdown plugin

```text
Pegdown 1.4.1
└── Parboiled Java 1.1.5
    ├── Parboiled Core 1.1.5
    ├── ASM 4.1
    ├── ASM Tree 4.1
    ├── ASM Analysis 4.1
    └── ASM Util 4.1
```

#### File upload module

```text
Commons FileUpload 1.3.1
└── Commons IO 2.2
```

The file upload module also declares `javax.servlet:servlet-api:2.5` as a `provided` dependency. Source inspection confirms that `NanoFileUpload` itself does not import `javax.servlet.*` (it extends `FileUpload` and adapts `IHTTPSession` via `UploadContext`); the dependency is declared for host environments or Commons FileUpload servlet integrations, which must supply a compatible Servlet API if used.

#### WebSocket test module

```text
Mockito All 1.9.5
Jetty WebSocket Client 9.3.0.M2
├── Jetty Util 9.3.0.M2
├── Jetty IO 9.3.0.M2
├── WebSocket Common 9.3.0.M2
│   └── WebSocket API 9.3.0.M2
```

### 5.3.3 Project and Third-Party Licence Summary

NanoHTTPD is distributed under the BSD 3-Clause Licence, as stated in the root POM and `LICENSE.txt`.

Licences of Apache, Eclipse, BSD, and MIT dependencies are compatible with internal development and BSD redistribution for the listed versions, provided that required notices and licence files are retained. The Servlet API 2.5 POM does not contain a `<licenses>` element. It should not be described as Apache-licensed solely because the file-upload module is an Apache project.

Before a maintained release, the project should verify full distribution licences and retain the following:

- BSD 3-Clause notices for NanoHTTPD and ASM-related dependencies.
- Apache Licence notices for Apache and Pegdown dependencies.
- Eclipse Public Licence 1.0 notice for JUnit.
- MIT licence notice for Mockito.
- Applicable Apache/EPL dual-license notices for Jetty.
- Applicable CDDL/GPLv2 distribution terms for Servlet API 2.5.

### 5.3.4 External Dependency Matrix

| Module | Commons FileUpload | Commons IO | Servlet API | Pegdown | Parboiled/ASM | HttpClient | Jetty/Mockito | JUnit |
|---|---|---|---|---|---|---|---|---|
| core | — | — | — | — | — | test 4.2.5 | — | test |
| webserver | — | — | — | — | — | test 4.4.1 | — | test |
| samples | — | — | — | — | — | — | — | test |
| websocket | — | — | — | — | — | — | test | test |
| nanolets | — | — | — | — | — | test 4.4.1 | — | test |
| fileupload | compile 1.3.1 | transitive 2.2 | provided 2.5 | — | — | test 4.4.1 | — | test |
| markdown-plugin | — | — | — | compile 1.4.1 | transitive | — | — | test |

## 5.4 Dependency-Related Maintenance Issues

### 5.4.1 Known and Officially Documented Vulnerabilities

The following findings are from official Apache security/security-announcement information and are separate from the incomplete local OWASP scan:

| Dependency | Known vulnerability | Fixed in | Assessment |
|---|---|---|---|
| Commons FileUpload 1.3.1 | CVE-2016-1000031: unsafe deserialization context / remote code execution risk | 1.3.3 | High: upload module is directly exposed to application input |
| Commons FileUpload 1.3.1 | CVE-2016-3092: multipart boundary rejection Denial of Service | 1.3.2 | High: multipart request parsing is affected |
| Commons FileUpload 1.3.1 | CVE-2023-24998: no limit on the number of file parts | 1.5 | High: attacker-controlled file count may exhaust resources |
| Commons FileUpload 1.3.1 | CVE-2025-48976: multipart header memory exhaustion Denial of Service | 1.6.0 | High: public or internet-facing uploads require immediate review |
| Commons IO 2.2 | CVE-2021-29425: limited path traversal issue | Update per Apache advisory/maintainer guidance | Medium-High: verify use of file-name and path APIs |
| Commons IO 2.2 | CVE-2024-47554: Denial of Service | Update per Apache advisory/maintainer guidance | Medium-High: attack reach depends on actual I/O usage |

These entries make version 1.3.1 unsuitable for an unmitigated production file-upload deployment. An upgrade should be prioritised, but it must be accompanied by multipart characterisation tests, limits on request size and file count, and review of application-level upload handling.

### 5.4.2 Unsupported or Deprecated Dependencies

The `dep-updates.txt` report confirms newer versions:

| Current dependency | Reported newer version | Evidence |
|---|---|---|
| JUnit 4.12 | 4.13.2 | `dep-updates.txt` |
| HttpClient 4.2.5 | 4.5.14 | `dep-updates.txt` |
| HttpMime 4.2.5 | 4.5.14 | `dep-updates.txt` |
| HttpClient 4.4.1 | 4.5.14 | `dep-updates.txt` |
| HttpMime 4.4.1 | 4.5.14 | `dep-updates.txt` |
| Jetty WebSocket Client 9.3.0.M2 | 9.4.58.v20250814 | `dep-updates.txt` |
| Mockito All 1.9.5 | 1.10.19 | `dep-updates.txt` |
| Pegdown 1.4.1 | 1.6.0 | `dep-updates.txt` |
| Commons FileUpload 1.3.1 | 1.6.0 | `dep-updates.txt` |
| Maven Wagon SSH 2.7 | 3.5.3 | `dep-updates.txt` |

Pegdown 1.4.1 was announced as end-of-life in 2016 and should not be upgraded casually. The author recommended migration to `flexmark-java`, but compatibility may differ under modern JDKs. Rendering fixture tests and JDK compatibility tests are mandatory before replacement.

### 5.4.3 Version and Scope Conflicts

HttpClient test dependencies differ by module:

- core: 4.2.5;
- webserver, nanolets, and fileupload: 4.4.1;
- core transitive HttpCore: 4.2.4.

Commons Logging and Commons Codec versions also differ across HTTP test dependency trees. This creates inconsistent test environments and complicates dependency conflict resolution.

Markdown and fileupload use the core module with `provided` scope, while webserver, websocket, samples, and nanolets use it with `compile` scope. This is appropriate for separately packaged extension modules, but embedding applications must supply compatible core and webserver versions.

### 5.4.4 Build-Tool and Build-Reproducibility Risks

Verified plugin-update and POM evidence includes:

- Maven Surefire 2.18.1.
- Maven Compiler 3.3.
- Maven Assembly 2.2-beta-5.
- JaCoCo 0.7.4.201502262128.
- Maven Javadoc 2.10.1.
- Maven JXR 2.4.
- Maven PMD 3.2.
- Maven Checkstyle 2.15.
- Maven Release 2.5.1.
- Maven Site 3.4.

The local `mvn clean test` run failed in the core module because Surefire 2.18.1 ran under JDK 11 and the forked test JVM terminated with 0 tests executed. This is not proof of a source test failure. It indicates JDK/plugin compatibility and build reproducibility risk.

The project POM has no minimum Maven or JDK policy and `plugin-updates.txt` reports that the project does not define a minimum Maven version. The websocket POM also leaves `maven-jar-plugin` without an explicit version. The assembly plugin and old build plugins should be upgraded and pinned only through a JDK/Maven compatibility matrix.

### 5.4.5 SNAPSHOT and Package Risks

All modules use `2.3.2-SNAPSHOT`. A snapshot coordinate may resolve inconsistent artifacts across builds and consumers. Production use should move to a fixed release version, immutable artifact, or explicitly tested snapshot baseline.

### 5.4.6 Excessive Dependencies and Coupling

The module dependency surface is relatively low: only webserver, samples, websocket, nanolets, fileupload, and Markdown extensions depend on core. The main risk is not lateral module coupling but the centrality of core APIs and external runtime dependencies in upload and Markdown modules.

## 5.5 Dependency Diagram / Matrix

### 5.5.1 Internal Dependency Diagram

```plantuml
@startuml
title NanoHTTPD Internal Dependency Diagram

package "NanoHTTPD Reactor 2.3.2-SNAPSHOT" {
  [nanohttpd Core] as core
  [webserver] as webserver
  [samples] as samples
  [websocket] as websocket
  [nanolets] as nanolets
  [apache-fileupload] as fileupload
  [webserver-markdown-plugin] as markdown
}

webserver --> core : compile
samples --> core : compile
samples --> webserver : compile
websocket --> core : compile
nanolets --> core : compile
fileupload --> core : provided
markdown --> core : provided
markdown --> webserver : provided
@enduml
```

### 5.5.2 External Dependency Diagram

```plantuml
@startuml
title NanoHTTPD External Dependency Diagram

[Core] --> [HttpClient 4.2.5] : test
[Core] --> [HttpMime 4.2.5] : test
[Core] --> [JUnit 4.12] : test

[Webserver] --> [Core] : compile
[Webserver] --> [HttpClient 4.4.1] : test
[Webserver] --> [JUnit 4.12] : test

[Samples] --> [Core] : compile
[Samples] --> [Webserver] : compile
[Samples] --> [JUnit 4.12] : test

[Nanolets] --> [Core] : compile
[Nanolets] --> [HttpClient 4.4.1] : test
[Nanolets] --> [JUnit 4.12] : test

[FileUpload] --> [Core] : provided
[FileUpload] --> [Commons FileUpload 1.3.1] : compile
[Commons FileUpload 1.3.1] --> [Commons IO 2.2] : transitive
[FileUpload] --> [Servlet API 2.5] : provided
[FileUpload] --> [HttpClient 4.4.1] : test
[FileUpload] --> [HttpMime 4.4.1] : test
[FileUpload] --> [JUnit 4.12] : test

[Markdown Plugin] --> [Core] : provided
[Markdown Plugin] --> [Webserver] : provided
[Markdown Plugin] --> [Pegdown 1.4.1] : compile
[Pegdown 1.4.1] --> [Parboiled 1.1.5] : transitive
[Parboiled 1.1.5] --> [ASM 4.1] : transitive
[Markdown Plugin] --> [JUnit 4.12] : test

[WebSocket] --> [Core] : compile
[WebSocket] --> [Mockito 1.9.5] : test
[WebSocket] --> [Jetty WebSocket 9.3.0.M2] : test
[WebSocket] --> [JUnit 4.12] : test
@enduml
```

### 5.5.3 Dependency Matrix

The external dependency matrix is presented in Section 5.3.4. It must be read with scope annotations: test dependencies do not belong to the runtime artifact unless packaging or application configuration changes that scope.

## 5.6 Preliminary Change-Impact Assessment and Change-Readiness Rating

### 5.6.1 Change-Impact Map

```plantuml
@startuml
title Preliminary Change-Impact Map

rectangle "Core HTTP API" {
  component "NanoHTTPD"
  component "HTTPSession"
  component "IHTTPSession"
  component "Response"
  component "Temp-file interfaces"
}

component "Webserver"
component "Samples"
component "WebSocket"
component "Nanolets"
component "FileUpload"
component "Markdown Plugin"

"NanoHTTPD" --> "HTTPSession"
"Temp-file interfaces" --> "HTTPSession"

"NanoHTTPD" --> "Webserver"
"IHTTPSession" --> "Webserver"
"Response" --> "Webserver"

"NanoHTTPD" --> "WebSocket"
"IHTTPSession" --> "WebSocket"
"Response" --> "WebSocket"

"NanoHTTPD" --> "Nanolets"
"IHTTPSession" --> "Nanolets"
"Response" --> "Nanolets"

"IHTTPSession" --> "FileUpload"
"Temp-file interfaces" ..> "FileUpload" : "test suite"

"NanoHTTPD" --> "Markdown Plugin"
"IHTTPSession" --> "Markdown Plugin"
"Response" --> "Markdown Plugin"
"Webserver" --> "Markdown Plugin" : "WebServerPlugin SPI"

"NanoHTTPD" --> "Samples"
"IHTTPSession" --> "Samples"
"Response" --> "Samples"
"Temp-file interfaces" --> "Samples" : "TempFilesServer"
@enduml
```

### 5.6.2 Component Impact Table

| Proposed change | Directly affected | Indirectly affected | Primary risk | Required validation |
|---|---|---|---|---|
| Modify `NanoHTTPD` lifecycle or request dispatch | core | webserver, websocket, nanolets, fileupload, markdown, samples | API or protocol regression | Core, HTTP, WebSocket, routing, upload and plugin tests |
| Modify `IHTTPSession` or `HTTPSession` | core, request-processing code | webserver, fileupload, nanolets | Header, body, parameter or session incompatibility | HTTP, keep-alive, and upload tests |
| Modify `Response` or status handling | core | every module creating responses | Incorrect status, headers, gzip or chunking | Response unit and integration tests |
| Modify temp-file implementation | core temp-file classes | file upload and large POST handling | Data loss or temporary-file leakage | Upload and temp-file tests |
| Upgrade Commons FileUpload | fileupload | upload API and host applications | Parsing incompatibility and security regression | Characterisation and multipart integration tests |
| Replace Pegdown | markdown-plugin | Markdown rendering and plugin packaging | Rendering and JDK compatibility differences | Markdown fixture tests |
| Upgrade HttpClient test libraries | core, webserver, nanolets, fileupload | test behavior | Test instability or API incompatibility | Full test suites under pinned JDK |
| Upgrade Jetty WebSocket test client | websocket | WebSocket integration tests | Handshake or protocol incompatibility | Echo and connection tests |
| Upgrade build plugins | root POM and modules | full build | Build failure or changed reports | Clean package/build and test rerun |
| Change NanoHTTPD project version | every module POM | downstream consumers | Maven resolution mismatch | Reactor, install, and sample-consumer build |

### 5.6.3 Overall Change-Readiness Assessment Summary

| Assessment Dimension | Readiness Rating | Justification and Evidence |
|---|---|---|
| Extension and plugin modularity | High | Optional modules isolate major features and are independently represented in the Maven reactor. |
| Core HTTP API stability | Moderate-to-Low | Multiple modules depend on `NanoHTTPD`, `IHTTPSession`, `HTTPSession`, and `Response`; core signature changes have a wide ripple effect. |
| Build and test reproducibility | Low | Legacy Surefire, JaCoCo, compiler, and assembly plugin versions; no documented minimum JDK/Maven version; `mvn clean test` fails under JDK 11. |
| External dependency health | Low | Commons FileUpload 1.3.1 has multiple public CVEs and Commons IO 2.2 has additional known issues; Pegdown is end-of-life. |
| File-upload change readiness | Low | The module combines an outdated upload library, known vulnerabilities, Commons IO transitive dependency, and a provided Servlet API. |
| Markdown plugin change readiness | Moderate-Low | Pegdown and old Parboiled/ASM transitive dependencies require rendering and JDK compatibility validation. |
| Test dependency readiness | Moderate | Test dependencies are identifiable and scoped, but versions differ by module and test plugins lack JDK reproducibility. |
| Licence and compliance readiness | Moderate-Low | Main project and key Apache/Eclipse licences are known, but Servlet and several transitive dependency licences require complete release verification. |
| Release-coordinate readiness | Low | All modules use `2.3.2-SNAPSHOT`; snapshot coordinates may resolve inconsistent artifacts across builds and downstream consumers. |

## 5.7 Dependency Management Recommendations

### 5.7.1 Immediate Actions

1. Prioritise replacement or upgrade of Commons FileUpload 1.3.1 and Commons IO 2.2.
2. Complete a Dependency-Check/SBOM scan with an NVD API key and preserve HTML/JSON evidence.
3. Pin Maven and JDK versions and add Maven Enforcer rules.
4. Specify an explicit `maven-jar-plugin` version in `websocket/pom.xml`.
5. Correct the obsolete `fi.iki.elonen.*` manifest `mainClass` values.
6. Remove the redundant `nanohttpd-webserver` compile dependency from `samples/pom.xml` if no future sample use is planned.
7. Declare HttpCore and Hamcrest Core directly if they are directly used by source or test code.

### 5.7.2 Short-Term Actions

1. Upgrade Surefire and JaCoCo together and verify tests under a pinned JDK and Maven version.
2. Centralise JUnit and HttpClient test versions using properties or dependency management.
3. Characterise Commons FileUpload behavior before upgrade and enforce upload limits.
4. Replace or isolate Pegdown behind an interface and evaluate `flexmark-java` with rendering fixtures.
5. Upgrade Jetty and Mockito test dependencies in an isolated WebSocket test branch.
6. Run `mvn -DskipTests package dependency:analyze` to package the core JAR and re-record dependency-analyzer evidence under JDK 11.

### 5.7.3 Medium-Term Actions

1. Establish a direct/transitive dependency-review policy.
2. Generate dependency-update and vulnerability reports for every release.
3. Record all distribution licences and notice requirements in an SBOM or licence manifest.
4. Add build checks that reject missing plugin versions and undeclared direct dependencies.
5. Establish supported JDK and Maven compatibility ranges before changing source/target Java levels.

### 5.7.4 Long-Term Actions

1. Add adapters or stable interfaces around core HTTP APIs.
2. Define compatibility ranges for optional modules and host-provided dependencies.
3. Adopt reproducible builds with a pinned Maven wrapper/toolchain and fixed release coordinates.
4. Use dependency automation for reviewable upgrade pull requests.
5. Continuously monitor vulnerability, licence, and dependency age in CI.
