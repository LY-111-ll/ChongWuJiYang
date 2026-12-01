package com.warmhome.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warmhome.entity.Pet;

@Mapper
public interface PetMapper extends BaseMapper<Pet> {
}
