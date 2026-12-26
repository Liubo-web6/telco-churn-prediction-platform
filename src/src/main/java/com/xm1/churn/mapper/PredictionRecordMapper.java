package com.xm1.churn.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xm1.churn.dto.LatestAggRow;
import com.xm1.churn.dto.RiskLevelCount;
import com.xm1.churn.dto.TrendRow;
import com.xm1.churn.entity.PredictionRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 预测记录 Mapper。
 */
@Mapper
public interface PredictionRecordMapper extends BaseMapper<PredictionRecord> {

    /**
     * 看板风险等级分布：每个客户只取最新一条预测记录（id 最大），再按风险等级计数。
     * 这样重复预测同一客户不会重复计数，全量批量预测后结果正好是 449 / 290 / 670。
     */
    @Select("""
            SELECT p.risk_level AS risk_level, COUNT(*) AS cnt
            FROM prediction_record p
            WHERE p.id = (SELECT MAX(q.id) FROM prediction_record q WHERE q.customerID = p.customerID)
            GROUP BY p.risk_level
            """)
    List<RiskLevelCount> countLatestByRiskLevel();

    /** 看板汇总：每个客户最新一条预测记录的总人数、预测流失人数、平均流失概率。 */
    @Select("""
            SELECT COUNT(*) AS cnt,
                   COALESCE(SUM(p.predicted_churn), 0) AS churn,
                   COALESCE(AVG(p.churn_probability), 0) AS avg_prob
            FROM prediction_record p
            WHERE p.id = (SELECT MAX(q.id) FROM prediction_record q WHERE q.customerID = p.customerID)
            """)
    LatestAggRow aggregateLatest();

    /** 看板趋势：按天统计预测次数。 */
    @Select("""
            SELECT DATE_FORMAT(created_at, '%Y-%m-%d') AS day, COUNT(*) AS cnt
            FROM prediction_record
            GROUP BY DATE_FORMAT(created_at, '%Y-%m-%d')
            ORDER BY day
            """)
    List<TrendRow> countByDay();

    /**
     * 风险名单分页：每个客户只取最新一条预测记录（id 最大），按流失概率倒序；
     * 可按风险等级精确筛选、客户编号模糊搜索。分页插件会自动生成 count 与 LIMIT。
     */
    @Select("""
            <script>
            SELECT p.* FROM prediction_record p
            WHERE p.id = (SELECT MAX(q.id) FROM prediction_record q WHERE q.customerID = p.customerID)
            <if test="riskLevel != null and riskLevel != ''"> AND p.risk_level = #{riskLevel}</if>
            <if test="keyword != null and keyword != ''"> AND p.customerID LIKE CONCAT('%', #{keyword}, '%')</if>
            ORDER BY p.churn_probability DESC, p.customerID ASC
            </script>
            """)
    IPage<PredictionRecord> pageLatest(Page<PredictionRecord> page,
                                       @Param("riskLevel") String riskLevel,
                                       @Param("keyword") String keyword);
}
