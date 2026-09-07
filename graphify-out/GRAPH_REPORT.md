# Graph Report - SPACE-FIT  (2026-09-06)

## Corpus Check
- 609 files · ~307,476 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 3876 nodes · 11529 edges · 197 communities (142 shown, 39 thin omitted)
- Extraction: 87% EXTRACTED · 13% INFERRED · 0% AMBIGUOUS · INFERRED: 1546 edges (avg confidence: 0.81)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `d9f26292`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- BusinessMessagePublisher
- admin/package.json
- CatalogModuleApi
- IdentityTransactionalIntegrationTest
- .generate
- com.fasterxml.jackson.annotation.JsonAnySetter
- .toDomain
- StockReservation
- org.springframework.transaction.annotation.Transactional
- Label
- StockEntity
- ProductVariant
- User
- CustomerEndpointSecurityTest.java
- ReliableCatalogEventPublisher.java
- org.junit.jupiter.api.Test
- UuidGenerator
- .save
- PermissionCode
- api-client/src/index.ts
- org.springframework.data.jpa.repository.Query
- Customer
- RoleCode
- CustomerSelfService
- ProductApplicationService
- CatalogModuleApi.java
- org.springframework.context.annotation.Configuration
- CustomerQueryService.java
- Category
- AwsSqsMessagePoller
- .searchForSales
- EventEnvelope
- CustomerRepository
- .toDomain
- UUID
- front/package.json
- Product
- ProductImage
- Stock
- Address
- MessageHandler
- VariantInput
- StockMovement
- ReliableCatalogEventPublisherTest.java
- DomainValidationException
- CatalogConflictException
- BrazilianState
- org.springframework.http.ResponseEntity
- org.springframework.web.bind.annotation.RestController
- tools.jackson.databind.ObjectMapper
- AuditAction
- CustomerEvent
- IdentityApplicationException
- IdentityAuthenticationProvider
- PageRequest
- AwsSnsMessageTransport
- .toDomain
- .context
- IdentityPrincipal
- auth/src/index.ts
- org.springframework.stereotype.Component
- AuthControllerTest.java
- Users
- UserRepositoryAdapter
- CustomerAddressController
- What You Must Do When Invoked
- IdentityExceptionHandler.java
- AddressNotFoundException
- StockMovementType.java
- org.springframework.web.bind.annotation.ExceptionHandler
- AppRouter.tsx
- org.springframework.web.bind.annotation.GetMapping
- storefront/package.json
- .quoteVariants
- Login
- AdminUserControllerTest
- contracts/src/index.ts
- .exposesAllBoundariesAndCompletesAnOrderInventoryLifecycle
- CustomerQueryAndAdminServiceTest.java
- StockSnapshotProjection
- org.springframework.stereotype.Repository
- compilerOptions
- IdentitySecurityErrorWriter
- LabelEntity
- CustomerRegistrationRequestedHandler.java
- OutboxStateService
- AdminCategoryController
- CatalogModuleApiTest.java
- .response
- IdentityDomainException
- CustomerClient
- config/package.json
- jakarta.persistence.Entity
- auth/package.json
- AdminUserController.java
- SPACE FIT Frontend Foundation
- CustomerNotFoundException
- CatalogDatabaseMigrationTest
- api-client/package.json
- ProductTest
- StockReservationApplicationService.java
- Order Aggregate
- MessagingProperties
- SPACE FIT — Semantic Design System for Stitch
- mvnw
- org.springframework.security.access.prepost.PreAuthorize
- .printData
- MessageHandlerInvokerTest
- contracts/package.json
- design-tokens/package.json
- ui/package.json
- graphify reference: extra exports and benchmark
- StockMovementRepositoryAdapter
- .csrf
- IdentityEvent
- SpacefitApplication
- .Product
- Postman — Identity e Customer
- CustomerEventWiringTest
- VariantView
- admin/tsconfig.json
- vite.ts
- storefront/tsconfig.json
- SPACE FIT — Lotes de compartilhamento/exportação do Stitch
- Google Stitch MCP — configuração para o SPACE FIT
- CustomerDatabaseMigrationTest
- TestConfiguration
- com.spacefit:spacefit
- Owner Operations Screens
- Space Fit Visual Identity Board
- Space Fit Backend Architecture
- SPACE FIT Frontend Design System
- V202609021600__catalog_create_product_catalog.sql
- Space Fit Logo on Navy Background
- V202609021610__catalog_create_inventory_and_labels.sql
- Space Fit Transparent Logo Asset
- Module Ownership
- Security Architecture
- Identity Module
- Google Stitch Storefront Guide
- V202609021410__identity_create_security_tables.sql
- V202609021440__identity_create_audit_log.sql
- CatalogApiPolicyTest
- CustomerEndpointSecurityTest
- CatalogEventSupport
- Stock Reservation
- Q: acha que deveria dividir o front end em dois ou so um unificado w
- Q: acha melhor ja começar o front ou terminar o back todo ?
- Q: cria o prompt para criação das pastas e configuração sem telas, com conexões do backend e tipos para futura integração Google Stitch
- Q: consegue me dizer que tipo de arquitetura estamos trabalhando, pq sei que n é um mvc
- storefront/src/main.tsx
- api-client/tsconfig.json
- auth/tsconfig.json
- config/tsconfig.json
- contracts/tsconfig.json
- design-tokens/tsconfig.json
- ui/tsconfig.json
- graphify reference: add a URL and watch a folder
- graphify reference: commit hook and native CLAUDE.md integration
- graphify reference: incremental update and cluster-only
- CatalogPermissions
- UnsupportedMessageException
- V202609021510__customer_create_tables.sql
- V202609021430__identity_create_spring_session_tables.sql
- V202609021530__messaging_create_reliability_tables.sql
- graphify reference: GitHub clone and cross-repo merge
- graphify reference: transcribe video and audio
- Space Fit — AWS Messaging
- AGENTS.md
- extraction-spec.md
- README.md
- identity.app_user
- design-tokens/src/index.ts
- CustomerRegistrationOutcomeHandler
- org.springframework.context.annotation.Bean
- AppErrorBoundary.tsx
- SPACE FIT Admin — reconciliação Stitch/API
- Q: fassa o prompt para que crie as telas do admin do modelo que eu tenho do design no stitch projeto 3324361861713833242
- .Fixtures
- Q: Diagnosticar print do login administrativo mostrando Não foi possível conectar ao servidor
- ProductFormPage

## God Nodes (most connected - your core abstractions)
1. `Product` - 97 edges
2. `User` - 91 edges
3. `PermissionCode` - 86 edges
4. `Stock` - 78 edges
5. `RoleCode` - 77 edges
6. `Address` - 72 edges
7. `Category` - 69 edges
8. `Customer` - 68 edges
9. `StockMovement` - 61 edges
10. `Role` - 55 edges

## Surprising Connections (you probably didn't know these)
- `CounterSale Aggregate` --semantically_similar_to--> `Order Item Snapshot`  [INFERRED] [semantically similar]
  docs/sales/TECHNICAL.md → docs/order/TECHNICAL.md
- `PublicImageResponse` --references--> `UUID`  [EXTRACTED]
  code/front/packages/contracts/src/catalog/index.ts → code/front/packages/contracts/src/common/index.ts
- `Separate POS Lifecycle` --conceptually_related_to--> `Order Module`  [EXTRACTED]
  docs/sales/TECHNICAL.md → docs/order/TECHNICAL.md
- `Local Transport Profile` --conceptually_related_to--> `Messaging Architecture`  [INFERRED]
  docs/architecture/DOCKER.md → docs/architecture/MESSAGING.md
- `Product Browsing Experience` --semantically_similar_to--> `Boutique Fitness Positioning`  [INFERRED] [semantically similar]
  docs/frontend/design-system.md → docs/brand/space-fit-brand.md

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Conceptually Related To** — docs_order_technical_checkout_orchestration, docs_payment_technical_payment_aggregate, docs_sales_technical_atomic_counter_sale [EXTRACTED 1.00]
- **Conceptually Related To** — docs_stitch_google_stitch_owner_prompts_owner_operations_screens, docs_identity_technical_identity_module, docs_order_technical_order_module, docs_payment_technical_payment_module, docs_reporting_technical_reporting_module, docs_sales_technical_sales_module, docs_notification_technical_notification_module [EXTRACTED 1.00]
- **Shares Data With** — docs_reporting_technical_sales_fact, docs_order_technical_order_aggregate, docs_sales_technical_counter_sale [EXTRACTED 1.00]
- **Brand Driven Frontend System** — docs_brand_space_fit_brand_brand_identity, docs_frontend_design_system_semantic_design_tokens, docs_frontend_design_system_accessible_ecommerce_ui, docs_frontend_design_system_product_experience [EXTRACTED 1.00]
- **Checkout Coordination** — docs_architecture_architecture_checkout_orchestration, docs_cart_technical_cart_checkout_api, docs_catalog_technical_stock_reservation, docs_customer_technical_customer_query_api [EXTRACTED 1.00]
- **Defines Brand Palette** — docs_frontend_desing_system_space_navy, docs_frontend_desing_system_off_white, docs_frontend_desing_system_white, docs_frontend_desing_system_champagne, docs_frontend_desing_system_gray, docs_frontend_desing_system_black [EXTRACTED 1.00]
- **Defines Logo Colorway** — docs_frontend_logo_com_fundo_navy_background, docs_frontend_logo_com_fundo_white_primary_mark, docs_frontend_logo_com_fundo_champagne_accents [EXTRACTED 1.00]
- **Forms Primary Logo Lockup** — docs_frontend_logo_com_fundo_wordmark, docs_frontend_logo_com_fundo_dumbbell_symbol, docs_frontend_logo_com_fundo_sparkle_motifs, docs_frontend_logo_com_fundo_tagline [EXTRACTED 1.00]
- **Forms Primary Logo Lockup** — docs_frontend_logo_sem_fundo_serif_wordmark, docs_frontend_logo_sem_fundo_dumbbell_symbol, docs_frontend_logo_sem_fundo_champagne_sparkles, docs_frontend_logo_sem_fundo_tagline [EXTRACTED 1.00]
- **Reliable Event Processing** — docs_architecture_events_order_lifecycle_events, docs_architecture_events_stock_lifecycle_events, docs_architecture_events_payment_lifecycle_events, docs_architecture_messaging_transactional_outbox [INFERRED 0.85]
- **Enables Flexible Brand Application** — docs_frontend_logo_sem_fundo_transparent_background, docs_frontend_logo_sem_fundo_serif_wordmark, docs_frontend_logo_sem_fundo_dumbbell_symbol, docs_frontend_logo_sem_fundo_champagne_sparkles [INFERRED 0.95]
- **Expresses Brand Positioning** — docs_frontend_logo_com_fundo_dumbbell_symbol, docs_frontend_logo_com_fundo_sparkle_motifs, docs_frontend_logo_com_fundo_tagline, docs_frontend_logo_com_fundo_strength_and_elegance [INFERRED 0.95]
- **Expresses Brand Positioning** — docs_frontend_logo_sem_fundo_dumbbell_symbol, docs_frontend_logo_sem_fundo_champagne_sparkles, docs_frontend_logo_sem_fundo_tagline, docs_frontend_logo_sem_fundo_strength_and_elegance [INFERRED 0.95]
- **Expresses Brand Positioning** — docs_frontend_desing_system_brand_essence, docs_frontend_desing_system_brand_pillars, docs_frontend_desing_system_tone_of_voice, docs_frontend_desing_system_photographic_style, docs_frontend_desing_system_brand_muses [INFERRED 0.95]
- **Forms Visual System** — docs_frontend_desing_system_logo_system, docs_frontend_desing_system_color_palette, docs_frontend_desing_system_typography, docs_frontend_desing_system_graphic_elements, docs_frontend_desing_system_ui_components [INFERRED 0.95]

## Communities (197 total, 39 thin omitted)

### Community 0 - "BusinessMessagePublisher"
Cohesion: 0.13
Nodes (17): BusinessMessagePublisher, CatalogModuleIntegrationTest, Seed, CustomerModuleIntegrationTest, IdentityModuleIntegrationTest, IdentityDatabaseMigrationTest, SpacefitApplicationTests, org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest (+9 more)

### Community 1 - "admin/package.json"
Cohesion: 0.07
Nodes (27): dependencies, react, react-dom, react-router-dom, @space-fit/api-client, @space-fit/auth, @space-fit/config, @space-fit/contracts (+19 more)

### Community 2 - "CatalogModuleApi"
Cohesion: 0.33
Nodes (4): CatalogModuleApi, Override, CatalogItemRequest, CatalogReservationResult

### Community 3 - "IdentityTransactionalIntegrationTest"
Cohesion: 0.11
Nodes (12): ActorAuthorization, UserAdminView, RoleRepository, RoleQueryService, PageResult, UserManagementService, Actor, ActorType (+4 more)

### Community 5 - "com.fasterxml.jackson.annotation.JsonAnySetter"
Cohesion: 0.09
Nodes (12): CreateAddressRequest, UpdateAddressRequest, UpdateCustomerProfileRequest, ReplaceUserRolesRequest, UpdateUserStatusRequest, Override, LoginRequest, Override (+4 more)

### Community 6 - ".toDomain"
Cohesion: 0.06
Nodes (8): CatalogPersistenceMapper, CategoryEntity, ProductEntity, Override, ProductImageEntity, Override, ProductVariantEntity, StockMovementEntity

### Community 7 - "StockReservation"
Cohesion: 0.09
Nodes (9): ReservationView, StockReservationRepository, StockReservationApplicationService, StockReference, StockReservation, StockReservationItem, Override, StockReservationRepositoryAdapter (+1 more)

### Community 8 - "org.springframework.transaction.annotation.Transactional"
Cohesion: 0.11
Nodes (8): CategoryRepositoryAdapter, Override, Override, ProductRepositoryAdapter, Override, SpringDataCategoryRepository, SpringDataProductRepository, org.springframework.transaction.annotation.Transactional

### Community 9 - "Label"
Cohesion: 0.09
Nodes (6): AdminLabelResponse, LabelStatusRequest, LabelView, Label, LabelCode, LabelTest

### Community 10 - "StockEntity"
Cohesion: 0.13
Nodes (3): StockEntity, Override, StockRepositoryAdapter

### Community 12 - "User"
Cohesion: 0.07
Nodes (6): Override, Role, PasswordHash, User, UserTest, IdentityTechnicalContextTest

### Community 13 - "CustomerEndpointSecurityTest.java"
Cohesion: 0.16
Nodes (16): CatalogEndpointSecurityTest.TestConfiguration, Status, ALREADY_EXISTS, CREATED, DISABLED, CatalogEndpointSecurityTest, TestConfiguration, org.springframework.beans.factory.annotation.Autowired (+8 more)

### Community 14 - "ReliableCatalogEventPublisher.java"
Cohesion: 0.07
Nodes (17): CatalogEvent, ProductActivatedEvent, ProductActivatedPayload, ProductCreatedEvent, ProductCreatedPayload, ProductDeactivatedEvent, ProductDeactivatedPayload, StockChangedEvent (+9 more)

### Community 15 - "org.junit.jupiter.api.Test"
Cohesion: 0.05
Nodes (15): ArchitectureVerificationTest, CatalogPersistenceAdaptersTest, CustomerResponsePrivacyTest, CustomerPublicApiContractTest, OrderLikeCheckout, CustomerValueObjectsTest, AuditLogTest, AuthorizationDomainTest (+7 more)

### Community 16 - "UuidGenerator"
Cohesion: 0.09
Nodes (15): BootstrapFirstOwner, OwnerBootstrapCommand, OwnerBootstrapResult, FunctionalInterface, UuidGenerator, FirstOwnerBootstrapRunner, Override, BootstrapOwner (+7 more)

### Community 17 - ".save"
Cohesion: 0.16
Nodes (5): CreateProductRequest, UpdateProductRequest, CreateProductCommand, UpdateProductCommand, ProductApplicationServiceTest

### Community 18 - "PermissionCode"
Cohesion: 0.05
Nodes (41): PermissionResponse, RoleResponse, RoleView, PermissionCode, ADDRESS_MANAGE_OWN, AUDIT_READ, CART_MANAGE_OWN, CATALOG_READ (+33 more)

### Community 19 - "api-client/src/index.ts"
Cohesion: 0.08
Nodes (28): AuthClient, CsrfTokenManager, isApiErrorResponse(), NetworkError, RequestAbortedError, RequestTimeoutError, HttpClient, HttpClientOptions (+20 more)

### Community 20 - "org.springframework.data.jpa.repository.Query"
Cohesion: 0.18
Nodes (10): SpringDataStockRepository, SpringDataStockReservationRepository, SpringDataCustomerRepository, SpringDataAuditLogRepository, SpringDataUserRepository, org.springframework.data.jpa.repository.EntityGraph, org.springframework.data.jpa.repository.JpaRepository, org.springframework.data.jpa.repository.JpaSpecificationExecutor (+2 more)

### Community 21 - "Customer"
Cohesion: 0.13
Nodes (4): Customer, CustomerRepositoryAdapter, Override, CustomerTest

### Community 22 - "RoleCode"
Cohesion: 0.07
Nodes (22): IdentityQueryService, Override, PageRequest, PageResult, UserSearchCriteria, UserRepository, Override, Permission (+14 more)

### Community 23 - "CustomerSelfService"
Cohesion: 0.06
Nodes (13): CustomerCorrelationId, CustomerProfileResponse, CustomerSelfService, AddAddressCommand, AddressInput, AddressView, CustomerProfileView, UpdateAddressCommand (+5 more)

### Community 24 - "ProductApplicationService"
Cohesion: 0.14
Nodes (14): CatalogQueryService, InventoryApplicationService, LabelApplicationService, CatalogEventPublisher, CatalogIdGenerator, CatalogSecurityContext, LabelRepository, LabelSequence (+6 more)

### Community 25 - "CatalogModuleApi.java"
Cohesion: 0.11
Nodes (6): CatalogInventoryMovement, CatalogQueryApi, CatalogQuote, CatalogSalesApi, CatalogSalesItem, CatalogStockSnapshot

### Community 26 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.14
Nodes (10): Override, IdentityInfrastructureConfiguration, PasswordEncoderConfiguration, MessagingConfiguration, PasswordInfrastructureTest, jakarta.annotation.PostConstruct, org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean, org.springframework.boot.context.properties.EnableConfigurationProperties (+2 more)

### Community 27 - "CustomerQueryService.java"
Cohesion: 0.12
Nodes (7): AddressSnapshot, CustomerQueryService, Override, CustomerCheckoutView, CustomerQueryApi, CustomerSummary, CustomerQueryAndAdminServiceTest

### Community 28 - "Category"
Cohesion: 0.06
Nodes (13): AdminCategoryTreeResponse, CreateCategoryRequest, UpdateCategoryRequest, PublicCategoryResponse, PublicCategoryTreeResponse, CategoryApplicationService, CategoryInput, CategoryTreeView (+5 more)

### Community 29 - "AwsSqsMessagePoller"
Cohesion: 0.23
Nodes (7): AwsMessagingConfiguration, AwsSqsMessagePoller, InboundMessageProcessor, Override, LocalMessageTransport, org.springframework.boot.autoconfigure.condition.ConditionalOnProperty, software.amazon.awssdk.services.sqs.SqsClient

### Community 30 - ".searchForSales"
Cohesion: 0.21
Nodes (4): QuoteView, SalesItemView, CatalogModuleApiTest, SuppressWarnings

### Community 31 - "EventEnvelope"
Cohesion: 0.23
Nodes (6): EventEnvelope, Override, ObjectMapper, TransactionalBusinessMessagePublisherTest, AwsSnsMessageTransportTest, tools.jackson.databind.JsonNode

### Community 32 - "CustomerRepository"
Cohesion: 0.12
Nodes (12): CustomerRegistrationService, Override, CustomerEventIdGenerator, FunctionalInterface, CustomerEventPublisher, FunctionalInterface, CustomerIdGenerator, FunctionalInterface (+4 more)

### Community 33 - ".toDomain"
Cohesion: 0.08
Nodes (7): AuditLogEntity, IdentityPersistenceMapper, Override, PermissionEntity, Override, RoleEntity, UserEntity

### Community 34 - "UUID"
Cohesion: 0.07
Nodes (47): AdminClient, AddImageRequest, AdminCategoryResponse, AdminCategoryTreeResponse, AdminImageResponse, AdminLabelResponse, AdminMovementResponse, AdminProductResponse (+39 more)

### Community 35 - "front/package.json"
Cohesion: 0.06
Nodes (35): devDependencies, eslint, @eslint/js, prettier, @types/node, @types/react, @types/react-dom, typescript (+27 more)

### Community 38 - "Stock"
Cohesion: 0.11
Nodes (3): StockView, Stock, StockTest

### Community 39 - "Address"
Cohesion: 0.10
Nodes (3): Address, CustomerAddressTest, CustomerPersistenceAdaptersTest

### Community 40 - "MessageHandler"
Cohesion: 0.16
Nodes (7): MessageHandlerInvoker, ProcessedMessageEntity, Override, ProcessedMessageId, ProcessedMessageRepository, MessageHandler, jakarta.persistence.Embeddable

### Community 41 - "VariantInput"
Cohesion: 0.19
Nodes (3): CreateVariantRequest, UpdateVariantRequest, VariantInput

### Community 42 - "StockMovement"
Cohesion: 0.09
Nodes (13): StockMovementRequest, MovementView, DomainValidationException, StockMovement, StockMovementType, ADJUSTMENT, COUNTER_SALE, DAMAGE (+5 more)

### Community 43 - "ReliableCatalogEventPublisherTest.java"
Cohesion: 0.12
Nodes (12): CatalogTechnicalContext, Override, CustomerActorAuthorization, Override, SpringSecurityCurrentActor, AuditApi, AuditCommand, CurrentActor (+4 more)

### Community 44 - "DomainValidationException"
Cohesion: 0.15
Nodes (4): DomainValidationException, MoneyValues, TextValues, CatalogPersistenceMapperTest

### Community 45 - "CatalogConflictException"
Cohesion: 0.08
Nodes (13): CatalogApplicationException, DuplicateCatalogValueException, CatalogConflictException, CatalogDomainException, CategoryHierarchyException, DuplicateCategoryNameException, ProductVariantConflictException, ReservationConflictException (+5 more)

### Community 46 - "BrazilianState"
Cohesion: 0.06
Nodes (36): BrazilianState, AC, AL, AM, AP, BA, CE, DF (+28 more)

### Community 47 - "org.springframework.http.ResponseEntity"
Cohesion: 0.27
Nodes (7): ApiErrorResponse, CustomerExceptionHandler, ApiErrorResponse, FieldErrorResponse, FieldErrorResponse, jakarta.servlet.http.HttpServletRequest, org.springframework.http.ResponseEntity

### Community 48 - "org.springframework.web.bind.annotation.RestController"
Cohesion: 0.14
Nodes (17): AddImageRequest, AdminImageController, AdminLabelController, AdminMovementResponse, AdminStockController, AdminCustomerController, CustomerProfileController, CustomerPermissions (+9 more)

### Community 49 - "tools.jackson.databind.ObjectMapper"
Cohesion: 0.15
Nodes (9): OutboundMessageEntity, OutboundMessageRepository, OutboundMessageStatus, FAILED, PENDING, PUBLISHED, TransactionalBusinessMessagePublisher, org.springframework.data.domain.Pageable (+1 more)

### Community 50 - "AuditAction"
Cohesion: 0.06
Nodes (29): AuditLogResponse, AuditApplicationService, PageResult, IdentityAuditApiAdapter, Override, AuditLogView, AuditSearchCriteria, AuditLogRepository (+21 more)

### Community 51 - "CustomerEvent"
Cohesion: 0.09
Nodes (7): CustomerCreatedEvent, CustomerCreatedPayload, CustomerEvent, Override, CustomerEventContractTest, SpringCustomerEventPublisherTest, org.junit.jupiter.api.AfterEach

### Community 52 - "IdentityApplicationException"
Cohesion: 0.07
Nodes (10): ApplicationAccessDeniedException, BootstrapConfigurationException, CustomerRegistrationNotFoundException, EmailAlreadyRegisteredException, IdentityApplicationException, InvalidCredentialsException, InvalidRoleSelectionException, RoleNotFoundException (+2 more)

### Community 53 - "IdentityAuthenticationProvider"
Cohesion: 0.15
Nodes (11): AuthenticationManagerAdapter, Override, IdentityAuthenticationProvider, Override, Override, PasswordHashingAdapter, org.springframework.security.authentication.AuthenticationManager, org.springframework.security.authentication.AuthenticationProvider (+3 more)

### Community 54 - "PageRequest"
Cohesion: 0.17
Nodes (9): PageResponse, PageResult, MovementSearchCriteria, PageRequest, PageResult, ProductSearchCriteria, PageResult, PageResult (+1 more)

### Community 55 - "AwsSnsMessageTransport"
Cohesion: 0.39
Nodes (4): AwsSnsMessageTransport, Override, software.amazon.awssdk.services.sns.model.MessageAttributeValue, software.amazon.awssdk.services.sns.SnsClient

### Community 56 - ".toDomain"
Cohesion: 0.08
Nodes (7): AddressEntity, AddressRepositoryAdapter, Override, CustomerEntity, CustomerPersistenceMapper, SpringDataAddressRepository, org.springframework.data.jpa.repository.Modifying

### Community 58 - "IdentityPrincipal"
Cohesion: 0.09
Nodes (13): AuthSessionView, IdentityPrincipal, Override, Override, Override, SpringSessionAdapter, AuthenticationInfrastructureTest, SpringSessionAdapterTest (+5 more)

### Community 59 - "auth/src/index.ts"
Cohesion: 0.21
Nodes (9): App(), AppProviders(), AuthProvider(), AppRouter(), container, hasAnyRole(), hasEveryPermission(), hasPermission() (+1 more)

### Community 60 - "org.springframework.stereotype.Component"
Cohesion: 0.12
Nodes (15): CatalogCorrelationScope, CatalogEventIdGenerator, FunctionalInterface, Override, ThreadLocalCatalogCorrelationScope, SpringCustomerEventPublisher, CorrelationIdResolver, CorrelationIdFilter (+7 more)

### Community 61 - "AuthControllerTest.java"
Cohesion: 0.05
Nodes (25): BooleanSupplier, AuthController, AuthSessionResponse, CustomerRegistrationResponse, AuthenticationService, CustomerRegistrationView, LoginCommand, Override (+17 more)

### Community 62 - "Users"
Cohesion: 0.14
Nodes (5): Override, Roles, Sessions, Users, AuthenticationServiceTest

### Community 63 - "UserRepositoryAdapter"
Cohesion: 0.21
Nodes (5): Override, PostgresLabelSequence, Override, UserRepositoryAdapter, jakarta.persistence.EntityManager

### Community 64 - "CustomerAddressController"
Cohesion: 0.26
Nodes (3): AddressRequestMapper, AddressResponse, CustomerAddressController

### Community 65 - "What You Must Do When Invoked"
Cohesion: 0.08
Nodes (24): For /graphify add and --watch, For /graphify query, For the commit hook and native CLAUDE.md integration, For --update and --cluster-only, /graphify, Honesty Rules, Interpreter guard for subcommands, Part A - Structural extraction for code files (+16 more)

### Community 66 - "IdentityExceptionHandler.java"
Cohesion: 0.33
Nodes (11): jakarta.validation.ConstraintViolationException, org.slf4j.Logger, org.springframework.dao.DataIntegrityViolationException, org.springframework.dao.OptimisticLockingFailureException, org.springframework.http.converter.HttpMessageNotReadableException, org.springframework.http.HttpStatus, org.springframework.web.bind.annotation.RestControllerAdvice, org.springframework.web.bind.MethodArgumentNotValidException (+3 more)

### Community 67 - "AddressNotFoundException"
Cohesion: 0.21
Nodes (4): AddressNotFoundException, AddressOwnershipException, InactiveCustomerException, CustomerDomainException

### Community 68 - "StockMovementType.java"
Cohesion: 0.27
Nodes (3): StockAdjustmentRequest, CatalogRequestValidationTest, jakarta.validation.Validator

### Community 69 - "org.springframework.web.bind.annotation.ExceptionHandler"
Cohesion: 0.24
Nodes (6): ApiErrorResponse, FieldErrorResponse, IdentityExceptionHandler, ApiErrorResponse, FieldErrorResponse, org.springframework.web.bind.annotation.ExceptionHandler

### Community 70 - "AppRouter.tsx"
Cohesion: 0.10
Nodes (47): AdminLayout(), nav, api, AuthContext, AuthContextValue, useAuth(), RequirePermission(), RequireSession() (+39 more)

### Community 71 - "org.springframework.web.bind.annotation.GetMapping"
Cohesion: 0.11
Nodes (7): AdminStockResponse, UpdateMinimumStockRequest, PublicCatalogController, PublicProductResponse, CatalogResourceNotFoundException, TestController, org.springframework.web.bind.annotation.GetMapping

### Community 72 - "storefront/package.json"
Cohesion: 0.09
Nodes (21): dependencies, react, react-dom, @space-fit/api-client, @space-fit/auth, @space-fit/config, @space-fit/contracts, react (+13 more)

### Community 75 - "AdminUserControllerTest"
Cohesion: 0.42
Nodes (3): AdminUserControllerTest, HandlerMethodArgumentResolver, org.springframework.web.method.support.HandlerMethodArgumentResolver

### Community 76 - "contracts/src/index.ts"
Cohesion: 0.17
Nodes (11): CatalogClient, PublicCategoryResponse, PublicCategoryTreeResponse, PublicImageResponse, PublicProductQuery, PublicProductResponse, PublicVariantResponse, Decimal (+3 more)

### Community 78 - "CustomerQueryAndAdminServiceTest.java"
Cohesion: 0.11
Nodes (10): CustomerAdminResponse, PageResponse, PageResult, CustomerAlreadyExistsException, CustomerAdminView, CustomerSearchCriteria, PageRequest, PageResult (+2 more)

### Community 80 - "org.springframework.stereotype.Repository"
Cohesion: 0.27
Nodes (4): Override, RoleRepositoryAdapter, SpringDataRoleRepository, org.springframework.stereotype.Repository

### Community 81 - "compilerOptions"
Cohesion: 0.11
Nodes (18): compilerOptions, allowImportingTsExtensions, exactOptionalPropertyTypes, isolatedModules, lib, module, moduleResolution, noEmit (+10 more)

### Community 82 - "IdentitySecurityErrorWriter"
Cohesion: 0.12
Nodes (13): Override, Override, IdentityAccessDeniedHandler, Override, IdentityAuthenticationEntryPoint, Override, IdentitySecurityErrorWriter, jakarta.servlet.FilterChain (+5 more)

### Community 83 - "LabelEntity"
Cohesion: 0.12
Nodes (5): CatalogConstraintTranslator, LabelEntity, Override, LabelRepositoryAdapter, SpringDataLabelRepository

### Community 84 - "CustomerRegistrationRequestedHandler.java"
Cohesion: 0.17
Nodes (7): CustomerRegistrationApi, CustomerRegistrationRequestedHandler, Override, CustomerRegisteredPayload, CustomerRegistrationFailedPayload, CustomerRegistrationRequestedPayload, RegistrationMessageTypes

### Community 85 - "OutboxStateService"
Cohesion: 0.21
Nodes (4): OutboxDispatcher, OutboxStateService, MessageTransport, org.springframework.scheduling.annotation.Scheduled

### Community 86 - "AdminCategoryController"
Cohesion: 0.22
Nodes (4): AdminCategoryController, AdminCategoryResponse, CategoryStatusRequest, MoveCategoryRequest

### Community 87 - "CatalogModuleApiTest.java"
Cohesion: 0.16
Nodes (3): ProductView, CatalogProductSnapshot, CatalogVariantSnapshot

### Community 88 - ".response"
Cohesion: 0.25
Nodes (5): ApiErrorResponse, CatalogExceptionHandler, ApiErrorResponse, FieldErrorResponse, FieldErrorResponse

### Community 89 - "IdentityDomainException"
Cohesion: 0.16
Nodes (5): InvalidAuditMetadataException, InactiveRoleException, IdentityDomainException, UserInactiveException, UserLockedException

### Community 90 - "CustomerClient"
Cohesion: 0.24
Nodes (6): CustomerClient, AddressResponse, CreateAddressRequest, CustomerProfileResponse, UpdateAddressRequest, UpdateCustomerProfileRequest

### Community 91 - "config/package.json"
Cohesion: 0.13
Nodes (14): dependencies, vite, @vitejs/plugin-react, exports, ./vite, vite, @vitejs/plugin-react, name (+6 more)

### Community 92 - "jakarta.persistence.Entity"
Cohesion: 0.10
Nodes (6): StockReservationEntity, StockReservationItemEntity, jakarta.persistence.Entity, jakarta.persistence.Table, org.hibernate.annotations.BatchSize, org.hibernate.annotations.Immutable

### Community 93 - "auth/package.json"
Cohesion: 0.14
Nodes (13): dependencies, @space-fit/api-client, @space-fit/contracts, exports, @space-fit/api-client, @space-fit/contracts, name, private (+5 more)

### Community 94 - "AdminUserController.java"
Cohesion: 0.15
Nodes (6): AdminRoleController, AdminUserController, UserAdminResponse, AuthenticatedActorFactory, PageResponse, AuthenticatedIdentity

### Community 95 - "SPACE FIT Frontend Foundation"
Cohesion: 0.14
Nodes (13): Administração, Aplicações, Autenticação, Autoatendimento do cliente, Catálogo público, Comandos, Configuração, Contratos numéricos e temporais (+5 more)

### Community 96 - "CustomerNotFoundException"
Cohesion: 0.17
Nodes (4): CustomerAccessDeniedException, CustomerApplicationException, CustomerNotFoundException, UnauthenticatedCustomerException

### Community 98 - "api-client/package.json"
Cohesion: 0.15
Nodes (12): dependencies, @space-fit/contracts, exports, @space-fit/contracts, name, private, scripts, build (+4 more)

### Community 100 - "StockReservationApplicationService.java"
Cohesion: 0.18
Nodes (9): ReservationCommand, StockItemInput, InsufficientStockException, StockReservationStatus, CONSUMED, RELEASED, RESERVED, Fixtures (+1 more)

### Community 101 - "Order Aggregate"
Cohesion: 0.22
Nodes (11): Notification Implementation Tasks, Notification Consumer Idempotency, Notification Module, PreparedNotification, Prepared WhatsApp Share Link, Order Implementation Tasks, Order Aggregate, Order Item Snapshot (+3 more)

### Community 102 - "MessagingProperties"
Cohesion: 0.10
Nodes (7): Aws, MessagingProperties, Transport, AWS, LOCAL, MessagingPropertiesTest, org.springframework.boot.context.properties.ConfigurationProperties

### Community 103 - "SPACE FIT — Semantic Design System for Stitch"
Cohesion: 0.18
Nodes (10): 1. Product identity, 2. Color tokens, 3. Typography, 4. Shape and elevation, 5. Spacing and layout, 6. Component language, 7. Content language, 8. Accessibility and interaction (+2 more)

### Community 104 - "mvnw"
Cohesion: 0.38
Nodes (8): mvnw script, clean(), die(), exec_maven(), hash_string(), set_java_home(), trim(), verbose()

### Community 105 - "org.springframework.security.access.prepost.PreAuthorize"
Cohesion: 0.11
Nodes (11): AdminImageResponse, AdminProductController, AdminProductResponse, AdminVariantResponse, ProductFeaturedRequest, ProductStatusRequest, ReorderImagesRequest, UpdateImageRequest (+3 more)

### Community 108 - "contracts/package.json"
Cohesion: 0.22
Nodes (8): exports, name, private, scripts, build, typecheck, type, version

### Community 109 - "design-tokens/package.json"
Cohesion: 0.20
Nodes (9): exports, ./admin.css, name, private, scripts, build, typecheck, type (+1 more)

### Community 110 - "ui/package.json"
Cohesion: 0.17
Nodes (11): dependencies, react, exports, react, name, private, scripts, build (+3 more)

### Community 111 - "graphify reference: extra exports and benchmark"
Cohesion: 0.22
Nodes (8): graphify reference: extra exports and benchmark, Step 6b - Wiki (only if --wiki flag), Step 7 - Neo4j export (only if --neo4j or --neo4j-push flag), Step 7a - FalkorDB export (only if --falkordb or --falkordb-push flag), Step 7b - SVG export (only if --svg flag), Step 7c - GraphML export (only if --graphml flag), Step 7d - MCP server (only if --mcp flag), Step 8 - Token reduction benchmark (only if total_words > 5000)

### Community 112 - "StockMovementRepositoryAdapter"
Cohesion: 0.39
Nodes (3): SpringDataStockMovementRepository, Override, StockMovementRepositoryAdapter

### Community 117 - "Postman — Identity e Customer"
Cohesion: 0.29
Nodes (6): Customer — ordem recomendada, Identity — ordem recomendada, Importação, Mensageria AWS, Postman — Identity e Customer, Preparação local

### Community 119 - "VariantView"
Cohesion: 0.15
Nodes (5): PublicImageResponse, PublicVariantResponse, ImageView, VariantView, PublicCatalogControllerTest

### Community 120 - "admin/tsconfig.json"
Cohesion: 0.29
Nodes (6): compilerOptions, jsx, tsBuildInfoFile, extends, include, ../../tsconfig.base.json

### Community 121 - "vite.ts"
Cohesion: 0.43
Nodes (3): DEFAULT_API_BASE_URL, DEFAULT_BACKEND_URL, createSpaceFitViteConfig()

### Community 122 - "storefront/tsconfig.json"
Cohesion: 0.29
Nodes (6): compilerOptions, jsx, tsBuildInfoFile, extends, include, ../../tsconfig.base.json

### Community 123 - "SPACE FIT — Lotes de compartilhamento/exportação do Stitch"
Cohesion: 0.29
Nodes (7): Protocolo de cada lote, SF-EC-01 — E-commerce principal — 16 telas, SF-EC-02 — Cliente e estados — até 16 telas, SF-GT-01 — Gestão principal — 16 telas, SF-GT-02 — Gestão comercial e acesso — 16 telas, SPACE FIT — Lotes de compartilhamento/exportação do Stitch, Uso pelo MCP

### Community 124 - "Google Stitch MCP — configuração para o SPACE FIT"
Cohesion: 0.29
Nodes (6): Ativar no Codex Desktop no Windows, Diagnóstico, Estado atual, Google Stitch MCP — configuração para o SPACE FIT, Primeiro uso no projeto, Remover a chave

### Community 126 - "TestConfiguration"
Cohesion: 0.18
Nodes (7): IdentitySecurityConfiguration, IdentitySecurityProperties, TestConfiguration, org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity, org.springframework.security.config.annotation.web.builders.HttpSecurity, org.springframework.security.web.SecurityFilterChain, org.springframework.web.cors.CorsConfigurationSource

### Community 129 - "Owner Operations Screens"
Cohesion: 0.11
Nodes (21): Transactional Checkout Orchestration, Order State Machine, Payment Implementation Tasks, FakePaymentProvider, Payment Aggregate, Payment Result Events, Payment Module, PaymentProvider Port (+13 more)

### Community 130 - "Space Fit Visual Identity Board"
Cohesion: 0.13
Nodes (22): Black #171717, Brand Applications Across Packaging and Mobile, Moda que move. Confiança que transforma., Space Fit Brand Muses, Brand Pillars: Elegant, Confident, Fitness, Modern, Close, Champagne #D8B98A, Space Fit Color Palette, Cormorant Garamond Display Typeface (+14 more)

### Community 131 - "Space Fit Backend Architecture"
Cohesion: 0.19
Nodes (14): Modular Monolith, Spring Modulith Module Boundaries, Space Fit Backend Architecture, Local Container Topology, Local Transport Profile, Multi-Stage Non-Root Image, Domain Event Catalog, Event Envelope (+6 more)

### Community 132 - "SPACE FIT Frontend Design System"
Cohesion: 0.16
Nodes (17): Boutique Fitness Positioning, SPACE FIT Brand Identity, Musas Space Fit, Space Navy, Cart Implementation Plan, CartCheckoutApi, Cart Domain, Unreserved Cart Items (+9 more)

### Community 133 - "V202609021600__catalog_create_product_catalog.sql"
Cohesion: 0.29
Nodes (10): catalog.enforce_one_primary_product_image, catalog.reject_category_cycle, catalog.category, catalog.enforce_one_primary_product_image(), catalog.product, catalog.product_image, catalog.product_variant, catalog.reject_category_cycle() (+2 more)

### Community 134 - "Space Fit Logo on Navy Background"
Cohesion: 0.33
Nodes (11): Champagne Gold Accents, Dumbbell Fitness Symbol, Feminine Fitness Fashion Positioning, Space Fit Logo on Navy Background, Deep Navy Background, Space Fit Brand, Champagne Sparkle Motifs, Strength Paired with Elegance (+3 more)

### Community 135 - "V202609021610__catalog_create_inventory_and_labels.sql"
Cohesion: 0.29
Nodes (8): catalog.product_variant, catalog.reject_stock_movement_mutation, catalog.label, catalog.stock, catalog.stock_movement, catalog.stock_reservation, catalog.stock_reservation_item, tr_catalog_stock_movement_append_only

### Community 136 - "Space Fit Transparent Logo Asset"
Cohesion: 0.33
Nodes (10): Champagne Sparkle Motifs, Navy Dumbbell Fitness Symbol, Feminine Fitness Fashion Positioning, Flexible Brand Application, Space Fit Navy Serif Wordmark, Space Fit Brand, Strength Paired with Elegance, Moda Fitness Feminina (+2 more)

### Community 137 - "Module Ownership"
Cohesion: 0.33
Nodes (9): Cross-Module UUID References, Database Architecture, Flyway Source of Truth, Schema Per Module, Cart Module, Catalog Module, Customer Module, Module Ownership (+1 more)

### Community 138 - "Security Architecture"
Cohesion: 0.25
Nodes (8): Ownership and IDOR Protection, Role and Permission Authorization, Security Architecture, Server-Side Session Authentication, Customer Implementation Plan, Customer Domain, CustomerQueryApi, CustomerRegistrationApi

### Community 139 - "Identity Module"
Cohesion: 0.29
Nodes (8): Identity Definition of Done, Identity Implementation Tasks, Append-only Audit Log, Eventual Customer Registration Workflow, Identity Module, Role and Permission Model, Server-side Session Security, User Aggregate

### Community 140 - "Google Stitch Storefront Guide"
Cohesion: 0.33
Nodes (8): Accessible E-commerce UI Kit, Stitch Export and Reconciliation Workflow, Responsive Storefront Experience, SPACE FIT Visual Identity, Google Stitch Storefront Guide, Owner-area Accessibility and States, Owner Operational App Shell, Google Stitch Owner-area Prompts

### Community 141 - "V202609021410__identity_create_security_tables.sql"
Cohesion: 0.60
Nodes (5): identity.app_user, identity.permission, identity.role, identity.role_permission, identity.user_role

### Community 142 - "V202609021440__identity_create_audit_log.sql"
Cohesion: 0.33
Nodes (4): identity.audit_log, identity.app_user, tr_identity_audit_log_append_only, identity.reject_audit_log_mutation

### Community 144 - "CustomerEndpointSecurityTest"
Cohesion: 0.19
Nodes (4): CustomerAdminService, CustomerEndpointSecurityTest, CustomerEndpointSecurityTest.TestConfiguration, java.lang.reflect.Method

### Community 147 - "Stock Reservation"
Cohesion: 0.40
Nodes (5): Checkout Orchestration, Inventory Concurrency, Synchronous Checkout Core, Stock Lifecycle Events, Stock Reservation

### Community 148 - "Q: acha que deveria dividir o front end em dois ou so um unificado w"
Cohesion: 0.40
Nodes (4): Answer, Outcome, Q: acha que deveria dividir o front end em dois ou so um unificado w, Source Nodes

### Community 149 - "Q: acha melhor ja começar o front ou terminar o back todo ?"
Cohesion: 0.40
Nodes (4): Answer, Outcome, Q: acha melhor ja começar o front ou terminar o back todo ?, Source Nodes

### Community 150 - "Q: cria o prompt para criação das pastas e configuração sem telas, com conexões do backend e tipos para futura integração Google Stitch"
Cohesion: 0.40
Nodes (4): Answer, Outcome, Q: cria o prompt para criação das pastas e configuração sem telas, com conexões do backend e tipos para futura integração Google Stitch, Source Nodes

### Community 151 - "Q: consegue me dizer que tipo de arquitetura estamos trabalhando, pq sei que n é um mvc"
Cohesion: 0.40
Nodes (4): Answer, Outcome, Q: consegue me dizer que tipo de arquitetura estamos trabalhando, pq sei que n é um mvc, Source Nodes

### Community 155 - "api-client/tsconfig.json"
Cohesion: 0.50
Nodes (3): extends, include, ../../tsconfig.base.json

### Community 156 - "auth/tsconfig.json"
Cohesion: 0.50
Nodes (3): extends, include, ../../tsconfig.base.json

### Community 157 - "config/tsconfig.json"
Cohesion: 0.50
Nodes (3): extends, include, ../../tsconfig.base.json

### Community 158 - "contracts/tsconfig.json"
Cohesion: 0.50
Nodes (3): extends, include, ../../tsconfig.base.json

### Community 159 - "design-tokens/tsconfig.json"
Cohesion: 0.50
Nodes (3): extends, include, ../../tsconfig.base.json

### Community 160 - "ui/tsconfig.json"
Cohesion: 0.33
Nodes (5): compilerOptions, jsx, extends, include, ../../tsconfig.base.json

### Community 161 - "graphify reference: add a URL and watch a folder"
Cohesion: 0.50
Nodes (3): For /graphify add, For --watch, graphify reference: add a URL and watch a folder

### Community 162 - "graphify reference: commit hook and native CLAUDE.md integration"
Cohesion: 0.50
Nodes (3): For git commit hook, For native CLAUDE.md integration, graphify reference: commit hook and native CLAUDE.md integration

### Community 163 - "graphify reference: incremental update and cluster-only"
Cohesion: 0.50
Nodes (3): For --cluster-only, For --update (incremental re-extraction), graphify reference: incremental update and cluster-only

### Community 194 - "org.springframework.context.annotation.Bean"
Cohesion: 0.13
Nodes (6): CustomerInfrastructureConfiguration, TestConfiguration, CustomerInfrastructureConfigurationTest, Dependencies, org.springframework.boot.test.context.TestConfiguration, org.springframework.context.annotation.Bean

### Community 195 - "AppErrorBoundary.tsx"
Cohesion: 0.29
Nodes (3): AppErrorBoundary, Props, State

### Community 197 - "SPACE FIT Admin — reconciliação Stitch/API"
Cohesion: 0.40
Nodes (4): Decisões canônicas, Divergências de contrato, Rotas e referências principais, SPACE FIT Admin — reconciliação Stitch/API

### Community 198 - "Q: fassa o prompt para que crie as telas do admin do modelo que eu tenho do design no stitch projeto 3324361861713833242"
Cohesion: 0.40
Nodes (4): Answer, Outcome, Q: fassa o prompt para que crie as telas do admin do modelo que eu tenho do design no stitch projeto 3324361861713833242, Source Nodes

### Community 203 - "Q: Diagnosticar print do login administrativo mostrando Não foi possível conectar ao servidor"
Cohesion: 0.40
Nodes (4): Answer, Outcome, Q: Diagnosticar print do login administrativo mostrando Não foi possível conectar ao servidor, Source Nodes

## Knowledge Gaps
- **434 isolated node(s):** `com.spacefit:spacefit`, `ENTRY`, `ONLINE_SALE`, `COUNTER_SALE`, `RETURN` (+429 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 805 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **39 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Work-memory lessons

**Preferred sources** — corroborated by past sessions; start here.
- `PublicCatalogController.java` (3× useful, score=2.994172664)
- `SPACE FIT Frontend Design System` (3× useful, score=2.994172664)
- `Stitch Export and Reconciliation Workflow` (2× useful, score=1.997143288)

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AuditAction` connect `AuditAction` to `.toDomain`, `org.junit.jupiter.api.Test`, `org.springframework.web.bind.annotation.RestController`, `RoleCode`, `jakarta.persistence.Entity`?**
  _High betweenness centrality (0.027) - this node is a cross-community bridge._
- **Why does `PermissionCode` connect `PermissionCode` to `.toDomain`, `IdentityTransactionalIntegrationTest`, `User`, `org.junit.jupiter.api.Test`, `AuditAction`, `IdentityApplicationException`, `RoleCode`, `IdentityPrincipal`, `jakarta.persistence.Entity`, `AuthControllerTest.java`, `AdminUserController.java`?**
  _High betweenness centrality (0.025) - this node is a cross-community bridge._
- **Why does `Product` connect `Product` to `.toDomain`, `StockReservation`, `org.springframework.transaction.annotation.Transactional`, `ProductVariant`, `ReliableCatalogEventPublisher.java`, `.save`, `ProductApplicationService`, `Category`, `.searchForSales`, `ProductImage`, `Stock`, `VariantInput`, `ReliableCatalogEventPublisherTest.java`, `DomainValidationException`, `PageRequest`, `.quoteVariants`, `.Fixtures`, `CatalogModuleApiTest.java`, `jakarta.persistence.Entity`, `ProductTest`, `org.springframework.security.access.prepost.PreAuthorize`, `.Product`?**
  _High betweenness centrality (0.021) - this node is a cross-community bridge._
- **What connects `com.spacefit:spacefit`, `ENTRY`, `ONLINE_SALE` to the rest of the system?**
  _434 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `BusinessMessagePublisher` be split into smaller, more focused modules?**
  _Cohesion score 0.1289198606271777 - nodes in this community are weakly interconnected._
- **Should `admin/package.json` be split into smaller, more focused modules?**
  _Cohesion score 0.07142857142857142 - nodes in this community are weakly interconnected._
- **Should `IdentityTransactionalIntegrationTest` be split into smaller, more focused modules?**
  _Cohesion score 0.1066066066066066 - nodes in this community are weakly interconnected._