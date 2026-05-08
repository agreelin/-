package com.xueji.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xueji.entity.NoteCategory;
import com.xueji.entity.NoteInfo;
import com.xueji.entity.NoteLink;
import com.xueji.entity.NoteTag;
import com.xueji.entity.NoteTagRelation;
import com.xueji.entity.UserLoginLog;
import com.xueji.mapper.NoteCategoryMapper;
import com.xueji.mapper.NoteInfoMapper;
import com.xueji.mapper.NoteLinkMapper;
import com.xueji.mapper.NoteTagMapper;
import com.xueji.mapper.NoteTagRelationMapper;
import com.xueji.mapper.UserLoginLogMapper;
import com.xueji.service.StatisticsService;
import com.xueji.vo.statistics.CategoryStatVO;
import com.xueji.vo.statistics.HeatmapDayVO;
import com.xueji.vo.statistics.HeatmapVO;
import com.xueji.vo.statistics.OverviewVO;
import com.xueji.vo.statistics.TrendDayVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {

    private final UserLoginLogMapper userLoginLogMapper;
    private final NoteInfoMapper noteInfoMapper;
    private final NoteCategoryMapper noteCategoryMapper;
    private final NoteTagMapper noteTagMapper;
    private final NoteLinkMapper noteLinkMapper;
    private final NoteTagRelationMapper noteTagRelationMapper;

    @Override
    public OverviewVO getOverview(Long userId) {
        List<NoteInfo> notes = noteInfoMapper.selectList(new LambdaQueryWrapper<NoteInfo>().eq(NoteInfo::getUserId, userId));
        List<NoteCategory> categories = noteCategoryMapper.selectList(new LambdaQueryWrapper<NoteCategory>().eq(NoteCategory::getUserId, userId));
        List<NoteTag> tags = noteTagMapper.selectList(new LambdaQueryWrapper<NoteTag>().eq(NoteTag::getUserId, userId));
        List<NoteLink> links = noteLinkMapper.selectList(new LambdaQueryWrapper<NoteLink>().eq(NoteLink::getUserId, userId));

        OverviewVO overview = new OverviewVO();
        overview.setTotalNotes(notes.size());
        overview.setDraftNotes((int) notes.stream().filter(n -> Objects.equals(n.getStatus(), 0)).count());
        overview.setStarredNotes((int) notes.stream().filter(n -> Objects.equals(n.getIsStarred(), 1)).count());
        overview.setTotalCategories(categories.size());
        overview.setTotalTags(tags.size());
        overview.setTotalLinks(links.size());

        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate monthStart = today.withDayOfMonth(1);
        overview.setWeekNewNotes((int) notes.stream()
                .filter(n -> n.getCreateTime() != null)
                .filter(n -> !n.getCreateTime().toLocalDate().isBefore(weekStart))
                .count());
        overview.setMonthNewNotes((int) notes.stream()
                .filter(n -> n.getCreateTime() != null)
                .filter(n -> !n.getCreateTime().toLocalDate().isBefore(monthStart))
                .count());
        overview.setTotalWords(notes.stream().map(NoteInfo::getWordCount).filter(Objects::nonNull).mapToLong(Integer::longValue).sum());

        overview.setRecentTrend(getTrend(userId, 30));
        overview.setCategoryTop10(buildCategoryTop10(notes, categories));
        overview.setTagTop10(buildTagTop10(userId, tags));
        overview.setTopConnectedNotes(buildTopConnectedNotes(notes, links));
        return overview;
    }

    @Override
    public HeatmapVO getLoginHeatmap(Long userId, Integer year) {
        int targetYear = (year == null || year < 1970) ? LocalDate.now().getYear() : year;
        LocalDate start = LocalDate.of(targetYear, 1, 1);
        LocalDate end = LocalDate.of(targetYear, 12, 31);

        List<UserLoginLog> logs = userLoginLogMapper.selectList(
                new LambdaQueryWrapper<UserLoginLog>()
                        .eq(UserLoginLog::getUserId, userId)
                        .ge(UserLoginLog::getLoginDate, start)
                        .le(UserLoginLog::getLoginDate, end)
                        .orderByAsc(UserLoginLog::getLoginDate)
        );

        List<HeatmapDayVO> dayList = new ArrayList<>();
        for (UserLoginLog log : logs) {
            HeatmapDayVO day = new HeatmapDayVO();
            day.setDate(log.getLoginDate().toString());
            day.setCount(log.getLoginCount());
            dayList.add(day);
        }

        HeatmapVO heatmap = new HeatmapVO();
        heatmap.setYear(targetYear);
        heatmap.setData(dayList);
        return heatmap;
    }

    @Override
    public List<TrendDayVO> getMonthlyStats(Long userId, Integer year) {
        int targetYear = (year == null || year < 1970) ? LocalDate.now().getYear() : year;
        List<NoteInfo> notes = noteInfoMapper.selectList(
                new LambdaQueryWrapper<NoteInfo>()
                        .eq(NoteInfo::getUserId, userId)
                        .select(NoteInfo::getCreateTime)
        );

        Map<Integer, Integer> monthCountMap = new HashMap<>();
        for (int month = 1; month <= 12; month++) {
            monthCountMap.put(month, 0);
        }
        for (NoteInfo note : notes) {
            LocalDateTime createTime = note.getCreateTime();
            if (createTime == null || createTime.getYear() != targetYear) {
                continue;
            }
            int month = createTime.getMonthValue();
            monthCountMap.put(month, monthCountMap.getOrDefault(month, 0) + 1);
        }

        List<TrendDayVO> result = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            TrendDayVO item = new TrendDayVO();
            item.setDate(YearMonth.of(targetYear, month).toString());
            item.setCount(monthCountMap.getOrDefault(month, 0));
            result.add(item);
        }
        return result;
    }

    @Override
    public List<TrendDayVO> getTrend(Long userId, Integer days) {
        int safeDays = (days == null || days <= 0) ? 30 : Math.min(days, 365);
        LocalDate start = LocalDate.now().minusDays(safeDays - 1L);
        LocalDate today = LocalDate.now();
        List<NoteInfo> notes = noteInfoMapper.selectList(
                new LambdaQueryWrapper<NoteInfo>()
                        .eq(NoteInfo::getUserId, userId)
        );

        Map<LocalDate, Integer> countMap = new HashMap<>();
        for (int i = 0; i < safeDays; i++) {
            countMap.put(start.plusDays(i), 0);
        }
        for (NoteInfo note : notes) {
            LocalDateTime sourceTime = note.getUpdateTime() != null ? note.getUpdateTime() : note.getCreateTime();
            LocalDate date = sourceTime != null ? sourceTime.toLocalDate() : today;
            if (date.isBefore(start) || date.isAfter(today)) {
                continue;
            }
            if (!countMap.containsKey(date)) {
                continue;
            }
            countMap.put(date, countMap.getOrDefault(date, 0) + 1);
        }

        List<TrendDayVO> result = new ArrayList<>();
        for (int i = 0; i < safeDays; i++) {
            LocalDate date = start.plusDays(i);
            TrendDayVO day = new TrendDayVO();
            day.setDate(date.toString());
            day.setCount(countMap.getOrDefault(date, 0));
            result.add(day);
        }
        return result;
    }

    private List<CategoryStatVO> buildCategoryTop10(List<NoteInfo> notes, List<NoteCategory> categories) {
        Map<Long, String> categoryNameMap = new HashMap<>();
        for (NoteCategory category : categories) {
            categoryNameMap.put(category.getId(), category.getName());
        }

        Map<Long, Integer> countMap = new HashMap<>();
        for (NoteInfo note : notes) {
            Long categoryId = note.getCategoryId();
            if (categoryId == null || categoryId == 0) {
                continue;
            }
            countMap.put(categoryId, countMap.getOrDefault(categoryId, 0) + 1);
        }

        List<CategoryStatVO> stats = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : countMap.entrySet()) {
            CategoryStatVO stat = new CategoryStatVO();
            stat.setName(categoryNameMap.getOrDefault(entry.getKey(), "未分类"));
            stat.setCount(entry.getValue());
            stats.add(stat);
        }
        stats.sort((left, right) -> Integer.compare(right.getCount(), left.getCount()));
        return stats.size() > 10 ? stats.subList(0, 10) : stats;
    }

    private List<CategoryStatVO> buildTagTop10(Long userId, List<NoteTag> tags) {
        Map<Long, String> tagNameMap = new HashMap<>();
        for (NoteTag tag : tags) {
            tagNameMap.put(tag.getId(), tag.getName());
        }

        List<NoteTagRelation> relations = noteTagRelationMapper.selectList(new LambdaQueryWrapper<NoteTagRelation>());
        Map<Long, Integer> countMap = new HashMap<>();
        for (NoteTagRelation relation : relations) {
            Long tagId = relation.getTagId();
            if (!tagNameMap.containsKey(tagId)) {
                continue;
            }
            countMap.put(tagId, countMap.getOrDefault(tagId, 0) + 1);
        }

        List<CategoryStatVO> stats = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : countMap.entrySet()) {
            CategoryStatVO stat = new CategoryStatVO();
            stat.setName(tagNameMap.getOrDefault(entry.getKey(), "未知标签"));
            stat.setCount(entry.getValue());
            stats.add(stat);
        }
        stats.sort((left, right) -> Integer.compare(right.getCount(), left.getCount()));
        return stats.size() > 10 ? stats.subList(0, 10) : stats;
    }

    private List<CategoryStatVO> buildTopConnectedNotes(List<NoteInfo> notes, List<NoteLink> links) {
        Map<Long, Integer> degreeMap = new HashMap<>();
        for (NoteLink link : links) {
            degreeMap.put(link.getSourceNoteId(), degreeMap.getOrDefault(link.getSourceNoteId(), 0) + 1);
            degreeMap.put(link.getTargetNoteId(), degreeMap.getOrDefault(link.getTargetNoteId(), 0) + 1);
        }
        Map<Long, String> titleMap = new HashMap<>();
        for (NoteInfo note : notes) {
            titleMap.put(note.getId(), note.getTitle());
        }

        List<CategoryStatVO> stats = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : degreeMap.entrySet()) {
            CategoryStatVO stat = new CategoryStatVO();
            stat.setName(titleMap.getOrDefault(entry.getKey(), "未知笔记"));
            stat.setCount(entry.getValue());
            stats.add(stat);
        }
        stats.sort((left, right) -> Integer.compare(right.getCount(), left.getCount()));
        return stats.size() > 5 ? stats.subList(0, 5) : stats;
    }
}
