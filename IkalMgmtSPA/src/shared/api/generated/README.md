# Generated API boundary

This directory is reserved exclusively for reproducible OpenAPI-generated artifacts.
Files here must not be handwritten or edited. Generation remains blocked until
P0D-017 freezes the first IFM OpenAPI baseline.

Generated transport types and clients must preserve backend wire names and envelopes.
UI code does not import this directory directly; handwritten adapters expose domain
models through `../adapters`.
