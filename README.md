# Smart Campus Sensor & Room Management API

This is a RESTful API for a "Smart Campus" system. It helps track rooms, sensors, and sensor readings. The project is built using Java and JAX-RS (Jersey) with an embedded Grizzly server, so it runs as a standalone application.

**Student ID:** 20231839

## API Structure

- **Base URL**: `http://localhost:8081/api/v1`
- **In-Memory Storage**: Since no database was allowed, data is stored in a thread-safe `DataStore` (Singleton).

### Main Endpoints

- `GET /api/v1`: Get API metadata and links (Discovery/HATEOAS).
- `GET /api/v1/rooms`: List all rooms.
- `POST /api/v1/rooms`: Add a new room.
- `DELETE /api/v1/rooms/{id}`: Decommission a room.
- `GET /api/v1/sensors`: List sensors (can filter by `?type=...`).
- `POST /api/v1/sensors`: Register a sensor to a room.
- `POST /api/v1/sensors/{id}/readings`: Add a reading to a sensor (Sub-resource).

## How to Build and Run

You need Java 21 and Maven.

1. Build the project:
   mvn clean package

2. Run the application:
   java -jar target/smart-campus-api-1.0-SNAPSHOT.jar

3. Stop the server:
   Press Enter in the terminal.

## Sample Commands (cURL)

1. Get API Info (Discovery)
   curl -X GET http://localhost:8081/api/v1

2. Add a New Room
   curl -X POST http://localhost:8081/api/v1/rooms -H "Content-Type: application/json" -d '{"id": "LAB-1", "name": "Main Computer Lab", "capacity": 50}'

3. Register a Sensor to the Room
   curl -X POST http://localhost:8081/api/v1/sensors -H "Content-Type: application/json" -d '{"id": "SENS-01", "type": "Temperature", "status": "ACTIVE", "roomId": "LAB-1"}'

4. Log a Sensor Reading (Sub-Resource)
   curl -X POST http://localhost:8081/api/v1/sensors/SENS-01/readings -H "Content-Type: application/json" -d '{"value": 22.5}'

5. Attempt to Delete an Occupied Room (Error Test)
   curl -X DELETE http://localhost:8081/api/v1/rooms/LAB-1
   (Note: Because the room contains SENS-01, this safely returns an HTTP 409 Conflict to prevent data orphans).

## Conceptual Report

**Part 1: Service Architecture & Setup**

1. JAX-RS Resource Lifecycle and Data Storage:
   By default, the JAX-RS runtime treats resource classes as "per-request." This dictates that a new instance of the class is instantiated for every incoming HTTP request and is destroyed immediately upon response generation. Consequently, attempting to store collections (such as rooms or sensors) as instance variables within the resource classes would result in immediate data loss on subsequent requests. To prevent this, data storage is delegated to a separate DataStore class implemented via the Singleton pattern, ensuring all concurrent client requests interact with the identical in-memory instance.

2. The Role of Hypermedia (HATEOAS):
   The provision of Hypermedia (HATEOAS) facilitates dynamic API discoverability. Rather than requiring client applications to hardcode static endpoints, the API provides navigational URI links within the response payload. This decoupling benefits client developers by removing rigid dependencies on the server's routing structure, thereby allowing the backend architecture to evolve without breaking existing client implementations.

**Part 2: Room Management**

3. Returning Resource IDs versus Full Objects:
   Returning an array of resource IDs minimizes initial network bandwidth and payload size; however, it necessitates multiple supplementary GET requests from the client to retrieve detailed metadata for each room, inherently increasing overall application latency. Conversely, returning full room objects increases the initial payload weight but optimizes client-side processing by providing all necessary data to render the user interface immediately, negating the need for secondary HTTP calls.

4. DELETE Operation Idempotency:
   The implemented DELETE operation maintains strict idempotency. Idempotency guarantees that executing the identical operation multiple times yields the exact same server state as a single execution. If a DELETE request successfully removes a specified room, a subsequent identical request will not alter the server state or trigger a critical failure; the target room simply remains deleted, fulfilling the architectural constraint.

**Part 3: Sensor Operations & Linking**

5. Handling Unsupported Media Types:
   The resource methods are explicitly annotated with @Consumes(MediaType.APPLICATION_JSON). If a client attempts to transmit a payload in an unsupported format, such as text/plain, the JAX-RS framework actively intercepts the request during the routing phase. It prevents the underlying Java method logic from executing and automatically returns an HTTP 415 (Unsupported Media Type) error response to the client.

6. @QueryParam versus Path Parameters:
   Path parameters (e.g., /sensors/type/CO2) are typically designed to identify specific, fixed sub-resources within a strict hierarchical tree. In contrast, query parameters (e.g., /sensors?type=CO2) are inherently suited for optional operations, such as filtering, sorting, or pagination applied to an existing collection. Utilizing @QueryParam is architecturally superior for filtering, as it transparently indicates that the parameter acts as an optional modifier upon the broader /sensors collection.

**Part 4: Deep Nesting with Sub-Resources**

7. Architectural Benefits of the Sub-Resource Locator Pattern:
   The Sub-Resource Locator pattern prevents the emergence of overly complex, monolithic controller classes. Rather than centralizing all room, sensor, and reading logic into a single file, this pattern allows the /sensors/{id}/readings URI path to be cleanly delegated to an autonomous SensorReadingResource class. This separation of concerns adheres to the Single Responsibility Principle, resulting in a codebase that is highly modular and substantially easier to test and maintain.

**Part 5: Advanced Error Handling & Logging**

8. Semantics of HTTP 422 versus 404:
   Returning an HTTP 404 Not Found error semantically implies that the requested URI itself (e.g., /api/v1/sensors) does not exist on the server. HTTP 422 Unprocessable Entity is semantically superior when the target URI is correct and the JSON payload syntax is perfectly valid, but the server refuses the request because the semantic content (such as a referenced roomId that does not exist in the database) violates established dependency rules.

9. Cybersecurity Risks of Exposing Stack Traces:
   Exposing raw Java stack traces constitutes a critical vulnerability regarding unintended information disclosure. Malicious actors can analyze these traces to identify precise framework versions (e.g., Jersey, Tomcat), internal package hierarchies, and system directories. This internal architecture knowledge can then be mapped against public Common Vulnerabilities and Exposures (CVE) databases to formulate highly targeted exploits.

10. Advantages of JAX-RS Filters over Manual Logging:
    Utilizing JAX-RS filters adheres strictly to the DRY (Don't Repeat Yourself) design principle. Manually inserting standard logging functions (such as Logger.info()) into every distinct resource method introduces redundant code duplication and clutters the core business logic. Implementing a filter isolates this cross-cutting concern, allowing the application to intercept and log all incoming network traffic and outgoing responses globally from a single, centralized component.
