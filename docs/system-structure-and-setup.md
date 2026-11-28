# NanoHTTPD: Basic System Structure and Setup Instructions

## 1.4 Basic System Structure

A request passes through a small number of classes. When the application calls
`start()` on its `NanoHTTPD` subclass, the library creates a server socket and
starts a listener thread (`ServerRunnable`). The listener accepts each
connection and hands it through `IAsyncRunner` to a `ClientHandler` worker
thread. `ClientHandler` creates an `HTTPSession` for the connection and calls
`execute()` repeatedly to support keep-alive.

On each iteration, `execute()` reads the next request and parses its method,
URI, headers, and query parameters. The session calls `NanoHTTPD.handle()`,
which runs registered interceptors before the application's `serve()` method.
That method returns a `Response`, and the session calls `Response.send()` to
write the status line, headers, and body to the client. If the connection is
not kept open, or the client disconnects or times out, `ClientHandler` closes
the socket. Request and server errors are handled by the library and returned
as HTTP error responses.


## 1.5 Setup Instructions

### 1.5.1 Prerequisites

A Java Development Kit (JDK), Apache Maven, and curl are required. The project
declares Java source and target level 1.7 in the root
[`pom.xml`](../pom.xml). JDK 8 or 11 is recommended.

### 1.5.2 Build

Run this command from the repository root. A successful build ends with
`BUILD SUCCESS`.

```shell
mvn -DskipTests compile
```

### 1.5.3 Run

Run `HelloServer`, which listens on port 8080. Use the command for your
operating system:

```powershell
java -cp "core\target\classes;samples\target\classes" org.nanohttpd.samples.http.HelloServer
```

```shell
java -cp "core/target/classes:samples/target/classes" org.nanohttpd.samples.http.HelloServer
```

### 1.5.4 Verify

In a new terminal, send a request (`curl.exe` in PowerShell):

```shell
curl.exe -i "http://localhost:8080/?username=Ada"
```

The expected response is `HTTP/1.1 200 OK` with a body greeting Ada:

```text
HTTP/1.1 200 OK
Content-Type: text/html
Connection: keep-alive
Content-Length: 67

<html><body><h1>Hello server</h1>
<p>Hello, Ada!</p></body></html>
```

### 1.5.5 Stop

Press Enter in the server terminal or press Ctrl+C. To run the Maven tests:

```shell
mvn test
```

### 1.5.6 Notes

The [`README.md`](../README.md) contains some outdated package examples, such
as `fi.iki.elonen.NanoHTTPD`, `org.nanohttpd.NanoHTTPD`, and
`org.nanohttpd.SimpleWebServer`. In this version, the relevant classes are
`org.nanohttpd.protocols.http.NanoHTTPD` and
`org.nanohttpd.webserver.SimpleWebServer`.

The Maven formatter plugin may rewrite Java files during a build. Check
`git status` after building.
