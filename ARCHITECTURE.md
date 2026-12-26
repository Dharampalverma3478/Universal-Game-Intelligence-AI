# Architecture

## Layers
- `app`: Android entry point, navigation and composition root.
- `core/domain`: future pure Kotlin entities, use cases and repository contracts.
- `core/data`: repository implementations and data mapping.
- `core/database`: Room schema, DAOs and migrations.
- `core/vision`: frame normalization, OCR abstraction and detection contracts.
- `core/statistics`: deterministic descriptive statistics.
- `core/simulation`: chronological offline replay and validation.
- `feature/*`: independent UI feature modules.
- `integrations/*`: optional external provider adapters.

## Dependency direction
Presentation -> Domain -> Repository interfaces. Data implementations depend on Domain contracts. Feature modules must not access Room DAOs directly.

## Shared intelligence
A game classifier routes observations to a registered game adapter. Crash and Spin adapters implement a common contract but own their parsing and validation rules. Unknown or low-confidence observations remain unverified and can be corrected manually.

## Design constraints
No fixed screen coordinates as the only recognition mechanism. Preserve raw observation provenance. Keep capture, OCR and statistical calculations independently testable.
