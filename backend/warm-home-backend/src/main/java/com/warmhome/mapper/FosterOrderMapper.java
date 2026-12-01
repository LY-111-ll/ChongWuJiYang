package com.warmhome.mapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warmhome.entity.FosterOrder;
@Mapper public interface FosterOrderMapper extends BaseMapper<FosterOrder> {
	@Select("SELECT COALESCE(MAX((SELECT COUNT(*) FROM foster_order o WHERE o.family_id = #{familyId} AND o.status IN ('PENDING','ACCEPTED','IN_PROGRESS') AND o.start_date <= points.d AND o.end_date > points.d) + 1), 1) "
			+ "FROM (SELECT #{startDate} AS d UNION SELECT start_date AS d FROM foster_order WHERE family_id = #{familyId} AND status IN ('PENDING','ACCEPTED','IN_PROGRESS') AND start_date >= #{startDate} AND start_date < #{endDate}) points")
	int peakOccupancyIncludingRequest(@Param("familyId") Long familyId, @Param("startDate") java.time.LocalDate startDate, @Param("endDate") java.time.LocalDate endDate);
}
