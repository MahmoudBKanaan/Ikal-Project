package com.ikal.ops.file.mapper;

import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.dto.FileAssetResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface FileAssetMapper {
    FileAssetResponse toResponse(FileAsset fileAsset);

    List<FileAssetResponse> toResponses(List<FileAsset> fileAssets);
}
