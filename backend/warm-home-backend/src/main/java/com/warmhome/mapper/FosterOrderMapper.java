package com.warmhome.mapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;
import java.time.LocalDate;
import java.util.List;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.warmhome.entity.FosterOrder;
@Mapper public interface FosterOrderMapper extends BaseMapper<FosterOrder> {
	@Select("SELECT * FROM foster_order WHERE family_id = #{familyId} AND status IN ('PENDING','ACCEPTED','IN_PROGRESS') AND start_date < #{endDate} AND end_date > #{startDate} FOR UPDATE")
	List<FosterOrder> selectOverlappingForUpdate(@Param("familyId") Long familyId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

	@Select("SELECT fo.* FROM foster_order fo LEFT JOIN foster_family ff ON ff.id = fo.family_id WHERE fo.customer_user_id = #{userId} OR ff.owner_user_id = #{userId} ORDER BY fo.id DESC")
	List<FosterOrder> selectForCustomerOrProvider(@Param("userId") Long userId);
}
