# Graph Report - SPACE-FIT  (2026-09-06)

## Corpus Check
- 624 files · ~309,406 words
- Verdict: corpus is large enough that graph structure adds value.

## Summary
- 3969 nodes · 11825 edges · 198 communities (146 shown, 35 thin omitted)
- Extraction: 87% EXTRACTED · 13% INFERRED · 0% AMBIGUOUS · INFERRED: 1585 edges (avg confidence: 0.81)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `d1e359cd`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- org.springframework.transaction.annotation.Transactional
- admin/package.json
- CatalogModuleApi
- UserRepository
- Cart
- com.fasterxml.jackson.annotation.JsonAnySetter
- .toDomain
- StockReservation
- CategoryRepositoryAdapter
- Label
- StockEntity
- ProductVariant
- User
- CustomerEndpointSecurityTest.java
- ReliableCatalogEventPublisher.java
- org.junit.jupiter.api.Test
- IdentityInfrastructureProperties
- ProductRepositoryAdapter
- PermissionCode
- api-client/src/index.ts
- org.springframework.data.jpa.repository.Query
- Customer
- RoleCode
- CustomerSelfService
- ProductApplicationService
- CatalogModuleApi.java
- MessagingConfiguration
- CustomerQueryAndAdminServiceTest.java
- Category
- CatalogEvent
- CatalogQueryService
- EventEnvelope
- CustomerRepository
- .toDomain
- UUID
- front/package.json
- Product
- ProductImage
- Stock
- .addAddress
- MessageHandler
- ProductCreatedPayload
- StockMovement
- CustomerEvent
- DomainValidationException
- CatalogConflictException
- Address
- jakarta.servlet.http.HttpServletRequest
- org.springframework.web.bind.annotation.RestController
- tools.jackson.databind.ObjectMapper
- AuditAction
- CustomerCreatedEvent
- IdentityApplicationException
- org.springframework.stereotype.Component
- PageRequest
- CustomerRegistrationRequestedHandler
- .toDomain
- .context
- IdentityPrincipal
- auth/src/index.ts
- CorrelationIdResolver
- AuthControllerTest.java
- Users
- org.springframework.stereotype.Repository
- CustomerAddressController.java
- What You Must Do When Invoked
- IdentityExceptionHandler.java
- AddressNotFoundException
- CatalogRequestValidationTest.java
- org.springframework.http.ResponseEntity
- AppRouter.tsx
- org.springframework.security.access.prepost.PreAuthorize
- storefront/package.json
- AdminImageResponse
- CatalogCorrelationScope
- AdminUserControllerTest
- contracts/src/index.ts
- CatalogModuleIntegrationTest
- CustomerAdminService
- StockSnapshotProjection
- StockReservedPayload
- compilerOptions
- IdentitySecurityErrorWriter
- LabelEntity
- CustomerRegistrationRequestedHandler.java
- OutboxStateService
- .tree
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
- Aws
- StockItemInput
- Order Aggregate
- MessagingProperties
- SPACE FIT — Semantic Design System for Stitch
- mvnw
- AdminProductController
- CustomerPublicApiContractTest
- StockChangedPayload
- contracts/package.json
- design-tokens/package.json
- ui/package.json
- graphify reference: extra exports and benchmark
- StockMovementRepositoryAdapter
- AuthController
- IdentityEvent
- SpacefitApplication
- EventEnvelopeTest
- Postman — Identity e Customer
- CustomerEventWiringTest
- Q: quais modulos do backend faltam ser feitos ?
- admin/tsconfig.json
- vite.ts
- storefront/tsconfig.json
- SPACE FIT — Lotes de compartilhamento/exportação do Stitch
- Google Stitch MCP — configuração para o SPACE FIT
- Q: dite as tasks de carts
- IdentitySecurityProperties
- org.springframework.context.ApplicationEventPublisher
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
- .encodesWithDelegatingBcryptAtStrengthTwelve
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
- org.springframework.context.annotation.Bean
- AppErrorBoundary.tsx
- SPACE FIT Admin — reconciliação Stitch/API
- Q: fassa o prompt para que crie as telas do admin do modelo que eu tenho do design no stitch projeto 3324361861713833242
- Q: Diagnosticar print do login administrativo mostrando Não foi possível conectar ao servidor
- ProductFormPage

## God Nodes (most connected - your core abstractions)
1. `Product` - 97 edges
2. `User` - 91 edges
3. `PermissionCode` - 86 edges
4. `Stock` - 78 edges
5. `RoleCode` - 77 edges
6. `DomainValidationException` - 72 edges
7. `Address` - 72 edges
8. `Category` - 69 edges
9. `Customer` - 68 edges
10. `StockMovement` - 61 edges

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

## Communities (198 total, 35 thin omitted)

### Community 0 - "org.springframework.transaction.annotation.Transactional"
Cohesion: 0.07
Nodes (33): BooleanSupplier, CatalogEventIdGenerator, FunctionalInterface, ReliableCatalogEventPublisher, CatalogTechnicalContext, Override, PasswordHashingPort, RegisterCustomerAccount (+25 more)

### Community 1 - "admin/package.json"
Cohesion: 0.07
Nodes (27): dependencies, react, react-dom, react-router-dom, @space-fit/api-client, @space-fit/auth, @space-fit/config, @space-fit/contracts (+19 more)

### Community 2 - "CatalogModuleApi"
Cohesion: 0.36
Nodes (4): CatalogModuleApi, Override, CatalogItemRequest, CatalogReservationResult

### Community 3 - "UserRepository"
Cohesion: 0.08
Nodes (16): AuditApplicationService, BootstrapFirstOwner, IdentityAuditApiAdapter, Override, IdentityQueryService, Override, AuditLogRepository, UserRepository (+8 more)

### Community 4 - "Cart"
Cohesion: 0.06
Nodes (14): Cart, CartAlreadyConvertedException, CartItem, CartItemNotFoundException, CartNotActiveException, CartQuantity, CartStatus, ACTIVE (+6 more)

### Community 5 - "com.fasterxml.jackson.annotation.JsonAnySetter"
Cohesion: 0.09
Nodes (12): CreateAddressRequest, UpdateAddressRequest, UpdateCustomerProfileRequest, ReplaceUserRolesRequest, UpdateUserStatusRequest, Override, LoginRequest, Override (+4 more)

### Community 6 - ".toDomain"
Cohesion: 0.06
Nodes (8): CatalogPersistenceMapper, CategoryEntity, ProductEntity, Override, ProductImageEntity, Override, ProductVariantEntity, StockMovementEntity

### Community 7 - "StockReservation"
Cohesion: 0.11
Nodes (5): StockReservationApplicationService, StockReference, StockReservation, StockReservationItem, StockReservationTest

### Community 8 - "CategoryRepositoryAdapter"
Cohesion: 0.24
Nodes (3): CategoryRepositoryAdapter, Override, SpringDataCategoryRepository

### Community 9 - "Label"
Cohesion: 0.08
Nodes (10): LabelPrintDataResponse, LabelApplicationService, LabelPrintData, LabelView, LabelRepository, LabelSequence, Label, LabelCode (+2 more)

### Community 11 - "ProductVariant"
Cohesion: 0.12
Nodes (3): ProductVariant, ProductTest, CatalogPersistenceMapperTest

### Community 12 - "User"
Cohesion: 0.09
Nodes (4): User, IdentityPublicApiTest, UserTest, IdentityTechnicalContextTest

### Community 13 - "CustomerEndpointSecurityTest.java"
Cohesion: 0.14
Nodes (25): CatalogEndpointSecurityTest.TestConfiguration, Status, ALREADY_EXISTS, CREATED, DISABLED, IdentitySecurityConfiguration, CatalogEndpointSecurityTest, TestConfiguration (+17 more)

### Community 14 - "ReliableCatalogEventPublisher.java"
Cohesion: 0.20
Nodes (6): ProductActivatedEvent, ProductActivatedPayload, ProductDeactivatedEvent, ProductDeactivatedPayload, StockReleasedEvent, StockReleasedPayload

### Community 15 - "org.junit.jupiter.api.Test"
Cohesion: 0.05
Nodes (11): ArchitectureVerificationTest, AdminCustomerControllerTest, CustomerResponsePrivacyTest, CustomerValueObjectsTest, CustomerEventContractTest, AuthorizationDomainTest, NormalizedEmailTest, IdentityEventPolicyTest (+3 more)

### Community 16 - "IdentityInfrastructureProperties"
Cohesion: 0.11
Nodes (8): Override, IdentityInfrastructureConfiguration, BootstrapOwner, IdentityInfrastructureProperties, Override, Login, FirstOwnerBootstrapRunnerTest, org.springframework.boot.ApplicationArguments

### Community 18 - "PermissionCode"
Cohesion: 0.04
Nodes (50): PermissionResponse, RoleResponse, ActorAuthorization, RoleView, UserAdminView, RoleQueryService, PageResult, UserManagementService (+42 more)

### Community 19 - "api-client/src/index.ts"
Cohesion: 0.08
Nodes (28): AuthClient, CsrfTokenManager, isApiErrorResponse(), NetworkError, RequestAbortedError, RequestTimeoutError, HttpClient, HttpClientOptions (+20 more)

### Community 20 - "org.springframework.data.jpa.repository.Query"
Cohesion: 0.10
Nodes (15): Override, SpringDataProductRepository, SpringDataStockRepository, SpringDataStockReservationRepository, SpringDataCustomerRepository, SpringDataAuditLogRepository, SpringDataRoleRepository, SpringDataUserRepository (+7 more)

### Community 21 - "Customer"
Cohesion: 0.11
Nodes (7): Customer, Override, PhoneNumber, CustomerRepositoryAdapter, Override, PageResult, CustomerTest

### Community 22 - "RoleCode"
Cohesion: 0.06
Nodes (23): OwnerBootstrapResult, PageRequest, UserSearchCriteria, RoleRepository, Override, Permission, Override, Role (+15 more)

### Community 23 - "CustomerSelfService"
Cohesion: 0.07
Nodes (15): AddressRequestMapper, CustomerActorAuthorization, CustomerSelfService, AddAddressCommand, AddressInput, AddressView, CustomerProfileView, UpdateAddressCommand (+7 more)

### Community 24 - "ProductApplicationService"
Cohesion: 0.07
Nodes (18): CreateProductRequest, CreateVariantRequest, UpdateProductRequest, UpdateVariantRequest, CreateProductCommand, UpdateProductCommand, VariantInput, CatalogEventPublisher (+10 more)

### Community 25 - "CatalogModuleApi.java"
Cohesion: 0.11
Nodes (6): CatalogInventoryMovement, CatalogOrderQuote, CatalogQueryApi, CatalogSalesApi, CatalogSalesItem, CatalogStockSnapshot

### Community 26 - "MessagingConfiguration"
Cohesion: 0.43
Nodes (4): MessagingConfiguration, jakarta.annotation.PostConstruct, org.springframework.boot.context.properties.EnableConfigurationProperties, org.springframework.scheduling.annotation.EnableScheduling

### Community 27 - "CustomerQueryAndAdminServiceTest.java"
Cohesion: 0.07
Nodes (15): AddressSnapshot, PageResponse, PageResult, CustomerAlreadyExistsException, CustomerQueryService, Override, CustomerAdminView, CustomerSearchCriteria (+7 more)

### Community 28 - "Category"
Cohesion: 0.06
Nodes (10): CreateCategoryRequest, UpdateCategoryRequest, PublicCategoryResponse, CategoryApplicationService, CategoryInput, CategoryView, Category, PublicCatalogControllerTest (+2 more)

### Community 30 - "CatalogQueryService"
Cohesion: 0.16
Nodes (5): CatalogQueryService, QuoteView, SalesItemView, CatalogModuleApiTest, SuppressWarnings

### Community 31 - "EventEnvelope"
Cohesion: 0.21
Nodes (7): EventEnvelope, Override, ObjectMapper, TransactionalBusinessMessagePublisherTest, AwsSnsMessageTransportTest, org.mockito.ArgumentCaptor, tools.jackson.databind.JsonNode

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

### Community 36 - "Product"
Cohesion: 0.15
Nodes (3): Product, Override, ReliableCatalogEventPublisherTest

### Community 37 - "ProductImage"
Cohesion: 0.12
Nodes (3): PublicImageResponse, ImageView, ProductImage

### Community 38 - "Stock"
Cohesion: 0.07
Nodes (7): InventoryApplicationService, StockView, Stock, Override, StockRepositoryAdapter, InventoryApplicationServiceTest, StockTest

### Community 40 - "MessageHandler"
Cohesion: 0.10
Nodes (11): InboundMessageProcessor, MessageHandlerInvoker, ProcessedMessageEntity, Override, ProcessedMessageId, ProcessedMessageRepository, Override, LocalMessageTransport (+3 more)

### Community 41 - "ProductCreatedPayload"
Cohesion: 0.29
Nodes (3): ProductCreatedEvent, ProductCreatedPayload, CatalogEventContractTest

### Community 42 - "StockMovement"
Cohesion: 0.09
Nodes (13): StockMovementRequest, MovementView, DomainValidationException, StockMovement, StockMovementType, ADJUSTMENT, COUNTER_SALE, DAMAGE (+5 more)

### Community 44 - "DomainValidationException"
Cohesion: 0.11
Nodes (4): DomainValidationException, MoneyValues, Prices, TextValues

### Community 45 - "CatalogConflictException"
Cohesion: 0.07
Nodes (15): CatalogApplicationException, DuplicateCatalogValueException, CatalogConflictException, CatalogDomainException, CategoryHierarchyException, DuplicateCategoryNameException, ProductVariantConflictException, ReservationConflictException (+7 more)

### Community 46 - "Address"
Cohesion: 0.05
Nodes (36): Address, BrazilianState, AC, AL, AM, AP, BA, CE (+28 more)

### Community 47 - "jakarta.servlet.http.HttpServletRequest"
Cohesion: 0.27
Nodes (7): ApiErrorResponse, CustomerExceptionHandler, ApiErrorResponse, FieldErrorResponse, FieldErrorResponse, jakarta.servlet.http.HttpServletRequest, org.springframework.web.bind.annotation.ExceptionHandler

### Community 48 - "org.springframework.web.bind.annotation.RestController"
Cohesion: 0.17
Nodes (13): AdminCategoryController, AdminImageController, AdminStockController, CategoryStatusRequest, MoveCategoryRequest, UpdateMinimumStockRequest, PublicCatalogController, AdminAuditController (+5 more)

### Community 49 - "tools.jackson.databind.ObjectMapper"
Cohesion: 0.16
Nodes (9): OutboundMessageEntity, OutboundMessageRepository, OutboundMessageStatus, FAILED, PENDING, PUBLISHED, TransactionalBusinessMessagePublisher, org.springframework.data.domain.Pageable (+1 more)

### Community 50 - "AuditAction"
Cohesion: 0.06
Nodes (26): AuditLogResponse, PageResponse, PageResult, AuditLogView, AuditSearchCriteria, PageResult, AuditAction, COUNTER_SALE_COMPLETED (+18 more)

### Community 51 - "CustomerCreatedEvent"
Cohesion: 0.23
Nodes (4): CustomerCreatedEvent, CustomerCreatedPayload, Override, SpringCustomerEventPublisherTest

### Community 52 - "IdentityApplicationException"
Cohesion: 0.07
Nodes (10): ApplicationAccessDeniedException, BootstrapConfigurationException, CustomerRegistrationNotFoundException, EmailAlreadyRegisteredException, IdentityApplicationException, InvalidCredentialsException, InvalidRoleSelectionException, RoleNotFoundException (+2 more)

### Community 53 - "org.springframework.stereotype.Component"
Cohesion: 0.12
Nodes (14): AuthenticationManagerAdapter, Override, IdentityAuthenticationProvider, Override, Override, PasswordHashingAdapter, Override, SpringSecurityCurrentActor (+6 more)

### Community 54 - "PageRequest"
Cohesion: 0.15
Nodes (9): PageResponse, PageResult, MovementSearchCriteria, PageRequest, PageResult, ProductSearchCriteria, PageResult, PageResult (+1 more)

### Community 55 - "CustomerRegistrationRequestedHandler"
Cohesion: 0.31
Nodes (3): CustomerRegistrationApi, CustomerRegistrationRequestedHandler, Override

### Community 56 - ".toDomain"
Cohesion: 0.08
Nodes (6): AddressEntity, AddressRepositoryAdapter, Override, CustomerEntity, SpringDataAddressRepository, org.springframework.data.jpa.repository.Modifying

### Community 57 - ".context"
Cohesion: 0.16
Nodes (7): OwnerBootstrapCommand, Audits, AuditAndRoleApplicationServiceTest, BootstrapFirstOwnerTest, Context, Context, UserManagementServiceTest

### Community 58 - "IdentityPrincipal"
Cohesion: 0.08
Nodes (12): IdentityPrincipal, Override, Override, Override, SpringSessionAdapter, AuthenticationInfrastructureTest, SpringSessionAdapterTest, org.junit.jupiter.api.AfterEach (+4 more)

### Community 59 - "auth/src/index.ts"
Cohesion: 0.21
Nodes (9): App(), AppProviders(), AuthProvider(), AppRouter(), container, hasAnyRole(), hasEveryPermission(), hasPermission() (+1 more)

### Community 60 - "CorrelationIdResolver"
Cohesion: 0.14
Nodes (9): CorrelationIdResolver, CorrelationIdFilter, Override, HttpCorrelationContext, Override, jakarta.servlet.FilterChain, jakarta.servlet.http.HttpServletResponse, org.springframework.core.annotation.Order (+1 more)

### Community 61 - "AuthControllerTest.java"
Cohesion: 0.09
Nodes (12): CustomerRegistrationResponse, CustomerRegistrationView, Override, PasswordInput, RegisterCustomerCommand, CustomerRegistrationStatus, ACTIVE, FAILED (+4 more)

### Community 62 - "Users"
Cohesion: 0.10
Nodes (10): AuthSessionResponse, AuthenticationService, AuthSessionView, LoginCommand, AuthenticationPort, SessionPort, Override, Sessions (+2 more)

### Community 63 - "org.springframework.stereotype.Repository"
Cohesion: 0.16
Nodes (6): Override, PostgresLabelSequence, Override, StockReservationRepositoryAdapter, jakarta.persistence.EntityManager, org.springframework.stereotype.Repository

### Community 64 - "CustomerAddressController.java"
Cohesion: 0.14
Nodes (8): CustomerCorrelationId, AddressResponse, CustomerAddressController, CustomerProfileController, CustomerProfileResponse, CustomerPermissions, org.springframework.web.bind.annotation.DeleteMapping, org.springframework.web.bind.annotation.PutMapping

### Community 65 - "What You Must Do When Invoked"
Cohesion: 0.08
Nodes (24): For /graphify add and --watch, For /graphify query, For the commit hook and native CLAUDE.md integration, For --update and --cluster-only, /graphify, Honesty Rules, Interpreter guard for subcommands, Part A - Structural extraction for code files (+16 more)

### Community 66 - "IdentityExceptionHandler.java"
Cohesion: 0.33
Nodes (11): jakarta.validation.ConstraintViolationException, org.slf4j.Logger, org.springframework.dao.DataIntegrityViolationException, org.springframework.dao.OptimisticLockingFailureException, org.springframework.http.converter.HttpMessageNotReadableException, org.springframework.http.HttpStatus, org.springframework.web.bind.annotation.RestControllerAdvice, org.springframework.web.bind.MethodArgumentNotValidException (+3 more)

### Community 67 - "AddressNotFoundException"
Cohesion: 0.21
Nodes (4): AddressNotFoundException, AddressOwnershipException, InactiveCustomerException, CustomerDomainException

### Community 68 - "CatalogRequestValidationTest.java"
Cohesion: 0.31
Nodes (3): StockAdjustmentRequest, CatalogRequestValidationTest, jakarta.validation.Validator

### Community 69 - "org.springframework.http.ResponseEntity"
Cohesion: 0.25
Nodes (6): ApiErrorResponse, FieldErrorResponse, IdentityExceptionHandler, ApiErrorResponse, FieldErrorResponse, org.springframework.http.ResponseEntity

### Community 70 - "AppRouter.tsx"
Cohesion: 0.10
Nodes (47): AdminLayout(), nav, api, AuthContext, AuthContextValue, useAuth(), RequirePermission(), RequireSession() (+39 more)

### Community 71 - "org.springframework.security.access.prepost.PreAuthorize"
Cohesion: 0.13
Nodes (8): AdminCategoryResponse, AdminLabelController, AdminLabelResponse, AdminStockResponse, LabelStatusRequest, TestController, org.springframework.security.access.prepost.PreAuthorize, org.springframework.web.bind.annotation.GetMapping

### Community 72 - "storefront/package.json"
Cohesion: 0.09
Nodes (21): dependencies, react, react-dom, @space-fit/api-client, @space-fit/auth, @space-fit/config, @space-fit/contracts, react (+13 more)

### Community 73 - "AdminImageResponse"
Cohesion: 0.25
Nodes (3): AdminImageResponse, ReorderImagesRequest, UpdateImageRequest

### Community 74 - "CatalogCorrelationScope"
Cohesion: 0.32
Nodes (3): CatalogCorrelationScope, Override, ThreadLocalCatalogCorrelationScope

### Community 75 - "AdminUserControllerTest"
Cohesion: 0.42
Nodes (3): AdminUserControllerTest, HandlerMethodArgumentResolver, org.springframework.web.method.support.HandlerMethodArgumentResolver

### Community 76 - "contracts/src/index.ts"
Cohesion: 0.17
Nodes (11): CatalogClient, PublicCategoryResponse, PublicCategoryTreeResponse, PublicImageResponse, PublicProductQuery, PublicProductResponse, PublicVariantResponse, Decimal (+3 more)

### Community 77 - "CatalogModuleIntegrationTest"
Cohesion: 0.20
Nodes (4): CatalogInventoryApi, CatalogModuleIntegrationTest, Seed, org.springframework.transaction.PlatformTransactionManager

### Community 78 - "CustomerAdminService"
Cohesion: 0.27
Nodes (3): AdminCustomerController, CustomerAdminResponse, CustomerAdminService

### Community 80 - "StockReservedPayload"
Cohesion: 0.32
Nodes (3): StockReservationItemPayload, StockReservedEvent, StockReservedPayload

### Community 81 - "compilerOptions"
Cohesion: 0.11
Nodes (18): compilerOptions, allowImportingTsExtensions, exactOptionalPropertyTypes, isolatedModules, lib, module, moduleResolution, noEmit (+10 more)

### Community 82 - "IdentitySecurityErrorWriter"
Cohesion: 0.17
Nodes (9): IdentityAccessDeniedHandler, Override, IdentityAuthenticationEntryPoint, Override, IdentitySecurityErrorWriter, org.springframework.security.access.AccessDeniedException, org.springframework.security.core.AuthenticationException, org.springframework.security.web.access.AccessDeniedHandler (+1 more)

### Community 83 - "LabelEntity"
Cohesion: 0.17
Nodes (4): LabelEntity, Override, LabelRepositoryAdapter, SpringDataLabelRepository

### Community 84 - "CustomerRegistrationRequestedHandler.java"
Cohesion: 0.19
Nodes (6): CustomerRegistrationOutcomeHandler, Override, CustomerRegisteredPayload, CustomerRegistrationFailedPayload, CustomerRegistrationRequestedPayload, RegistrationMessageTypes

### Community 85 - "OutboxStateService"
Cohesion: 0.24
Nodes (3): OutboxDispatcher, OutboxStateService, MessageTransport

### Community 86 - ".tree"
Cohesion: 0.25
Nodes (3): AdminCategoryTreeResponse, PublicCategoryTreeResponse, CategoryTreeView

### Community 87 - "CatalogModuleApiTest.java"
Cohesion: 0.10
Nodes (8): PublicProductResponse, PublicVariantResponse, ProductView, ReservationView, VariantView, CatalogProductSnapshot, CatalogQuote, CatalogVariantSnapshot

### Community 88 - ".response"
Cohesion: 0.19
Nodes (6): ApiErrorResponse, CatalogExceptionHandler, ApiErrorResponse, FieldErrorResponse, FieldErrorResponse, CatalogResourceNotFoundException

### Community 89 - "IdentityDomainException"
Cohesion: 0.14
Nodes (6): InvalidAuditMetadataException, InactiveRoleException, IdentityDomainException, LastOwnerException, UserInactiveException, UserLockedException

### Community 90 - "CustomerClient"
Cohesion: 0.24
Nodes (6): CustomerClient, AddressResponse, CreateAddressRequest, CustomerProfileResponse, UpdateAddressRequest, UpdateCustomerProfileRequest

### Community 91 - "config/package.json"
Cohesion: 0.13
Nodes (14): dependencies, vite, @vitejs/plugin-react, exports, ./vite, vite, @vitejs/plugin-react, name (+6 more)

### Community 92 - "jakarta.persistence.Entity"
Cohesion: 0.11
Nodes (6): StockReservationEntity, StockReservationItemEntity, jakarta.persistence.Entity, jakarta.persistence.Table, org.hibernate.annotations.BatchSize, org.hibernate.annotations.Immutable

### Community 93 - "auth/package.json"
Cohesion: 0.14
Nodes (13): dependencies, @space-fit/api-client, @space-fit/contracts, exports, @space-fit/api-client, @space-fit/contracts, name, private (+5 more)

### Community 94 - "AdminUserController.java"
Cohesion: 0.21
Nodes (4): AdminUserController, UserAdminResponse, AuthenticatedActorFactory, AuthenticatedIdentity

### Community 95 - "SPACE FIT Frontend Foundation"
Cohesion: 0.14
Nodes (13): Administração, Aplicações, Autenticação, Autoatendimento do cliente, Catálogo público, Comandos, Configuração, Contratos numéricos e temporais (+5 more)

### Community 96 - "CustomerNotFoundException"
Cohesion: 0.17
Nodes (4): CustomerAccessDeniedException, CustomerApplicationException, CustomerNotFoundException, UnauthenticatedCustomerException

### Community 98 - "api-client/package.json"
Cohesion: 0.15
Nodes (12): dependencies, @space-fit/contracts, exports, @space-fit/contracts, name, private, scripts, build (+4 more)

### Community 100 - "StockItemInput"
Cohesion: 0.18
Nodes (8): ReservationCommand, StockItemInput, InsufficientStockException, StockReservationStatus, CONSUMED, RELEASED, RESERVED, StockReservationApplicationServiceTest

### Community 101 - "Order Aggregate"
Cohesion: 0.22
Nodes (11): Notification Implementation Tasks, Notification Consumer Idempotency, Notification Module, PreparedNotification, Prepared WhatsApp Share Link, Order Implementation Tasks, Order Aggregate, Order Item Snapshot (+3 more)

### Community 102 - "MessagingProperties"
Cohesion: 0.12
Nodes (14): AwsMessagingConfiguration, AwsSqsMessagePoller, AwsSnsMessageTransport, Override, MessagingProperties, Transport, AWS, LOCAL (+6 more)

### Community 103 - "SPACE FIT — Semantic Design System for Stitch"
Cohesion: 0.18
Nodes (10): 1. Product identity, 2. Color tokens, 3. Typography, 4. Shape and elevation, 5. Spacing and layout, 6. Component language, 7. Content language, 8. Accessibility and interaction (+2 more)

### Community 104 - "mvnw"
Cohesion: 0.38
Nodes (8): mvnw script, clean(), die(), exec_maven(), hash_string(), set_java_home(), trim(), verbose()

### Community 105 - "AdminProductController"
Cohesion: 0.11
Nodes (10): AddImageRequest, AdminMovementResponse, AdminProductController, AdminProductResponse, AdminVariantResponse, ProductFeaturedRequest, ProductStatusRequest, VariantStatusRequest (+2 more)

### Community 106 - "CustomerPublicApiContractTest"
Cohesion: 0.38
Nodes (3): CustomerPublicApiContractTest, OrderLikeCheckout, java.lang.reflect.Method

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

### Community 113 - "AuthController"
Cohesion: 0.25
Nodes (4): AuthController, CsrfResponse, AuthControllerTest, org.springframework.security.web.csrf.CsrfToken

### Community 117 - "Postman — Identity e Customer"
Cohesion: 0.29
Nodes (6): Customer — ordem recomendada, Identity — ordem recomendada, Importação, Mensageria AWS, Postman — Identity e Customer, Preparação local

### Community 119 - "Q: quais modulos do backend faltam ser feitos ?"
Cohesion: 0.40
Nodes (4): Answer, Outcome, Q: quais modulos do backend faltam ser feitos ?, Source Nodes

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

### Community 125 - "Q: dite as tasks de carts"
Cohesion: 0.40
Nodes (4): Answer, Outcome, Q: dite as tasks de carts, Source Nodes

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
Cohesion: 0.09
Nodes (9): CatalogInfrastructureConfiguration, CustomerInfrastructureConfiguration, PasswordEncoderConfiguration, CatalogInfrastructureConfigurationTest, CustomerInfrastructureConfigurationTest, Dependencies, org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean, org.springframework.boot.test.context.TestConfiguration (+1 more)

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
- **442 isolated node(s):** `com.spacefit:spacefit`, `ACTIVE`, `CONVERTED`, `ENTRY`, `ONLINE_SALE` (+437 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 829 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **35 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Work-memory lessons

**Preferred sources** — corroborated by past sessions; start here.
- `PublicCatalogController.java` (3× useful, score=2.992392493)
- `SPACE FIT Frontend Design System` (3× useful, score=2.992392493)
- `Stitch Export and Reconciliation Workflow` (2× useful, score=1.995955896)

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `PermissionCode` connect `PermissionCode` to `org.springframework.transaction.annotation.Transactional`, `.toDomain`, `UserRepository`, `User`, `org.junit.jupiter.api.Test`, `IdentityApplicationException`, `RoleCode`, `AdminUserController.java`, `IdentityPrincipal`, `jakarta.persistence.Entity`, `AuthControllerTest.java`, `Users`?**
  _High betweenness centrality (0.032) - this node is a cross-community bridge._
- **Why does `Product` connect `Product` to `ProductImage`, `Stock`, `StockReservation`, `.toDomain`, `Label`, `StockMovement`, `ProductVariant`, `DomainValidationException`, `ReliableCatalogEventPublisher.java`, `jakarta.persistence.Entity`, `ProductRepositoryAdapter`, `PageRequest`, `CatalogModuleApiTest.java`, `ProductApplicationService`, `Category`, `CatalogQueryService`?**
  _High betweenness centrality (0.022) - this node is a cross-community bridge._
- **Why does `Category` connect `Category` to `Product`, `.toDomain`, `StockReservation`, `CategoryRepositoryAdapter`, `ProductVariant`, `DomainValidationException`, `ProductApplicationService`, `jakarta.persistence.Entity`, `org.springframework.stereotype.Repository`?**
  _High betweenness centrality (0.017) - this node is a cross-community bridge._
- **What connects `com.spacefit:spacefit`, `ACTIVE`, `CONVERTED` to the rest of the system?**
  _442 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `org.springframework.transaction.annotation.Transactional` be split into smaller, more focused modules?**
  _Cohesion score 0.07120253164556962 - nodes in this community are weakly interconnected._
- **Should `admin/package.json` be split into smaller, more focused modules?**
  _Cohesion score 0.07142857142857142 - nodes in this community are weakly interconnected._
- **Should `UserRepository` be split into smaller, more focused modules?**
  _Cohesion score 0.0824524312896406 - nodes in this community are weakly interconnected._