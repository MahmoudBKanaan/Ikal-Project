package com.ikal.ops.common.dto;

import java.util.UUID;

public record RelatedOrganizationRef(UUID id, String nameEn, String nameAr, String status, String code) {}
