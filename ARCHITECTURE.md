# User App Architecture

## Goal

MMBazaarUser uses feature-isolated, multi-module Clean Architecture. Each feature group owns its business rules, data implementation, and presentation. A feature must not import another feature's implementation or internal layer.

## Practical feature boundaries

The app currently exposes these 15 product capabilities. To avoid creating modules that add only boilerplate, closely related capabilities are grouped into 12 independently isolated feature groups:

| Feature group | Capabilities | Boundary |
| --- | --- | --- |
| auth | sign in, sign up, password/session flows | Independent |
| home | storefront landing, banners, home merchandising | Independent |
| catalog | browse, search, category and filter policy | Independent |
| product-details | product detail and variant selection | Independent |
| cart | cart lines and cart calculations | Independent |
| wishlist | saved products | Independent |
| checkout | address/payment selection and order submission | Independent |
| orders | order history, order details and tracking | Combined lifecycle |
| account | profile and saved addresses | Combined account ownership |
| reviews | product reviews and ratings | Independent |
| notifications | in-app and push notification presentation/state | Independent |
| support | customer chat and support conversations | Combined communication lifecycle |

A capability grouped with another is not a separate Gradle feature. It remains a package/screen inside that feature group. If it later needs independent release ownership or a different dependency graph, it can be extracted into its own triplet.

## Target module shape

Each independently isolated feature group follows:

- `<feature>-domain`: pure Kotlin business rules, domain models, repository interfaces and use cases. No Android, UI, HTTP, database or persistence framework dependencies.
- `<feature>-data`: DTOs, mappers, data sources and repository implementations. Depends on its own domain module and shared core infrastructure only.
- `<feature>-ui`: Android UI, ViewModels and UI state. Depends on its own domain module and shared presentation/design infrastructure only.

Target paths:

```text
feature/<name>/
  <name>-domain/
  <name>-data/
  <name>-ui/
```

## Dependency rules

Allowed:
- `app -> feature-*-ui`
- `app -> feature-*-data` (composition root wires implementations to domain interfaces)
- `feature-X-data -> feature-X-domain`
- `feature-X-ui -> feature-X-domain`
- feature modules -> required `core-*` modules
- `core-*` -> lower-level core modules only, with no feature dependencies

Forbidden:
- Any feature module -> another feature's UI, Data or Domain module
- Domain -> Android SDK, Compose/XML, Retrofit/Ktor/OkHttp, Room or DataStore
- UI -> network client, DTO, data source or repository implementation
- Data -> another feature's implementation
- Core -> feature modules or app

## Cross-feature communication

- The app owns top-level navigation and maps public route contracts to destinations.
- Navigation carries stable identifiers such as productId, userId and orderId, not feature implementation objects.
- User actions that cross feature boundaries are exposed through app-wired entry-point contracts or app-level event handling.
- Shared session/auth state is exposed through a narrow core contract. Feature UI does not read raw tokens.
- A feature never reaches into another feature's ViewModel, Fragment, Repository implementation or DataSource.

## Core module scope

- `:core:core-model`: only stable models genuinely shared across multiple feature boundaries.
- `:core:core-common`: result/error abstractions, dispatchers and small cross-feature utilities.
- `:core:core-network`: shared HTTP/Supabase transport configuration, not feature-specific endpoints or repositories.
- `:core:core-datastore`: shared session and preference storage contracts/implementation.
- `:core:core-design`: shared theme, tokens and reusable UI components.

Do not move a class into core merely to make an import compile.

## App module

The app module is the composition root: Application, MainActivity/host, top-level navigation and dependency-injection wiring. Feature-specific screens and business logic must not remain in app after their migration is complete.

## Migration strategy

Migrate incrementally. Preserve the existing Supabase schema, endpoint/query contracts, auth/session behavior, deep links, notifications and UI behavior. Extract one vertical slice at a time, add module-level tests and verify dependency direction before moving to the next slice. Do not delete legacy code until the replacement is wired and validated.
