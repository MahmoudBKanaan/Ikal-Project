package com.ikal.ops.platformorder.service;
import com.ikal.ops.platformorder.dto.ExternalOrderCommand;
import com.ikal.ops.platformorder.dto.ExternalOrderProcessingResult;
public interface ExternalOrderProcessingService { ExternalOrderProcessingResult process(ExternalOrderCommand command); }
