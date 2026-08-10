# Contrast Review

Review date: 2026-08-02  
Scope: Ikal Heritage Premium light theme, I-003–I-022  
Method: WCAG relative-luminance formula; normal-text target 4.5:1; state-indicator target 3:1.

| Foreground / background                           |   Ratio | Result        |
| ------------------------------------------------- | ------: | ------------- |
| on-primary / primary                              |  7.75:1 | Pass AA       |
| on-primary-container / primary-container          | 13.24:1 | Pass AA       |
| on-secondary / secondary                          |  6.41:1 | Pass AA       |
| on-secondary-container / secondary-container      | 13.33:1 | Pass AA       |
| on-tertiary / tertiary                            |  6.54:1 | Pass AA       |
| on-tertiary-container / tertiary-container        | 13.04:1 | Pass AA       |
| on-surface / surface                              | 15.80:1 | Pass AA       |
| on-surface-variant / surface-container            |  7.96:1 | Pass AA       |
| inverse-on-surface / inverse-surface              | 11.65:1 | Pass AA       |
| on-success / success                              |  7.31:1 | Pass AA       |
| on-success-container / success-container          | 13.24:1 | Pass AA       |
| on-information / information                      |  7.57:1 | Pass AA       |
| on-information-container / information-container  | 13.19:1 | Pass AA       |
| on-warning / warning                              |  7.57:1 | Pass AA       |
| on-warning-container / warning-container          | 13.35:1 | Pass AA       |
| on-error / error                                  |  6.46:1 | Pass AA       |
| on-error-container / error-container              | 13.26:1 | Pass AA       |
| primary focus ring / surface                      |  7.46:1 | Pass non-text |
| error indicator / surface-container-highest field |  5.05:1 | Pass non-text |

All defined text pairs pass without relying on the large-text exception. The automated design-token
suite recalculates all 19 reviewed pairs on every unit-test run. Focus and error indicators also exceed
the 3:1 non-text threshold. Visual review remains required when media, gradients, or new token pairs
are introduced.

### W-012 heritage source pairs (also unit-tested)

| Foreground / background | Intent |
|---|---|
| charcoal / ivory | Body text on heritage ivory |
| charcoal / sand | Text on sand supporting surfaces |
| on-primary / primary | Olive-family strong actions |
| on-secondary / secondary | Gold-family strong actions |
| on-surface / surface | Default surface text |

Command: `npm run unit -- --run scripts/design-system/design-tokens`
