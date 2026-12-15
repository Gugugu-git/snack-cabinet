package com.dorm.snack.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dorm.snack.entity.DormMember;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface DormMemberMapper extends BaseMapper<DormMember> {

    @Select("SELECT m.id, m.user_id AS userId, m.share_ratio AS shareRatio, u.nickname, u.username " +
            "FROM dorm_member m JOIN sys_user u ON u.id = m.user_id WHERE m.dorm_id = #{dormId} ORDER BY m.id")
    List<Map<String, Object>> selectMembersWithUser(@Param("dormId") Long dormId);
}
