package com.sam.evaluation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sam.evaluation.common.BusinessException;
import com.sam.evaluation.dto.MajorRequest;
import com.sam.evaluation.entity.Clazz;
import com.sam.evaluation.entity.Major;
import com.sam.evaluation.mapper.ClazzMapper;
import com.sam.evaluation.mapper.MajorMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Creating, renaming, listing and deleting majors (admin only).
 */
@Service
public class MajorService {

    private final MajorMapper majorMapper;
    private final ClazzMapper clazzMapper;

    public MajorService(MajorMapper majorMapper, ClazzMapper clazzMapper) {
        this.majorMapper = majorMapper;
        this.clazzMapper = clazzMapper;
    }

    public List<Major> list() {
        return majorMapper.selectList(new LambdaQueryWrapper<Major>().orderByAsc(Major::getId));
    }

    public Major create(MajorRequest request) {
        String name = request.name().trim();
        checkNameFree(name, null);
        Major major = new Major();
        major.setName(name);
        majorMapper.insert(major);
        return majorMapper.selectById(major.getId());
    }

    public Major update(Long id, MajorRequest request) {
        Major major = getOrThrow(id);
        String name = request.name().trim();
        checkNameFree(name, id);
        major.setName(name);
        majorMapper.updateById(major);
        return major;
    }

    /**
     * Deletes a major that has no classes.
     *
     * @throws BusinessException 409 if classes still belong to the major
     */
    public void delete(Long id) {
        getOrThrow(id);
        Long classCount = clazzMapper.selectCount(new LambdaQueryWrapper<Clazz>().eq(Clazz::getMajorId, id));
        if (classCount > 0) {
            throw BusinessException.conflict("This major still has " + classCount + " classes");
        }
        majorMapper.deleteById(id);
    }

    /** Returns the major or throws 404. */
    public Major getOrThrow(Long id) {
        Major major = majorMapper.selectById(id);
        if (major == null) {
            throw BusinessException.notFound("Major not found");
        }
        return major;
    }

    /** Throws 409 if another major (not {@code ownId}) already uses the name. */
    private void checkNameFree(String name, Long ownId) {
        Long count = majorMapper.selectCount(new LambdaQueryWrapper<Major>()
                .eq(Major::getName, name)
                .ne(ownId != null, Major::getId, ownId));
        if (count > 0) {
            throw BusinessException.conflict("A major with this name already exists");
        }
    }
}
