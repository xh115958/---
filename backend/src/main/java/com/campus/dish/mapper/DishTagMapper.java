package com.campus.dish.mapper;

import com.campus.dish.entity.DishTag;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Collection;
import java.util.List;

/**
 * dish_tag 关联表（联合主键）：全部使用注解 SQL，不继承 BaseMapper。
 */
public interface DishTagMapper {

    @Select("SELECT tag_id FROM dish_tag WHERE dish_id = #{dishId}")
    List<Long> selectTagIdsByDishId(@Param("dishId") Long dishId);

    @Select("<script>"
            + "SELECT dish_id AS dishId, tag_id AS tagId FROM dish_tag WHERE dish_id IN "
            + "<foreach collection='dishIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>"
            + "</script>")
    List<DishTag> selectByDishIds(@Param("dishIds") Collection<Long> dishIds);

    @Select("SELECT dish_id AS dishId, tag_id AS tagId FROM dish_tag")
    List<DishTag> selectAll();

    /**
     * 多标签取交集：菜品必须同时拥有传入的全部标签。
     */
    @Select("<script>"
            + "SELECT dish_id FROM dish_tag WHERE tag_id IN "
            + "<foreach collection='tagIds' item='id' open='(' separator=',' close=')'>#{id}</foreach> "
            + "GROUP BY dish_id HAVING COUNT(DISTINCT tag_id) = #{count}"
            + "</script>")
    List<Long> selectDishIdsByAllTags(@Param("tagIds") Collection<Long> tagIds, @Param("count") int count);

    @Insert("INSERT INTO dish_tag (dish_id, tag_id) VALUES (#{dishId}, #{tagId})")
    int insert(@Param("dishId") Long dishId, @Param("tagId") Long tagId);

    @Delete("DELETE FROM dish_tag WHERE dish_id = #{dishId}")
    int deleteByDishId(@Param("dishId") Long dishId);
}