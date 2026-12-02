package com.warmhome.mapper;

import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warmhome.entity.TeamMember;

@Mapper
public interface TeamMemberMapper extends BaseMapper<TeamMember> {
}
