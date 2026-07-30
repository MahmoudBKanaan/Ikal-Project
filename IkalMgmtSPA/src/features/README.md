# Features

Each approved IFM capability owns a directory under `src/features/<feature-name>`.
Feature names use lowercase kebab-case. A feature may import shared modules but cannot
import from `src/app`. Cross-feature dependencies require an explicit shared contract or
an approved architecture decision.

Every feature keeps implementation in `internal/` and exposes reviewed stable exports
from `index.ts`. Cross-feature imports may target only that public index. README-only
domain folders are ownership reservations, not functional routes or activated
capabilities.
