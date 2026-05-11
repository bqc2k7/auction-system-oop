# DTO Refactoring Design Specification

## Overview
The goal of this refactoring is to standardize the communication payload between the client and server by ensuring that all network requests use Data Transfer Objects (DTOs) instead of raw primitives, arrays, or domain entities. This provides better decoupling between the network layer and the domain model, improving security and maintainability.

## Current State vs. Target State
Currently, `ConnectedClient.java` handles some requests using DTOs (`PlaceBidRequest`, `CreateItemRequest`, `CreateAuctionRequest`), but handles others using raw types:
- `LOGIN`: Uses `String[]` -> Will use `LoginRequest`
- `REGISTER`: Uses domain model `User` -> Will use `RegisterRequest`
- `WATCH_AUCTION`: Uses `Long` -> Will use `WatchAuctionRequest`

## Components

### 1. New DTO Classes (in `shared/src/main/java/com/auction/network/dto/`)
All new classes must implement `java.io.Serializable`.

#### `LoginRequest.java`
- Fields:
  - `String username`
  - `String password`
- Methods: Constructor, Getters.

#### `RegisterRequest.java`
- Fields:
  - `String username`
  - `String password`
  - `String email`
  - `String role`
  - `String fullName`
- Methods: Constructor, Getters.

#### `WatchAuctionRequest.java`
- Fields:
  - `Long auctionId`
- Methods: Constructor, Getters.

### 2. Server-side Updates (`server/src/main/java/ConnectedClient.java`)
- Modify `handleLogin(Object data)` to cast `data` to `LoginRequest` and extract username/password.
- Modify `handleRegister(Object data)` to cast `data` to `RegisterRequest` and map its fields to a new `User` object (or adjust `UserService` to accept the request/fields directly).
- Modify `handleWatchAuction(Object data)` to cast `data` to `WatchAuctionRequest` and extract the `auctionId`.

### 3. Client-side Updates
- Currently, the client UI (e.g., `LoginController`, `RegisterController`) has mock logic and does not actually send these requests yet. However, the client's networking stub/logic will be prepared to send these DTOs when implemented.

## Testing Strategy
- Update any existing unit tests for `ConnectedClient` or `UserService` if they rely on the old payload types.
- Ensure the project compiles successfully using `mvn clean compile`.
- Verify no Checkstyle violations using `mvn checkstyle:check`.

## Scope
This refactoring only applies to the network payload structuring. It does not introduce new features or modify the core auction logic.