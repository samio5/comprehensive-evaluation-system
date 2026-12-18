package com.sam.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sam.evaluation.common.BusinessException;
import com.sam.evaluation.dto.CatalogView;
import com.sam.evaluation.dto.CategoryRequest;
import com.sam.evaluation.dto.RuleRequest;
import com.sam.evaluation.entity.BonusApplication;
import com.sam.evaluation.entity.DeductionRecord;
import com.sam.evaluation.entity.EvalCategory;
import com.sam.evaluation.entity.ScoreRule;
import com.sam.evaluation.mapper.BonusApplicationMapper;
import com.sam.evaluation.mapper.DeductionRecordMapper;
import com.sam.evaluation.mapper.EvalCategoryMapper;
import com.sam.evaluation.mapper.ScoreRuleMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Managing evaluation categories and their scoring rules. Records that are already used are
 * disabled instead of deleted, so old applications keep their meaning.
 */
@Service
public class CategoryService {

    private final EvalCategoryMapper categoryMapper;
    private final ScoreRuleMapper ruleMapper;
    private final BonusApplicationMapper applicationMapper;
    private final DeductionRecordMapper deductionMapper;
    private final PeriodService periodService;

    public CategoryService(EvalCategoryMapper categoryMapper, ScoreRuleMapper ruleMapper,
                           BonusApplicationMapper applicationMapper, DeductionRecordMapper deductionMapper,
                           PeriodService periodService) {
        this.categoryMapper = categoryMapper;
        this.ruleMapper = ruleMapper;
        this.applicationMapper = applicationMapper;
        this.deductionMapper = deductionMapper;
        this.periodService = periodService;
    }

    public List<EvalCategory> listCategories() {
        return categoryMapper.selectList(new LambdaQueryWrapper<EvalCategory>()
                .orderByAsc(EvalCategory::getSortOrder).orderByAsc(EvalCategory::getId));
    }

    public EvalCategory createCategory(CategoryRequest request) {
        EvalCategory category = new EvalCategory();
        applyCategory(category, request, null);
        categoryMapper.insert(category);
        return categoryMapper.selectById(category.getId());
    }

    public EvalCategory updateCategory(Long id, CategoryRequest request) {
        EvalCategory category = getCategoryOrThrow(id);
        applyCategory(category, request, id);
        categoryMapper.updateById(category);
        return category;
    }

    /**
     * Deletes an unused category.
     *
     * @throws BusinessException 409 if rules, applications or deductions refer to it
     */
    public void deleteCategory(Long id) {
        getCategoryOrThrow(id);
        long used = ruleMapper.selectCount(new LambdaQueryWrapper<ScoreRule>().eq(ScoreRule::getCategoryId, id))
                + applicationMapper.selectCount(new LambdaQueryWrapper<BonusApplication>().eq(BonusApplication::getCategoryId, id))
                + deductionMapper.selectCount(new LambdaQueryWrapper<DeductionRecord>().eq(DeductionRecord::getCategoryId, id));
        if (used > 0) {
            throw BusinessException.conflict("This category has rules or records; disable it instead");
        }
        categoryMapper.deleteById(id);
    }

    public List<ScoreRule> listRules(Long categoryId) {
        return ruleMapper.selectList(new LambdaQueryWrapper<ScoreRule>()
                .eq(categoryId != null, ScoreRule::getCategoryId, categoryId)
                .orderByAsc(ScoreRule::getCategoryId).orderByDesc(ScoreRule::getDefaultPoints));
    }

    public ScoreRule createRule(RuleRequest request) {
        ScoreRule rule = new ScoreRule();
        applyRule(rule, request, null);
        ruleMapper.insert(rule);
        return ruleMapper.selectById(rule.getId());
    }

    public ScoreRule updateRule(Long id, RuleRequest request) {
        ScoreRule rule = getRuleOrThrow(id);
        applyRule(rule, request, id);
        ruleMapper.updateById(rule);
        return rule;
    }

    /**
     * Deletes an unused rule.
     *
     * @throws BusinessException 409 if applications refer to it
     */
    public void deleteRule(Long id) {
        getRuleOrThrow(id);
        Long used = applicationMapper.selectCount(new LambdaQueryWrapper<BonusApplication>().eq(BonusApplication::getRuleId, id));
        if (used > 0) {
            throw BusinessException.conflict("This rule is used by applications; disable it instead");
        }
        ruleMapper.deleteById(id);
    }

    /** Active period, all periods and enabled categories with their enabled rules. */
    public CatalogView catalog() {
        List<ScoreRule> rules = ruleMapper.selectList(new LambdaQueryWrapper<ScoreRule>()
                .eq(ScoreRule::getEnabled, 1).orderByDesc(ScoreRule::getDefaultPoints));
        Map<Long, List<ScoreRule>> rulesByCategory = rules.stream().collect(Collectors.groupingBy(ScoreRule::getCategoryId));
        List<CatalogView.Category> categories = listCategories().stream()
                .filter(c -> c.getEnabled() == 1)
                .map(c -> new CatalogView.Category(c.getId(), c.getName(), c.getType().name(), c.getMaxPoints(),
                        rulesByCategory.getOrDefault(c.getId(), List.of())))
                .toList();
        return new CatalogView(periodService.findActive(), periodService.list(), categories);
    }

    public EvalCategory getCategoryOrThrow(Long id) {
        EvalCategory category = categoryMapper.selectById(id);
        if (category == null) {
            throw BusinessException.notFound("Category not found");
        }
        return category;
    }

    public ScoreRule getRuleOrThrow(Long id) {
        ScoreRule rule = ruleMapper.selectById(id);
        if (rule == null) {
            throw BusinessException.notFound("Rule not found");
        }
        return rule;
    }

    private void applyCategory(EvalCategory category, CategoryRequest request, Long ownId) {
        String name = request.name().trim();
        Long count = categoryMapper.selectCount(new LambdaQueryWrapper<EvalCategory>()
                .eq(EvalCategory::getName, name).ne(ownId != null, EvalCategory::getId, ownId));
        if (count > 0) {
            throw BusinessException.conflict("A category with this name already exists");
        }
        category.setName(name);
        category.setType(request.type());
        category.setWeight(request.weight());
        category.setMaxPoints(request.maxPoints());
        category.setSortOrder(request.sortOrder());
        category.setEnabled(request.enabled());
    }

    private void applyRule(ScoreRule rule, RuleRequest request, Long ownId) {
        EvalCategory category = categoryMapper.selectById(request.categoryId());
        if (category == null) {
            throw BusinessException.badRequest("Category does not exist");
        }
        if (request.defaultPoints().compareTo(category.getMaxPoints()) > 0) {
            throw BusinessException.badRequest("Default points exceed the category maximum of "
                    + category.getMaxPoints().stripTrailingZeros().toPlainString());
        }
        String name = request.name().trim();
        Long count = ruleMapper.selectCount(new LambdaQueryWrapper<ScoreRule>()
                .eq(ScoreRule::getCategoryId, request.categoryId()).eq(ScoreRule::getName, name)
                .ne(ownId != null, ScoreRule::getId, ownId));
        if (count > 0) {
            throw BusinessException.conflict("This category already has a rule with this name");
        }
        rule.setCategoryId(request.categoryId());
        rule.setName(name);
        rule.setDefaultPoints(request.defaultPoints());
        rule.setEnabled(request.enabled());
    }
}
