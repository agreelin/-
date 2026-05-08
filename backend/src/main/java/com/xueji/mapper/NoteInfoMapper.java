package com.xueji.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xueji.entity.NoteInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Delete;

import java.util.List;

@Mapper
public interface NoteInfoMapper extends BaseMapper<NoteInfo> {

    @Select("""
            SELECT *
            FROM note_info
            WHERE user_id = #{userId}
              AND deleted = 0
              AND MATCH(title, content) AGAINST(#{keyword} IN BOOLEAN MODE)
            ORDER BY update_time DESC
            LIMIT #{offset}, #{pageSize}
            """)
    List<NoteInfo> searchByFullText(@Param("userId") Long userId,
                                    @Param("keyword") String keyword,
                                    @Param("offset") Integer offset,
                                    @Param("pageSize") Integer pageSize);

    @Select("""
            SELECT count(1)
            FROM note_info
            WHERE user_id = #{userId}
              AND deleted = 0
              AND MATCH(title, content) AGAINST(#{keyword} IN BOOLEAN MODE)
            """)
    Long countByFullText(@Param("userId") Long userId, @Param("keyword") String keyword);

    @Select("""
            SELECT *
            FROM note_info
            WHERE id = #{noteId}
              AND user_id = #{userId}
              AND deleted = 1
            """)
    NoteInfo selectDeletedById(@Param("userId") Long userId, @Param("noteId") Long noteId);

    @Select("""
            SELECT *
            FROM note_info
            WHERE user_id = #{userId}
              AND deleted = 1
              AND (#{keyword} IS NULL OR #{keyword} = '' OR title LIKE CONCAT('%', #{keyword}, '%'))
            ORDER BY delete_time DESC, update_time DESC
            LIMIT #{offset}, #{pageSize}
            """)
    List<NoteInfo> selectTrashPage(@Param("userId") Long userId,
                                   @Param("keyword") String keyword,
                                   @Param("offset") Integer offset,
                                   @Param("pageSize") Integer pageSize);

    @Select("""
            SELECT COUNT(1)
            FROM note_info
            WHERE user_id = #{userId}
              AND deleted = 1
              AND (#{keyword} IS NULL OR #{keyword} = '' OR title LIKE CONCAT('%', #{keyword}, '%'))
            """)
    Long countTrash(@Param("userId") Long userId, @Param("keyword") String keyword);

    @Select("""
            SELECT *
            FROM note_info
            WHERE user_id = #{userId}
              AND deleted = 1
            """)
    List<NoteInfo> selectAllDeleted(@Param("userId") Long userId);

    @Update("""
            UPDATE note_info
            SET deleted = 1,
                delete_time = NOW(),
                update_time = NOW()
            WHERE id = #{noteId}
              AND user_id = #{userId}
              AND deleted = 0
            """)
    int moveToTrash(@Param("userId") Long userId, @Param("noteId") Long noteId);

    @Update("""
            UPDATE note_info
            SET deleted = 0,
                delete_time = NULL,
                update_time = NOW()
            WHERE id = #{noteId}
              AND user_id = #{userId}
              AND deleted = 1
            """)
    int restoreFromTrash(@Param("userId") Long userId, @Param("noteId") Long noteId);

    @Update("""
            UPDATE note_info
            SET title = #{note.title},
                content = #{note.content},
                summary = #{note.summary},
                cover = #{note.cover},
                category_id = #{note.categoryId},
                status = #{note.status},
                is_top = #{note.isTop},
                is_starred = #{note.isStarred},
                word_count = #{note.wordCount},
                update_time = NOW()
            WHERE id = #{note.id}
              AND user_id = #{note.userId}
              AND deleted = 0
            """)
    int updateRestoredVersion(@Param("note") NoteInfo note);

    @Delete("""
            DELETE FROM note_info
            WHERE id = #{noteId}
              AND user_id = #{userId}
              AND deleted = 1
            """)
    int physicalDeleteDeleted(@Param("userId") Long userId, @Param("noteId") Long noteId);
}
