# Analytics and Bottlenecks Modules

## Purpose

Provide executive summaries, legal entity metrics, brand metrics, kitchen metrics, KPI snapshots, and bottleneck detection.

## Main Entities

- MetricDefinition
- KpiSnapshot
- DailyBrandMetric
- DailyKitchenMetric
- BottleneckEvent

## Access Policy

CEO can read consolidated analytics. Managers can read analytics only within their assigned scopes.

## Rules

Analytics must not bypass source-of-truth modules for authoritative calculations.
