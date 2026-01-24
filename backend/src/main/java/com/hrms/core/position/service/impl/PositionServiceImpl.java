package com.hrms.core.position.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hrms.core.position.entity.Position;
import com.hrms.core.position.mapper.PositionMapper;
import com.hrms.core.position.service.PositionService;
import org.springframework.stereotype.Service;

@Service
public class PositionServiceImpl extends ServiceImpl<PositionMapper, Position> implements PositionService {
}

