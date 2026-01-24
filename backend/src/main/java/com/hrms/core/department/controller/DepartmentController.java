package com.hrms.core.department.controller;

import com.hrms.core.common.Result;
import com.hrms.core.department.entity.Department;
import com.hrms.core.department.service.DepartmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/department")
public class DepartmentController {

    @Autowired
    private DepartmentService departmentService;

    @GetMapping("/list")
    public Result<List<Department>> list() {
        List<Department> list = departmentService.list(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Department>()
                .orderByAsc(Department::getId)
        );
        return Result.success(list);
    }

    @PostMapping
    public Result<String> save(@RequestBody Department department) {
        department.setCreateTime(java.time.LocalDateTime.now());
        department.setUpdateTime(java.time.LocalDateTime.now());
        departmentService.save(department);
        return Result.success("保存成功");
    }

    @PutMapping
    public Result<String> update(@RequestBody Department department) {
        department.setUpdateTime(java.time.LocalDateTime.now());
        departmentService.updateById(department);
        return Result.success("更新成功");
    }

    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        departmentService.removeById(id);
        return Result.success("删除成功");
    }
}

