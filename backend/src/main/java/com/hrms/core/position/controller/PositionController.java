package com.hrms.core.position.controller;

import com.hrms.core.common.Result;
import com.hrms.core.position.entity.Position;
import com.hrms.core.position.service.PositionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/position")
public class PositionController {

    @Autowired
    private PositionService positionService;

    @GetMapping("/list")
    public Result<List<Position>> list() {
        List<Position> list = positionService.list(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Position>()
                .orderByAsc(Position::getId)
        );
        return Result.success(list);
    }

    @PostMapping
    public Result<String> save(@RequestBody Position position) {
        position.setCreateTime(java.time.LocalDateTime.now());
        position.setUpdateTime(java.time.LocalDateTime.now());
        positionService.save(position);
        return Result.success("保存成功");
    }

    @PutMapping
    public Result<String> update(@RequestBody Position position) {
        position.setUpdateTime(java.time.LocalDateTime.now());
        positionService.updateById(position);
        return Result.success("更新成功");
    }

    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        positionService.removeById(id);
        return Result.success("删除成功");
    }
}

