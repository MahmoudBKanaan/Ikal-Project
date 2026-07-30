package com.ikal.ops.brand.domain;

/**
 * Data-driven commercial positioning for a brand. This classifies a database Brand record; it
 * must never contain portfolio brand names or drive hard-coded brand behavior.
 */
public enum BrandPositioning {
    CORE,
    VALUE,
    PREMIUM
}
