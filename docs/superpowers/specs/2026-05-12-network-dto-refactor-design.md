# Network DTO Refactoring Design

## Overview
Refactor the server-side network layer to process requests using direct Data Transfer Objects (DTOs) and `instanceof` pattern matching, rather than relying on a generic `Request` wrapper and enum-based dispatch. This aligns the server with the client changes already implemented in another branch.

## Architecture & Components

### 1. `ConnectedClient.java` (Server Side)
- **`readMessages()`**: Update to pass the raw `Object` received from the stream directly to `processRequest(Object obj)`.
- **`processRequest(Object req)`**: 
  - Remove `switch (req.getType())`.
  - Implement an `if-else` chain utilizing Java's `instanceof` pattern matching (e.g., `if (req instanceof LoginRequest request)`).
  - Dispatch directly to the corresponding `handle*` methods.
- **`handle*` Methods**:
  - Update signatures to accept the specific DTO type (e.g., `handleLogin(LoginRequest request)` instead of `handleLogin(Object data)`).
  - Remove internal `instanceof` checks and casts.

### 2. DTO Additions (`shared/src/main/java/com/auction/network/dto/`)
- **`GetAuctionsRequest.java`**: Create a new, empty DTO class implementing `Serializable`. This is required to replace the old `RequestType.GET_AUCTIONS` enum signal.

## Data Flow
1. Server receives a serialized Object over the socket.
2. `ConnectedClient` passes the generic `Object` to `processRequest`.
3. `processRequest` evaluates the object's type using `instanceof`.
4. Upon a match, it routes the strongly-typed DTO to the respective handler method.
5. Handlers process the business logic without needing to cast the incoming data.

## Boundaries and Scope Constraints
- **Client Code**: Untouched. It is assumed the client is already sending raw DTOs without the `Request` wrapper.
- **`Request.java` / `RequestType.java`**: Leave them alone for now or delete them if the client branch already did, but we only focus on server compatibility. 

## Testing
- Ensure the server successfully compiles.
- Ensure all existing unit/integration tests that rely on server connection pass with the new DTO structures.