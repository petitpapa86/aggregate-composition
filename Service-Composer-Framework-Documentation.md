# Service Composer Framework Documentation

## Overview

The **Service Composer Framework** is a lightweight, Spring Boot-based framework for orchestrating complex business operations across multiple bounded contexts. It implements a **composition pattern** that allows independent services to collaborate on cross-cutting concerns while maintaining clean architectural boundaries.

### Key Features
- **Bounded Context Isolation**: Services remain independent and loosely coupled
- **Composition over Orchestration**: Declarative composition of business logic
- **Type-Safe Operations**: `TypedCompositionModel` eliminates casting errors
- **State-Driven Execution**: Reactor pattern with state-based coordination
- **Domain Event Publishing**: Integrated domain event publishing for event-driven architecture
- **Compensation Logic**: Built-in rollback capabilities for distributed transactions
- **Thread-Safe Context**: Request-scoped context propagation
- **Spring Integration**: Seamless integration with Spring Boot applications

### Architecture Principles

1. **Single Responsibility**: Each reactor handles one cross-cutting concern
2. **Dependency Injection**: Clean separation through constructor injection
3. **Functional Programming**: Pure business functions with side-effect isolation
4. **Event-Driven**: State changes trigger subsequent processing
5. **Fail-Fast**: Early validation prevents cascading failures

## Core Components

### 1. CompositionEngine
**Location**: `engine/CompositionEngine.java`
- **Role**: Central orchestrator that manages the composition lifecycle
- **Responsibilities**:
  - Request routing and handler discovery
  - Phase execution (INITIALIZATION → UPDATE → BACKGROUND)
  - Context propagation and thread safety
  - Error handling and compensation triggering

### 2. Composition Handlers
**Location**: `core/handlers/`
- **GetCompositionHandler**: Interface for GET request composition
- **PostCompositionHandler**: Interface for POST request composition with 3 phases:
  - `onInitialized()`: Setup and initialization
  - `onUpdated()`: Main business logic execution
  - `onBackgroundWork()`: Async cleanup and notifications

### 3. TypedCompositionModel
**Location**: `core/context/TypedCompositionModel.java`
- **Role**: Type-safe wrapper around `Map<String, Object>`
- **Features**:
  - Generic getters: `getRequiredString()`, `getDouble()`, etc.
  - Type-safe access: `get(key, Class<T>)`
  - Null-safe operations with `Optional<T>`

### 4. CompositionHandler Annotation
**Location**: `core/annotations/CompositionHandler.java`
- **Configuration**: Declarative handler registration
- **Properties**:
  - `route`: URL pattern for handler activation
  - `order`: Execution order (lower numbers execute first)
  - `methods`: HTTP methods this handler responds to

### 5. CompositionHandlerRegistry
**Location**: `core/registry/CompositionHandlerRegistry.java`
- **Role**: Automatic discovery and registration of composition handlers
- **Features**:
  - Spring `ApplicationContextAware` integration
  - Annotation-based discovery
  - Route-based handler lookup with ordering

### 6. DomainEventPublisher
**Location**: `shared/events/DomainEventPublisher.java`
- **Role**: Publishes domain events to registered listeners
- **Features**:
  - Synchronous and asynchronous event publishing
  - Type-safe event handling
  - Integration with composition handlers
  - Thread-safe event dispatching

## Framework Sequence Workflow

### Mermaid Sequence Diagram

```mermaid
sequenceDiagram
    participant Client
    participant Controller
    participant CompositionEngine
    participant Registry
    participant Handler1
    participant Handler2
    participant Handler3
    participant DomainEventPublisher
    participant EventListeners

    Client->>Controller: HTTP Request<br/>(GET/POST /some/route)

    Controller->>CompositionEngine: composeGet/Post(request, body)

    CompositionEngine->>CompositionEngine: Setup Context
    Note over CompositionEngine: ThreadLocal: requestId, path, method

    CompositionEngine->>Registry: getHandlers(path)
    Registry-->>CompositionEngine: Ordered Handler List

    alt GET Request
        CompositionEngine->>CompositionEngine: executeGetHandlers()
        loop For each GET handler
            CompositionEngine->>Handler1: handleGet(request, model)
            Handler1-->>CompositionEngine: Process result
        end
    else POST Request
        CompositionEngine->>CompositionEngine: executePostPhase("INITIALIZATION")
        loop For each POST handler
            CompositionEngine->>Handler1: onInitialized(request, model, scope)
            Handler1-->>CompositionEngine: Initialization complete
        end

        CompositionEngine->>CompositionEngine: executePostPhase("UPDATE")
        loop For each POST handler
            CompositionEngine->>Handler2: onUpdated(request, model, scope)
            Handler2-->>CompositionEngine: Business logic complete
            Handler2->>DomainEventPublisher: publish(domainEvents)
            DomainEventPublisher-->>EventListeners: notify(event)
            EventListeners-->>DomainEventPublisher: async processing
        end

        CompositionEngine->>CompositionEngine: executePostPhase("BACKGROUND")
        loop For each POST handler (async)
            CompositionEngine->>Handler3: onBackgroundWork(request, model, scope)
            Handler3-->>CompositionEngine: Background work complete
        end
    end

    CompositionEngine->>CompositionEngine: Cleanup Context
    Note over CompositionEngine: Clear ThreadLocal variables

    CompositionEngine-->>Controller: CompositionResult(model, context)
    Controller-->>Client: JSON Response
```

### Execution Phases

#### GET Composition (Simple)
```
Client Request → Handler Discovery → Sequential Execution → Response
```

#### POST Composition (Complex)
```
Phase 1: INITIALIZATION
├── Setup and validation
├── State initialization
├── Pre-processing

Phase 2: UPDATE
├── Business logic execution
├── State transitions
├── Domain event publishing
├── Cross-service coordination
└── Error handling

Phase 3: BACKGROUND (Async)
├── Email notifications
├── Analytics updates
├── Cache invalidation
├── Event-driven side effects
└── Cleanup operations
```

## How to Use the Framework

### 1. Create a Composition Handler

```java
package com.example.handlers;

import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.handlers.PostCompositionHandler;
import com.servicecomposer.core.context.TypedCompositionModel;
import com.servicecomposer.core.context.CompositionScope;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
@CompositionHandler(route = "/orders", order = 1)
public class OrderProcessingHandler implements PostCompositionHandler {

    private final OrderService orderService;

    @Override
    public void onInitialized(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);
        log.info("Initializing order processing");

        // Extract and validate request parameters
        String customerId = request.getParameter("customerId");
        if (customerId == null) {
            model.put("error", "Customer ID is required");
            model.put("orderState", "FAILED");
            return;
        }

        model.put("orderState", "INITIALIZED");
        model.put("customerId", customerId);
        model.put("orderId", "ORD-" + System.currentTimeMillis());
    }

    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);
        String currentState = model.getRequiredString("orderState");

        if (!"INITIALIZED".equals(currentState)) {
            return; // Not our turn
        }

        log.info("Processing order for customer: {}", model.getRequiredString("customerId"));

        try {
            // Business logic here
            Order order = createOrder(model);
            model.put("order", order);
            model.put("orderState", "PROCESSED");

        } catch (Exception e) {
            log.error("Order processing failed", e);
            model.put("orderState", "FAILED");
            model.put("error", e.getMessage());
        }
    }

    @Override
    public void onBackgroundWork(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);

        if ("PROCESSED".equals(model.getString("orderState").orElse(""))) {
            // Send confirmation email asynchronously
            sendConfirmationEmail(model);
        }
    }

    private Order createOrder(TypedCompositionModel model) {
        String customerId = model.getRequiredString("customerId");
        String orderId = model.getRequiredString("orderId");

        // Create order using service
        return orderService.createOrder(customerId, orderId);
    }

    private void sendConfirmationEmail(TypedCompositionModel model) {
        String orderId = model.getRequiredString("orderId");
        log.info("Sending confirmation email for order: {}", orderId);
        // Email sending logic here
    }
}
```

### 2. Create a Controller Endpoint

```java
package com.example.controllers;

import com.servicecomposer.engine.CompositionEngine;
import com.servicecomposer.core.context.CompositionResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
public class OrderController {

    private final CompositionEngine compositionEngine;

    @PostMapping("/orders")
    public ResponseEntity<CompositionResult> createOrder(
            @RequestParam String customerId,
            @RequestParam(required = false) String notes) {

        log.info("Creating order for customer: {}", customerId);

        // The framework will handle the composition automatically
        // based on the @CompositionHandler(route = "/orders") annotation
        CompositionResult result = compositionEngine.composePost(request, Map.of());

        if (result.getModel().containsKey("error")) {
            return ResponseEntity.badRequest().body(result);
        }

        return ResponseEntity.ok(result);
    }
}
```

### 3. Configure Spring Boot Application

```java
package com.example;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ServiceComposerExampleApplication {

    public static void main(String[] args) {
        SpringApplication.run(ServiceComposerExampleApplication.class, args);
    }
}
```

## Domain Event Integration

The Service Composer Framework integrates domain event publishing to enable event-driven architecture patterns. Domain events are published during the UPDATE phase of composition handlers, allowing for decoupled communication between bounded contexts.

### Publishing Domain Events in Handlers

```java
@Component
@RequiredArgsConstructor
@Slf4j
@CompositionHandler(route = "/orders", order = 1)
public class OrderProcessingHandler implements PostCompositionHandler {

    private final OrderService orderService;
    private final DomainEventPublisher eventPublisher;

    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);
        
        // Business logic execution
        Order order = createOrder(model);
        model.put("order", order);
        
        // Publish domain events
        OrderCreatedEvent orderCreated = new OrderCreatedEvent(order.getId(), order.getCustomerId());
        eventPublisher.publish(orderCreated);
        
        model.put("orderState", "PROCESSED");
    }
}
```

### Creating Domain Events

```java
package com.example.events;

import lombok.Value;

@Value
public class OrderCreatedEvent {
    String orderId;
    String customerId;
    LocalDateTime timestamp = LocalDateTime.now();
}
```

### Event Listeners

```java
@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventListener {

    private final EmailService emailService;
    private final InventoryService inventoryService;

    @EventListener
    public void handleOrderCreated(OrderCreatedEvent event) {
        log.info("Processing order created event for order: {}", event.getOrderId());
        
        // Send confirmation email
        emailService.sendOrderConfirmation(event.getOrderId());
        
        // Reserve inventory
        inventoryService.reserveItemsForOrder(event.getOrderId());
    }
}
```

### Domain Event Publisher Interface

```java
package com.servicecomposer.shared.events;

public interface DomainEventPublisher {
    void publish(Object event);
    void publishAsync(Object event);
    <T> void publish(Collection<T> events);
}
```

Let's create a complete working example of a user registration system that demonstrates the framework's capabilities.

### Domain Model

```java
package com.example.domain;

import lombok.Data;

@Data
public class User {
    private String id;
    private String email;
    private String name;
    private boolean emailVerified;
    private LocalDateTime createdAt;
}

@Data
public class EmailVerification {
    private String token;
    private String userId;
    private LocalDateTime expiresAt;
    private boolean used;
}
```

### Step 1: User Validation Handler

```java
package com.example.handlers;

import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.handlers.PostCompositionHandler;
import com.servicecomposer.core.context.TypedCompositionModel;
import com.servicecomposer.core.context.CompositionScope;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
@Slf4j
@CompositionHandler(route = "/users/register", order = 1)
public class UserValidationHandler implements PostCompositionHandler {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$"
    );

    @Override
    public void onInitialized(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);
        log.info("Initializing user registration validation");

        String email = request.getParameter("email");
        String name = request.getParameter("name");
        String password = request.getParameter("password");

        // Basic validation
        if (email == null || email.trim().isEmpty()) {
            model.put("registrationState", "FAILED");
            model.put("error", "Email is required");
            return;
        }

        if (name == null || name.trim().isEmpty()) {
            model.put("registrationState", "FAILED");
            model.put("error", "Name is required");
            return;
        }

        if (password == null || password.length() < 8) {
            model.put("registrationState", "FAILED");
            model.put("error", "Password must be at least 8 characters");
            return;
        }

        if (!EMAIL_PATTERN.matcher(email).matches()) {
            model.put("registrationState", "FAILED");
            model.put("error", "Invalid email format");
            return;
        }

        model.put("registrationState", "VALIDATED");
        model.put("email", email.trim().toLowerCase());
        model.put("name", name.trim());
        model.put("password", password); // In real app, hash this
    }
}
```

### Step 2: User Creation Handler

```java
package com.example.handlers;

import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.handlers.PostCompositionHandler;
import com.servicecomposer.core.context.TypedCompositionModel;
import com.servicecomposer.core.context.CompositionScope;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
@CompositionHandler(route = "/users/register", order = 2)
public class UserCreationHandler implements PostCompositionHandler {

    private final UserRepository userRepository;

    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);
        String currentState = model.getRequiredString("registrationState");

        if (!"VALIDATED".equals(currentState)) {
            return; // Not our turn
        }

        String email = model.getRequiredString("email");
        String name = model.getRequiredString("name");

        log.info("Creating user account for: {}", email);

        try {
            // Check if user already exists
            if (userRepository.findByEmail(email).isPresent()) {
                model.put("registrationState", "FAILED");
                model.put("error", "User with this email already exists");
                return;
            }

            // Create user
            User user = new User();
            user.setId(UUID.randomUUID().toString());
            user.setEmail(email);
            user.setName(name);
            user.setEmailVerified(false);
            user.setCreatedAt(LocalDateTime.now());

            User savedUser = userRepository.save(user);

            model.put("registrationState", "USER_CREATED");
            model.put("user", savedUser);
            model.put("userId", savedUser.getId());

            log.info("User created successfully: {}", savedUser.getId());

        } catch (Exception e) {
            log.error("User creation failed for: {}", email, e);
            model.put("registrationState", "FAILED");
            model.put("error", "Failed to create user account: " + e.getMessage());
        }
    }
}
```

### Step 3: Email Verification Handler

```java
package com.example.handlers;

import com.servicecomposer.core.annotations.CompositionHandler;
import com.servicecomposer.core.handlers.PostCompositionHandler;
import com.servicecomposer.core.context.TypedCompositionModel;
import com.servicecomposer.core.context.CompositionScope;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
@CompositionHandler(route = "/users/register", order = 3)
public class EmailVerificationHandler implements PostCompositionHandler {

    private final EmailService emailService;
    private final VerificationTokenRepository tokenRepository;

    @Override
    public void onUpdated(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);
        String currentState = model.getRequiredString("registrationState");

        if (!"USER_CREATED".equals(currentState)) {
            return; // Not our turn
        }

        String userId = model.getRequiredString("userId");
        String email = model.getRequiredString("email");

        log.info("Setting up email verification for user: {}", userId);

        try {
            // Create verification token
            EmailVerification verification = new EmailVerification();
            verification.setToken(UUID.randomUUID().toString());
            verification.setUserId(userId);
            verification.setExpiresAt(LocalDateTime.now().plusHours(24));
            verification.setUsed(false);

            tokenRepository.save(verification);

            model.put("registrationState", "VERIFICATION_SENT");
            model.put("verificationToken", verification.getToken());

            log.info("Email verification token created for user: {}", userId);

        } catch (Exception e) {
            log.error("Email verification setup failed for user: {}", userId, e);
            model.put("registrationState", "FAILED");
            model.put("error", "Failed to setup email verification: " + e.getMessage());
        }
    }

    @Override
    public void onBackgroundWork(HttpServletRequest request, Map<String, Object> composedModel, CompositionScope scope) {
        TypedCompositionModel model = new TypedCompositionModel(composedModel);

        if ("VERIFICATION_SENT".equals(model.getString("registrationState").orElse(""))) {
            String email = model.getRequiredString("email");
            String token = model.getRequiredString("verificationToken");

            // Send verification email asynchronously
            emailService.sendVerificationEmail(email, token);
            log.info("Verification email sent to: {}", email);
        }
    }
}
```

### Step 4: Registration Controller

```java
package com.example.controllers;

import com.servicecomposer.engine.CompositionEngine;
import com.servicecomposer.core.context.CompositionResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
public class RegistrationController {

    private final CompositionEngine compositionEngine;

    @PostMapping("/users/register")
    public ResponseEntity<Map<String, Object>> registerUser(
            @RequestParam String email,
            @RequestParam String name,
            @RequestParam String password,
            HttpServletRequest request) {

        log.info("User registration request for: {}", email);

        try {
            // The framework handles the composition automatically
            CompositionResult result = compositionEngine.composePost(request, Map.of());

            Map<String, Object> response = new HashMap<>();
            Map<String, Object> model = result.getModel();

            if (model.containsKey("error")) {
                response.put("success", false);
                response.put("error", model.get("error"));
                response.put("state", model.get("registrationState"));
                return ResponseEntity.badRequest().body(response);
            }

            // Successful registration
            response.put("success", true);
            response.put("message", "User registered successfully. Please check your email for verification.");
            response.put("userId", model.get("userId"));
            response.put("state", model.get("registrationState"));

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Registration failed for: {}", email, e);
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", "Registration failed: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }
}
```

## Testing the Framework

### Unit Test Example

```java
package com.example.handlers;

import com.servicecomposer.core.context.TypedCompositionModel;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserValidationHandlerTest {

    @Mock
    private HttpServletRequest request;

    private UserValidationHandler handler;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        handler = new UserValidationHandler();
    }

    @Test
    void testValidUserValidation() {
        // Arrange
        Map<String, Object> model = new HashMap<>();
        when(request.getParameter("email")).thenReturn("test@example.com");
        when(request.getParameter("name")).thenReturn("John Doe");
        when(request.getParameter("password")).thenReturn("password123");

        // Act
        handler.onInitialized(request, model, null);

        // Assert
        TypedCompositionModel typedModel = new TypedCompositionModel(model);
        assertEquals("VALIDATED", typedModel.getRequiredString("registrationState"));
        assertEquals("test@example.com", typedModel.getRequiredString("email"));
        assertEquals("John Doe", typedModel.getRequiredString("name"));
    }

    @Test
    void testInvalidEmailValidation() {
        // Arrange
        Map<String, Object> model = new HashMap<>();
        when(request.getParameter("email")).thenReturn("invalid-email");
        when(request.getParameter("name")).thenReturn("John Doe");
        when(request.getParameter("password")).thenReturn("password123");

        // Act
        handler.onInitialized(request, model, null);

        // Assert
        TypedCompositionModel typedModel = new TypedCompositionModel(model);
        assertEquals("FAILED", typedModel.getRequiredString("registrationState"));
        assertEquals("Invalid email format", typedModel.getRequiredString("error"));
    }
}
```

## Framework Benefits

### 1. **Separation of Concerns**
- Each handler focuses on a single responsibility
- Business logic is cleanly separated from HTTP concerns
- Easy to test individual components

### 2. **Composability**
- Handlers can be added, removed, or reordered without affecting others
- Route-based composition allows flexible handler combinations
- Order-based execution ensures predictable behavior

### 3. **Type Safety**
- `TypedCompositionModel` eliminates casting errors
- Compile-time type checking where possible
- Runtime type validation with clear error messages

### 4. **Error Resilience**
- Fail-fast validation prevents cascading failures
- Compensation patterns for rollback scenarios
- Comprehensive error handling and logging

### 5. **Event-Driven Architecture**
- Integrated domain event publishing
- Decoupled communication between bounded contexts
- Asynchronous event processing capabilities
- Support for event sourcing patterns

### 6. **Scalability**
- Stateless handlers support horizontal scaling
- Async background processing for non-blocking operations
- Thread-safe context propagation

### 7. **Maintainability**
- Declarative configuration reduces boilerplate
- Clear separation between framework and business logic
- Easy to extend and customize

This Service Composer Framework provides a powerful yet simple way to orchestrate complex business operations while maintaining clean architecture and testability.