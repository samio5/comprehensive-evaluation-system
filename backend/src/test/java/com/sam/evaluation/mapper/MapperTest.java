package com.sam.evaluation.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sam.evaluation.common.ApplicationStatus;
import com.sam.evaluation.common.Role;
import com.sam.evaluation.entity.AdvisorClass;
import com.sam.evaluation.entity.BonusApplication;
import com.sam.evaluation.entity.SysUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the mappers against the H2 test database to check table and column mapping.
 * Each test is rolled back afterwards.
 */
@SpringBootTest
@Transactional
class MapperTest {

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private BonusApplicationMapper applicationMapper;

    @Autowired
    private AdvisorClassMapper advisorClassMapper;

    @Test
    void findsUserByUsernameWithRole() {
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, "student"));

        assertThat(user.getRole()).isEqualTo(Role.STUDENT);
        assertThat(user.getClassId()).isEqualTo(1L);
        assertThat(user.getRealName()).isEqualTo("Zhang Wei");
    }

    @Test
    void readsApplicationStatusEnum() {
        BonusApplication application = applicationMapper.selectById(1L);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.PENDING_REP);
        assertThat(application.getClaimedPoints()).isEqualByComparingTo("3.00");
    }

    @Test
    void staleVersionUpdateIsRejected() {
        BonusApplication current = applicationMapper.selectById(1L);
        Integer versionReadByBothReviewers = current.getVersion();

        // Reviewer A saves first: the version matches, so one row changes and the version goes up.
        current.setStatus(ApplicationStatus.PENDING_ADVISOR);
        assertThat(applicationMapper.updateById(current)).isEqualTo(1);

        // Reviewer B still holds the old version, so the update must change nothing.
        BonusApplication stale = new BonusApplication();
        stale.setId(1L);
        stale.setStatus(ApplicationStatus.RETURNED);
        stale.setVersion(versionReadByBothReviewers);
        assertThat(applicationMapper.updateById(stale)).isEqualTo(0);
    }

    @Test
    void advisorClassListsAssignedClasses() {
        List<Long> classIds = advisorClassMapper.selectList(
                        new LambdaQueryWrapper<AdvisorClass>().eq(AdvisorClass::getAdvisorId, 2L))
                .stream().map(AdvisorClass::getClassId).sorted().toList();

        assertThat(classIds).containsExactly(1L, 2L);
    }
}
