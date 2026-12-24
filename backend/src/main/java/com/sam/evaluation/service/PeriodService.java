package com.sam.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.sam.evaluation.common.BusinessException;
import com.sam.evaluation.dto.PeriodRequest;
import com.sam.evaluation.entity.BaseScore;
import com.sam.evaluation.entity.BonusApplication;
import com.sam.evaluation.entity.DeductionRecord;
import com.sam.evaluation.entity.EvalPeriod;
import com.sam.evaluation.entity.ScoreSummary;
import com.sam.evaluation.mapper.BaseScoreMapper;
import com.sam.evaluation.mapper.BonusApplicationMapper;
import com.sam.evaluation.mapper.DeductionRecordMapper;
import com.sam.evaluation.mapper.EvalPeriodMapper;
import com.sam.evaluation.mapper.ScoreSummaryMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Managing evaluation periods. Exactly one period is active; new applications go into it.
 */
@Service
public class PeriodService {

    private final EvalPeriodMapper periodMapper;
    private final BonusApplicationMapper applicationMapper;
    private final BaseScoreMapper baseScoreMapper;
    private final DeductionRecordMapper deductionMapper;
    private final ScoreSummaryMapper summaryMapper;

    public PeriodService(EvalPeriodMapper periodMapper, BonusApplicationMapper applicationMapper,
                         BaseScoreMapper baseScoreMapper, DeductionRecordMapper deductionMapper,
                         ScoreSummaryMapper summaryMapper) {
        this.periodMapper = periodMapper;
        this.applicationMapper = applicationMapper;
        this.baseScoreMapper = baseScoreMapper;
        this.deductionMapper = deductionMapper;
        this.summaryMapper = summaryMapper;
    }

    /** All periods, newest start date first. */
    public List<EvalPeriod> list() {
        return periodMapper.selectList(new LambdaQueryWrapper<EvalPeriod>().orderByDesc(EvalPeriod::getStartDate));
    }

    /** The active period, or null if none is active. */
    public EvalPeriod findActive() {
        return periodMapper.selectOne(new LambdaQueryWrapper<EvalPeriod>().eq(EvalPeriod::getIsActive, 1).last("LIMIT 1"));
    }

    /**
     * Returns the active period.
     *
     * @throws BusinessException 409 if the admin has not activated a period
     */
    public EvalPeriod getActiveOrThrow() {
        EvalPeriod active = findActive();
        if (active == null) {
            throw BusinessException.conflict("No active evaluation period");
        }
        return active;
    }

    public EvalPeriod create(PeriodRequest request) {
        EvalPeriod period = new EvalPeriod();
        apply(period, request, null);
        period.setIsActive(0);
        periodMapper.insert(period);
        return periodMapper.selectById(period.getId());
    }

    public EvalPeriod update(Long id, PeriodRequest request) {
        EvalPeriod period = getOrThrow(id);
        apply(period, request, id);
        periodMapper.updateById(period);
        return period;
    }

    /** Makes this period the only active one. */
    @Transactional
    public EvalPeriod activate(Long id) {
        EvalPeriod period = getOrThrow(id);
        periodMapper.update(null, new LambdaUpdateWrapper<EvalPeriod>()
                .set(EvalPeriod::getIsActive, 0).eq(EvalPeriod::getIsActive, 1));
        period.setIsActive(1);
        periodMapper.updateById(period);
        return period;
    }

    /**
     * Deletes a period that holds no data yet.
     *
     * @throws BusinessException 409 if applications, base scores or deductions use it
     */
    @Transactional
    public void delete(Long id) {
        if (periodMapper.lockById(id) == null) {
            throw BusinessException.notFound("Period not found");
        }
        long used = applicationMapper.selectCount(new LambdaQueryWrapper<BonusApplication>().eq(BonusApplication::getPeriodId, id))
                + baseScoreMapper.selectCount(new LambdaQueryWrapper<BaseScore>().eq(BaseScore::getPeriodId, id))
                + deductionMapper.selectCount(new LambdaQueryWrapper<DeductionRecord>().eq(DeductionRecord::getPeriodId, id));
        if (used > 0) {
            throw BusinessException.conflict("This period is in use and cannot be deleted");
        }
        summaryMapper.delete(new LambdaQueryWrapper<ScoreSummary>().eq(ScoreSummary::getPeriodId, id));
        periodMapper.deleteById(id);
    }

    public EvalPeriod getOrThrow(Long id) {
        EvalPeriod period = periodMapper.selectById(id);
        if (period == null) {
            throw BusinessException.notFound("Period not found");
        }
        return period;
    }

    private void apply(EvalPeriod period, PeriodRequest request, Long ownId) {
        if (request.endDate().isBefore(request.startDate())) {
            throw BusinessException.badRequest("The end date must not be before the start date");
        }
        String name = request.name().trim();
        Long count = periodMapper.selectCount(new LambdaQueryWrapper<EvalPeriod>()
                .eq(EvalPeriod::getName, name).ne(ownId != null, EvalPeriod::getId, ownId));
        if (count > 0) {
            throw BusinessException.conflict("A period with this name already exists");
        }
        period.setName(name);
        period.setStartDate(request.startDate());
        period.setEndDate(request.endDate());
        period.setScoreMode(request.scoreMode());
    }
}
