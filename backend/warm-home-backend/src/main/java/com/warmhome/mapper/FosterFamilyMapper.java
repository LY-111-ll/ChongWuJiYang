package com.warmhome.mapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warmhome.entity.FosterFamily;
@Mapper public interface FosterFamilyMapper extends BaseMapper<FosterFamily> {
	@Select("SELECT * FROM foster_family WHERE id = #{id} FOR UPDATE")
	FosterFamily selectByIdForUpdate(@Param("id") Long id);
}
