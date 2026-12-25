package com.example.kb.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.kb.common.exception.BusinessException;
import com.example.kb.entity.Department;
import com.example.kb.entity.User;
import com.example.kb.mapper.DepartmentMapper;
import com.example.kb.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DepartmentService {

    private final DepartmentMapper departmentMapper;
    private final UserMapper userMapper;

    /** 列出所有部门（普通用户拉下来选也要用这个，所以不走 admin 路径） */
    public List<Department> listAll() {
        return departmentMapper.selectList(new LambdaQueryWrapper<Department>()
                .orderByAsc(Department::getId));
    }

    public Department create(String name, String code) {
        if (name == null || name.isBlank()) {
            throw new BusinessException(400, "部门名不能为空");
        }
        Department d = new Department();
        d.setName(name);
        d.setCode(code);
        departmentMapper.insert(d);
        return d;
    }

    public void update(Long id, String name, String code) {
        Department d = departmentMapper.selectById(id);
        if (d == null) throw new BusinessException(404, "部门不存在");
        if (name != null && !name.isBlank()) d.setName(name);
        if (code != null) d.setCode(code);
        departmentMapper.updateById(d);
    }

    public void delete(Long id) {
        // 有用户挂在这个部门上时不允许删
        Long userCount = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getDeptId, id));
        if (userCount != null && userCount > 0) {
            throw new BusinessException(400, "该部门下还有用户，无法删除");
        }
        departmentMapper.deleteById(id);
    }

    /** 给用户调整部门 */
    public void assignUserDept(Long userId, Long deptId) {
        User u = userMapper.selectById(userId);
        if (u == null) throw new BusinessException(404, "用户不存在");
        if (deptId != null && departmentMapper.selectById(deptId) == null) {
            throw new BusinessException(404, "部门不存在");
        }
        u.setDeptId(deptId);
        userMapper.updateById(u);
    }

    /** 按 deptId 批量翻译成部门名（缓存友好，调用方按需用） */
    public String getNameById(Long deptId) {
        if (deptId == null) return null;
        Department d = departmentMapper.selectById(deptId);
        return d == null ? null : d.getName();
    }
}
