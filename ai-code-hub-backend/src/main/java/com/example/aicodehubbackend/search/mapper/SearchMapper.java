package com.example.aicodehubbackend.search.mapper;

import com.example.aicodehubbackend.asset.model.vo.CodeStructureNodeVO;
import com.example.aicodehubbackend.search.model.vo.SearchAssetRow;
import com.example.aicodehubbackend.search.model.vo.SearchHistoryItemVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SearchMapper {

    List<SearchAssetRow> selectAssetsByIds(@Param("assetIds") List<Long> assetIds);

    List<String> selectTagsByAssetId(@Param("assetId") Long assetId);

    List<CodeStructureNodeVO> selectStructuresByAssetId(@Param("assetId") Long assetId);

    List<String> selectCautionsByAssetId(@Param("assetId") Long assetId);

    int upsertQueryStat(@Param("query") String query, @Param("department") String department);

    int insertSearchHistory(@Param("userId") Long userId, @Param("query") String query);

    int insertSearchClick(@Param("userId") Long userId,
                          @Param("query") String query,
                          @Param("assetId") Long assetId,
                          @Param("rankNo") Integer rankNo);

    List<SearchHistoryItemVO> selectSearchHistory(@Param("userId") Long userId, @Param("limit") Integer limit);
}
