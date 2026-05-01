package com.example.aicodehubbackend.dashboard.mapper;

import com.example.aicodehubbackend.dashboard.model.vo.DashboardHotAssetVO;
import com.example.aicodehubbackend.dashboard.model.vo.DashboardTrendPointVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DashboardMapper {

    Long countOnlineAssets();

    Long sumReuseCount();

    Long sumLikeCount();

    List<DashboardTrendPointVO> selectUploadTrend(@Param("days") Integer days);

    List<DashboardTrendPointVO> selectReuseTrend(@Param("days") Integer days);

    List<DashboardHotAssetVO> selectHotAssets(@Param("limit") Integer limit);

    List<String> selectHotQueries(@Param("limit") Integer limit);
}
